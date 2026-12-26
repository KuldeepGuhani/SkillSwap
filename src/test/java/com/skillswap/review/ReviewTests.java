package com.skillswap.review;

import com.skillswap.auth.service.AuthService;
import com.skillswap.swap.entity.SwapRequest;
import com.skillswap.swap.entity.SwapSession;
import com.skillswap.swap.repository.SwapRepository;
import com.skillswap.swap.repository.SwapSessionRepository;
import com.skillswap.user.entity.User;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class ReviewTests {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired AuthService auth;
    @Autowired SwapRepository requests;
    @Autowired SwapSessionRepository sessions;
    private static final String PASSWORD = "Example test password";

    private User member(String name) {
        return auth.register(name, UUID.randomUUID() + "@example.com", PASSWORD);
    }

    private String login(User user) {
        return "Bearer " + auth.login(user.getEmail(), PASSWORD).accessToken();
    }

    private long start(User a, User b) {
        var request = requests.create(a.getId(), b.getId()).orElseThrow();
        request.decide(SwapRequest.Status.ACCEPTED);
        sessions.saveAndFlush(new SwapSession(request));
        return request.getId();
    }

    @Test
    void reviewsRequireCompletionAndAreUniquePerParticipantAndSession() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        User a = member("Sam");
        User b = member("Alex");
        String first = login(a);
        String second = login(b);
        String outsider = login(member("Taylor"));
        long id = start(a, b);
        String path = "/api/swap-sessions/" + id + "/reviews";
        String profile = "/api/users/" + b.getId();
        String body = """
                {"rating":5,"feedback":"Clear examples"}
                """;
        mvc.perform(get(profile).header("Authorization", first))
                .andExpect(jsonPath("$.reviewCount").value(0));
        mvc.perform(post(path).contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(path).header("Authorization", first).contentType("application/json").content(body))
                .andExpect(status().isConflict());
        sessions.complete(id);
        mvc.perform(post(path).header("Authorization", outsider).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        for (String invalid : new String[]{"{}", "{\"rating\":0}", "{\"rating\":6}"}) {
            mvc.perform(post(path).header("Authorization", first).contentType("application/json").content(invalid))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post(path).header("Authorization", first).contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.recipientId").value(b.getId()));
        mvc.perform(post(path).header("Authorization", first).contentType("application/json").content(body))
                .andExpect(status().isConflict());
        mvc.perform(post(path).header("Authorization", second).contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.recipientId").value(a.getId()));
        long next = start(a, b);
        sessions.complete(next);
        mvc.perform(post("/api/swap-sessions/" + next + "/reviews").header("Authorization", first)
                .contentType("application/json").content("{\"rating\":4}")).andExpect(status().isCreated());
        mvc.perform(get(profile).header("Authorization", outsider))
                .andExpect(jsonPath("$.averageRating").value(4.5))
                .andExpect(jsonPath("$.reviewCount").value(2));
        mvc.perform(get(profile + "/reviews").header("Authorization", outsider))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].feedback").value("Clear examples"))
                .andExpect(jsonPath("$[1].reviewerName").value("Sam"))
                .andExpect(jsonPath("$[1].email").doesNotExist());
        mvc.perform(get("/api/notifications").header("Authorization", second))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("REVIEWED"));
    }
}
