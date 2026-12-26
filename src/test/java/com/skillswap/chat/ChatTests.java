package com.skillswap.chat;

import com.skillswap.auth.service.AuthService;
import com.skillswap.swap.entity.SwapRequest;
import com.skillswap.swap.repository.SwapRepository;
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
class ChatTests {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired AuthService auth;
    @Autowired SwapRepository swaps;
    static final String PASSWORD = "Example test password";

    private User member(String name) {
        return auth.register(name, UUID.randomUUID() + "@example.com", PASSWORD);
    }

    private String login(User user) {
        return "Bearer " + auth.login(user.getEmail(), PASSWORD).accessToken();
    }

    @Test
    void onlyAcceptedPartnersExchangeMessagesAndManageTheirOwnUnreadCount() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        var a = member("Sam");
        var b = member("Alex");
        String first = login(a);
        String second = login(b);
        String outsider = login(member("Taylor"));
        var swap = swaps.create(a.getId(), b.getId()).orElseThrow();
        String toA = "/api/chat/" + a.getId();
        String toB = "/api/chat/" + b.getId();
        String body = "{\"body\":\" Hello \"}";
        mvc.perform(get(toB)).andExpect(status().isUnauthorized());
        mvc.perform(post(toB).header("Authorization", first).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        swap.decide(SwapRequest.Status.ACCEPTED);
        mvc.perform(post(toB).header("Authorization", first).contentType("application/json").content("{\"body\":\"  \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(toB).header("Authorization", first).contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.senderId").value(a.getId()));
        mvc.perform(get(toA).header("Authorization", second))
                .andExpect(jsonPath("$[0].body").value("Hello")).andExpect(jsonPath("$[0].sender").doesNotExist());
        mvc.perform(get(toA).header("Authorization", outsider)).andExpect(status().isForbidden());
        mvc.perform(get("/api/chat/unread").header("Authorization", second)).andExpect(jsonPath("$[0].count").value(1));
        mvc.perform(put(toA + "/read?through=999999").header("Authorization", second)).andExpect(status().isNoContent());
        mvc.perform(get("/api/chat/unread").header("Authorization", second)).andExpect(jsonPath("$").isEmpty());
    }
}
