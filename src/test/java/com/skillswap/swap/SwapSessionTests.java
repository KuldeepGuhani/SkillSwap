package com.skillswap.swap;

import com.skillswap.auth.service.AuthService;
import com.skillswap.swap.entity.SwapRequest;
import com.skillswap.swap.repository.SwapRepository;
import com.skillswap.user.entity.User;
import jakarta.servlet.Filter;
import jakarta.persistence.EntityManager;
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
class SwapSessionTests {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired AuthService auth;
    @Autowired SwapRepository requests;
    @Autowired EntityManager entityManager;
    private static final String PASSWORD = "Example test password";

    private User member(String name) {
        return auth.register(name, UUID.randomUUID() + "@example.com", PASSWORD);
    }

    private String login(User user) {
        return "Bearer " + auth.login(user.getEmail(), PASSWORD).accessToken();
    }

    @Test
    void participantsCanRunOneSessionPerAcceptedRequest() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        User sender = member("Sam");
        User recipient = member("Alex");
        String first = login(sender);
        String second = login(recipient);
        String outsider = login(member("Taylor"));
        var request = requests.create(sender.getId(), recipient.getId()).orElseThrow();
        long id = request.getId();
        String base = "/api/swap-sessions/";
        String start = base + id + "/start";
        String complete = base + id + "/complete";
        mvc.perform(post(start)).andExpect(status().isUnauthorized());
        mvc.perform(post(start).header("Authorization", first)).andExpect(status().isConflict());
        request.decide(SwapRequest.Status.ACCEPTED);
        mvc.perform(post(start).header("Authorization", outsider)).andExpect(status().isForbidden());
        mvc.perform(put(complete).header("Authorization", first)).andExpect(status().isConflict());
        mvc.perform(post(start).header("Authorization", first)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.startedAt").isNotEmpty());
        mvc.perform(post(start).header("Authorization", second)).andExpect(status().isConflict());
        mvc.perform(get(base + "active").header("Authorization", second))
                .andExpect(jsonPath("$[0].requestId").value(id));
        mvc.perform(get(base + "active").header("Authorization", outsider)).andExpect(jsonPath("$").isEmpty());
        mvc.perform(put(complete).header("Authorization", outsider)).andExpect(status().isForbidden());
        mvc.perform(put(complete).header("Authorization", second)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").isNotEmpty());
        mvc.perform(get("/api/notifications").header("Authorization", first))
                .andExpect(jsonPath("$[0].type").value("COMPLETED"));
        mvc.perform(get("/api/notifications").header("Authorization", second))
                .andExpect(jsonPath("$[0].type").value("STARTED"));
        mvc.perform(put(complete).header("Authorization", first)).andExpect(status().isConflict());
        mvc.perform(get(base + "active").header("Authorization", first)).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(base + "history").header("Authorization", first))
                .andExpect(jsonPath("$[0].requestId").value(id));
        mvc.perform(get(base + "history").header("Authorization", outsider)).andExpect(jsonPath("$").isEmpty());
        // Re-read from PostgreSQL to verify the persisted status and the public JSON shape.
        entityManager.flush();
        entityManager.clear();
        mvc.perform(get("/api/swap-requests/sent").header("Authorization", first))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"))
                .andExpect(jsonPath("$[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$[0].sender").doesNotExist())
                .andExpect(jsonPath("$[0].recipient").doesNotExist());
        mvc.perform(get(base + "history").header("Authorization", second))
                .andExpect(jsonPath("$[0].senderId").value(sender.getId()))
                .andExpect(jsonPath("$[0].recipientId").value(recipient.getId()))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$[0].request").doesNotExist());
    }
}
