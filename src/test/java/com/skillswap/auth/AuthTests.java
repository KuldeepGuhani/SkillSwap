package com.skillswap.auth;

import com.skillswap.user.repository.UserRepository;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties="skillswap.account-links=true")
@org.springframework.test.context.event.RecordApplicationEvents
class AuthTests {
    @Autowired org.springframework.test.context.event.ApplicationEvents events;
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwords;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    MockMvc mvc;

    final String email = UUID.randomUUID() + "@example.com";
    final String credentials = """
            {"email":"%s","password":"Test passphrase 42"}
            """.formatted(email);
    final String registration = credentials.replace("{", "{\"displayName\":\"Sam\",");

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    @AfterEach
    void cleanup() {
        jdbc.update("delete from refresh_tokens where user_id in (select id from users where email = ?)", email);
        jdbc.update("delete from users where email = ?", email);
    }

    JsonNode request(String path, String body, int expected) throws Exception {
        var response = mvc.perform(post("/api/auth/" + path).contentType("application/json").content(body))
                .andExpect(status().is(expected)).andReturn().getResponse();
        return response.getContentAsString().isEmpty() ? null : json.readTree(response.getContentAsString());
    }

    @Test
    void verificationAndRecoveryAreSingleUseAndResetRevokesSessions() throws Exception {
        request("register",registration,201);
        var before = request("login",credentials,200);
        var verify = events.stream(com.skillswap.auth.service.AccountMail.Delivery.class)
                .findFirst().orElseThrow().token();
        String verifyBody = "{\"token\":\"" + verify + "\"}";
        request("verify-email",verifyBody,204);
        request("verify-email",verifyBody,400);
        assertTrue(users.findByEmail(email).orElseThrow().isEmailVerified());
        request("forgot-password","{\"email\":\"absent@example.invalid\"}",202);
        String forgot = "{\"email\":\""+email+"\"}";
        request("forgot-password",forgot,202);
        request("forgot-password",forgot,202);
        var deliveries = events.stream(com.skillswap.auth.service.AccountMail.Delivery.class).toList();
        assertEquals(2,deliveries.size());
        String reset = "{\"token\":\""+deliveries.get(1).token()+"\",\"password\":\"Different test phrase 37\"}";
        request("reset-password",reset,204);
        request("reset-password",reset,400);
        request("login",credentials,401);
        request("login",credentials.replace("Test passphrase 42","Different test phrase 37"),200);
        request("refresh","{\"refreshToken\":\""+before.get("refreshToken").asString()+"\"}",401);
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+before.get("accessToken").asString()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void browserWindowsShareARevocableCookie() throws Exception {
        request("register", registration, 201);
        String path = "/api/auth/browser/";
        var login = mvc.perform(post(path + "login").header("X-SkillSwap", "browser")
                .contentType("application/json").content(credentials))
                .andExpect(status().isOk()).andReturn().getResponse();
        var cookie = login.getCookie("skillswap_refresh");
        assertNotNull(cookie);
        assertTrue(cookie.isHttpOnly());
        assertEquals(-1, cookie.getMaxAge());
        assertTrue(login.getHeader("Set-Cookie").contains("SameSite=Strict"));
        assertFalse(json.readTree(login.getContentAsString()).has("refreshToken"));
        var next = mvc.perform(post(path + "refresh").header("X-SkillSwap", "browser").cookie(cookie))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("skillswap_refresh");
        assertNotNull(next);
        mvc.perform(post(path + "logout").header("X-SkillSwap", "browser").cookie(next))
                .andExpect(status().isNoContent());
        mvc.perform(post(path + "refresh").header("X-SkillSwap", "browser").cookie(next))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationAndLoginValidation() throws Exception {
        request("register", registration.replace(email, "invalid"), 400);
        var error = request("register", registration.replace("Test passphrase 42", "short"), 400);
        assertEquals("password", error.get("invalidFields").get(0).asString());
        assertFalse(error.toString().contains("short"));
        request("register", registration.replace("Test passphrase 42", "é".repeat(37)), 400);
        var profile = request("register", registration, 201);
        assertEquals(3, profile.size());
        assertFalse(profile.toString().contains("password"));
        assertTrue(passwords.matches("Test passphrase 42", users.findByEmail(email).orElseThrow().passwordHash()));
        request("register", registration.replace("example.com", "EXAMPLE.COM"), 409);
        request("login", credentials.replace("passphrase", "wrongphrase"), 401);
    }

    @Test
    void loginRotateAndLogout() throws Exception {
        request("register", registration, 201);
        var tokens = request("login", credentials, 200);
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        String bearer = "Bearer " + tokens.get("accessToken").asString();
        mvc.perform(get("/api/auth/me").header("Authorization", bearer + "x"))
                .andExpect(status().isUnauthorized());
        var me = mvc.perform(get("/api/auth/me").header("Authorization", bearer))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertEquals(email, json.readTree(me.getContentAsString()).get("email").asString());

        String original = "{\"refreshToken\":" + tokens.get("refreshToken") + "}";
        var rotated = request("refresh", original, 200);
        request("refresh", original, 401);
        String current = "{\"refreshToken\":" + rotated.get("refreshToken") + "}";
        assertNotEquals(original, current);
        request("logout", current, 204);
        request("refresh", current, 401);
    }
}
