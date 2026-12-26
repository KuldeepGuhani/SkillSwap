package com.skillswap.user;

import com.skillswap.auth.service.AuthService;
import com.skillswap.user.entity.User;
import com.skillswap.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class UserProfileTests {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired AuthService auth;
    @Autowired UserRepository users;
    @Autowired EntityManager entityManager;
    MockMvc mvc;
    String bearer;
    String email = UUID.randomUUID() + "@example.com";

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        auth.register("Sam", email, "Local test password");
        bearer = "Bearer " + auth.login(email, "Local test password").accessToken();
    }

    @Test
    void updatesOnlyTheSignedInAccount() throws Exception {
        User other = users.saveAndFlush(new User("Alex", UUID.randomUUID() + "@example.com", "test-hash"));
        String body = """
                {"id":%d,"displayName":"Sam Lee","bio":"I teach Java","location":"Delhi",
                 "profileImageUrl":"https://example.com/sam.png"}
                """.formatted(other.getId());

        mvc.perform(put("/api/users/me").header("Authorization", bearer)
                        .contentType("application/json").content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());

        entityManager.clear();
        assertEquals("Alex", users.findById(other.getId()).orElseThrow().getDisplayName());
        mvc.perform(get("/api/users/me").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Sam Lee"))
                .andExpect(jsonPath("$.bio").value("I teach Java"))
                .andExpect(jsonPath("$.location").value("Delhi"))
                .andExpect(jsonPath("$.profileImageUrl").value("https://example.com/sam.png"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mvc.perform(get("/api/users/" + other.getId()).header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Alex"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void requiresLoginAndValidInput() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/1")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/-1").header("Authorization", bearer)).andExpect(status().isNotFound());
        mvc.perform(put("/api/users/me").header("Authorization", bearer)
                        .contentType("application/json").content("{\"displayName\":\" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/users/me").header("Authorization", bearer)
                        .contentType("application/json").content("""
                                {"displayName":"Sam","profileImageUrl":"invalid"}
                                """))
                .andExpect(status().isBadRequest());
    }
}
