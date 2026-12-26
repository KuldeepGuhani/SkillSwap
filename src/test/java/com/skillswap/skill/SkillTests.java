package com.skillswap.skill;

import com.skillswap.auth.service.AuthService;
import com.skillswap.user.entity.User;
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
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class SkillTests {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired AuthService auth;
    @Autowired ObjectMapper json;
    MockMvc mvc;
    static final String MINE = "/api/users/me/skills";
    static final String PASSWORD = "Example test password";

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    private User member(String name) {
        return auth.register(name, UUID.randomUUID() + "@example.com", PASSWORD);
    }

    private String login(User user) {
        return "Bearer " + auth.login(user.getEmail(), PASSWORD).accessToken();
    }

    @Test
    void onlyMatchedMembersCanSendAndOnlyTheRecipientCanAccept() throws Exception {
        User sender = member("Kuldeep");
        User recipient = member("Rahul");
        String me = login(sender);
        String other = login(recipient);
        String base = "/api/swap-requests";
        String send = base + "/to/" + recipient.getId();
        mvc.perform(post(send)).andExpect(status().isUnauthorized());
        mvc.perform(post(send).header("Authorization", other)).andExpect(status().isBadRequest());
        mvc.perform(post(send).header("Authorization", me)).andExpect(status().isConflict());

        var catalog = json.readTree(mvc.perform(get("/api/skills").header("Authorization", me))
                .andReturn().getResponse().getContentAsString());
        String first = MINE + "/" + catalog.get(0).get("id").asLong();
        String second = MINE + "/" + catalog.get(1).get("id").asLong();
        select(me, first + "/TEACH");
        select(me, second + "/LEARN");
        select(other, second + "/TEACH");
        select(other, first + "/LEARN");
        String request = sendSwap(send, me);
        String inbox = "/api/notifications";
        mvc.perform(get(inbox)).andExpect(status().isUnauthorized());
        mvc.perform(get(inbox).header("Authorization", me)).andExpect(jsonPath("$").isEmpty());
        var notice = mvc.perform(get(inbox).header("Authorization", other))
                .andExpect(jsonPath("$[0].type").value("REQUESTED")).andReturn().getResponse();
        String read = inbox + "/" + json.readTree(notice.getContentAsString()).get(0).get("id").asLong() + "/read";
        mvc.perform(put(read).header("Authorization", me)).andExpect(status().isNotFound());
        mvc.perform(get(inbox + "/unread-count").header("Authorization", other)).andExpect(content().string("1"));
        mvc.perform(put(read).header("Authorization", other)).andExpect(status().isNoContent());
        mvc.perform(get(inbox + "/unread-count").header("Authorization", other)).andExpect(content().string("0"));
        mvc.perform(post(base + "/to/" + sender.getId()).header("Authorization", other))
                .andExpect(status().isConflict());
        mvc.perform(get(base + "/sent").header("Authorization", me))
                .andExpect(jsonPath("$[0].recipientId").value(recipient.getId()));
        mvc.perform(get(base + "/received").header("Authorization", other))
                .andExpect(jsonPath("$[0].senderId").value(sender.getId()));
        mvc.perform(put(request + "/accept").header("Authorization", me)).andExpect(status().isForbidden());
        mvc.perform(put(request + "/cancel").header("Authorization", other)).andExpect(status().isForbidden());
        mvc.perform(delete(first + "/LEARN").header("Authorization", other)).andExpect(status().isNoContent());
        mvc.perform(put(request + "/accept").header("Authorization", other)).andExpect(status().isConflict());
        mvc.perform(put(request + "/reject").header("Authorization", other))
                .andExpect(jsonPath("$.status").value("REJECTED"));
        select(other, first + "/LEARN");
        mvc.perform(put(sendSwap(send, me) + "/cancel").header("Authorization", me))
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        String last = sendSwap(send, me);
        mvc.perform(put(last + "/accept").header("Authorization", other))
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
        mvc.perform(put(last + "/reject").header("Authorization", other)).andExpect(status().isConflict());
        mvc.perform(get(inbox).header("Authorization", me))
                .andExpect(jsonPath("$[0].type").value("ACCEPTED"))
                .andExpect(jsonPath("$[1].type").value("REJECTED"));
        mvc.perform(get(inbox).header("Authorization", other))
                .andExpect(jsonPath("$[1].type").value("CANCELLED"));
    }

    private String sendSwap(String path, String token) throws Exception {
        var result = mvc.perform(post(path).header("Authorization", token))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse();
        return "/api/swap-requests/" + json.readTree(result.getContentAsString()).get("id").asLong();
    }

    @Test
    void matchesRequireBothDirectionsAndReturnEachOtherMemberOnce() throws Exception {
        String path = "/api/users/me/matches";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        User kuldeep = member("Kuldeep");
        User rahul = member("Rahul");
        String me = login(kuldeep);
        String other = login(rahul);
        var catalog = json.readTree(mvc.perform(get("/api/skills").header("Authorization", me))
                .andReturn().getResponse().getContentAsString());
        String first = MINE + "/" + catalog.get(0).get("id").asLong();
        String second = MINE + "/" + catalog.get(1).get("id").asLong();
        select(me, first + "/TEACH");
        select(me, second + "/LEARN");
        select(other, second + "/TEACH");
        mvc.perform(get(path).header("Authorization", me))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());

        select(other, first + "/LEARN");
        mvc.perform(get(path).header("Authorization", other))
                .andExpect(jsonPath("$[0].id").value(kuldeep.getId()));
        select(me, first + "/LEARN");
        select(other, first + "/TEACH");
        mvc.perform(get(path).header("Authorization", me))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(rahul.getId()))
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    private void select(String token, String path) throws Exception {
        mvc.perform(put(path).header("Authorization", token)).andExpect(status().isNoContent());
    }

    @Test
    void membersManageTheirOwnSelectionsIndependently() throws Exception {
        String sam = login(member("Sam"));
        User alex = member("Alex");
        String other = login(alex);
        var catalog = mvc.perform(get("/api/skills").header("Authorization", sam))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").isNotEmpty())
                .andReturn().getResponse();
        long id = json.readTree(catalog.getContentAsString()).get(0).get("id").asLong();
        String skill = MINE + "/" + id;

        for (String token : new String[]{sam, sam, other}) {
            mvc.perform(put(skill + "/TEACH").header("Authorization", token))
                    .andExpect(status().isNoContent());
        }
        mvc.perform(put(skill + "/LEARN").header("Authorization", sam)).andExpect(status().isNoContent());
        mvc.perform(get(MINE).header("Authorization", sam))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));

        mvc.perform(delete(skill + "/TEACH").header("Authorization", sam)).andExpect(status().isNoContent());
        mvc.perform(get(MINE).header("Authorization", sam))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].direction").value("LEARN"));
        mvc.perform(get("/api/users/" + alex.getId() + "/skills").header("Authorization", sam))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].skillId").value(id))
                .andExpect(jsonPath("$[0].direction").value("TEACH"));
    }

    @Test
    void rejectsAnonymousRequestsAndInvalidSelections() throws Exception {
        mvc.perform(get("/api/skills")).andExpect(status().isUnauthorized());
        mvc.perform(put(MINE + "/1/TEACH")).andExpect(status().isUnauthorized());
        mvc.perform(delete(MINE + "/1/TEACH")).andExpect(status().isUnauthorized());
        String token = login(member("Sam"));
        mvc.perform(put(MINE + "/-1/TEACH").header("Authorization", token)).andExpect(status().isNotFound());
        mvc.perform(put(MINE + "/1/OTHER").header("Authorization", token)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/users/-1/skills").header("Authorization", token)).andExpect(status().isNotFound());
        mvc.perform(get(MINE).header("Authorization", token)).andExpect(jsonPath("$.length()").value(0));
    }
}
