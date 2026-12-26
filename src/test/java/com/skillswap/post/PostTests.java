package com.skillswap.post;

import com.skillswap.auth.service.AuthService;
import com.skillswap.post.repository.PostRepository;
import com.skillswap.skill.repository.SkillRepository;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class PostTests {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired AuthService auth;
    @Autowired PostRepository posts;
    @Autowired SkillRepository skills;
    MockMvc mvc;
    String owner;
    final String tip = "{\"type\":\"TIP\",\"content\":\" Try Java \"}";

    String login(String name) {
        String password = UUID.randomUUID().toString();
        var user = auth.register(name, UUID.randomUUID()+"@example.com", password);
        return "Bearer " + auth.login(user.getEmail(), password).accessToken();
    }

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        owner = login("Teacher");
    }

    @Test
    void publishPageEditAndRemove() throws Exception {
        var skill = skills.findAllByOrderByNameAsc().get(0);
        mvc.perform(post("/api/posts").header("Authorization",owner).contentType("application/json")
                .content("{\"type\":\"QUESTION\",\"content\":\"How?\",\"skillId\":"+skill.getId()+"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.skillName").value(skill.getName()));
        mvc.perform(post("/api/posts").header("Authorization",owner).contentType("application/json").content(tip))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.content").value("Try Java"));
        var latest = posts.findAllByOrderByCreatedAtDescIdDesc(org.springframework.data.domain.PageRequest.of(0,1))
                .getContent().get(0);
        String path = "/api/posts/"+latest.getId();
        String reader = login("Reader");
        mvc.perform(get("/api/posts/feed?size=1").header("Authorization",reader))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.posts[0].content").value("Try Java"))
                .andExpect(jsonPath("$.posts[0].email").doesNotExist());
        mvc.perform(get("/api/users/{id}/posts?page=1&size=1",latest.getAuthor().getId()).header("Authorization",reader))
                .andExpect(jsonPath("$.posts[0].content").value("How?")).andExpect(jsonPath("$.hasNext").value(false));
        mvc.perform(put(path).header("Authorization",owner).contentType("application/json").content(tip.replace("Java","React")))
                .andExpect(jsonPath("$.content").value("Try React"));
        mvc.perform(get(path).header("Authorization",reader)).andExpect(jsonPath("$.content").value("Try React"));
        mvc.perform(delete(path).header("Authorization",owner)).andExpect(status().isNoContent());
        mvc.perform(get(path).header("Authorization",reader)).andExpect(status().isNotFound());
    }

    @Test
    void rejectOtherMembersChanges() throws Exception {
        mvc.perform(post("/api/posts").header("Authorization",owner).contentType("application/json").content(tip))
                .andExpect(status().isCreated());
        String path = "/api/posts/"+posts.findAll().stream().mapToLong(p -> p.getId()).max().orElseThrow();
        String other = login("Reader");
        mvc.perform(put(path).header("Authorization",other).contentType("application/json").content(tip))
                .andExpect(status().isForbidden());
        mvc.perform(delete(path).header("Authorization",other)).andExpect(status().isForbidden());
    }

    @Test
    void rejectBadRequests() throws Exception {
        mvc.perform(get("/api/posts/feed")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/posts/feed?size=51").header("Authorization",owner)).andExpect(status().isBadRequest());
        for (String body : new String[]{tip.replace("Try Java",""), tip.replace("TIP","OTHER"),
                tip.replace("Try Java","x".repeat(2001)), tip.replace("}",",\"skillId\":9223372036854775807}")}) {
            mvc.perform(post("/api/posts").header("Authorization",owner).contentType("application/json").content(body))
                    .andExpect(status().isBadRequest());
        }
    }
    @Test
    void interactionsLanguagesAndSafety() throws Exception {
        mvc.perform(post("/api/posts").header("Authorization",owner).contentType("application/json")
                .content(tip.replace("}",",\"language\":\"Hindi\"}"))).andExpect(status().isCreated());
        var latest = posts.findAllByOrderByCreatedAtDescIdDesc(org.springframework.data.domain.PageRequest.of(0,1))
                .getContent().getFirst();
        String path = "/api/posts/"+latest.getId();
        String reader = login("Peer");
        String block = "/api/users/"+latest.getAuthor().getId()+"/block";
        mvc.perform(put("/api/users/me/languages").header("Authorization",owner).contentType("application/json")
                .content("{\"languages\":[\"Hindi\"]}")).andExpect(status().isOk());
        mvc.perform(get("/api/users/discover?language=Hindi").header("Authorization",reader))
                .andExpect(jsonPath("$.members[0].languages").value("Hindi"));
        for (int i=0;i<2;i++) mvc.perform(put(path+"/like").header("Authorization",reader)).andExpect(status().isOk());
        mvc.perform(post(path+"/comments").header("Authorization",reader).contentType("application/json")
                .content("{\"body\":\"Thanks\"}")).andExpect(status().isOk());
        mvc.perform(get(path).header("Authorization",reader)).andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.commentCount").value(1)).andExpect(jsonPath("$.liked").value(true));
        mvc.perform(get(path+"/comments").header("Authorization",owner)).andExpect(jsonPath("$[0].body").value("Thanks"));
        mvc.perform(get("/api/notifications").header("Authorization",owner))
                .andExpect(jsonPath("$[0].type").value("POST_COMMENTED")).andExpect(jsonPath("$[1].type").value("POST_LIKED"));
        mvc.perform(delete(path+"/like").header("Authorization",reader)).andExpect(status().isOk());
        mvc.perform(put(block).header("Authorization",reader)).andExpect(status().isOk());
        mvc.perform(get(path).header("Authorization",reader)).andExpect(status().isNotFound());
        mvc.perform(get(path+"/comments").header("Authorization",owner)).andExpect(jsonPath("$").isEmpty());
        mvc.perform(delete(block).header("Authorization",reader)).andExpect(status().isOk());
        mvc.perform(post(path+"/reports").header("Authorization",reader).contentType("application/json")
                .content("{\"reason\":\"Spam\"}")).andExpect(status().isOk());
        mvc.perform(get(path).header("Authorization",reader)).andExpect(status().isNotFound());
        mvc.perform(get(path).header("Authorization",owner)).andExpect(status().isOk());
    }
    @Test
    void photoAndLikeListRespectVisibility() throws Exception {
        var buffer = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(30,10,1),"png",buffer);
        var body = new org.springframework.mock.web.MockMultipartFile("post","post.json","application/json",tip.getBytes());
        var image = new org.springframework.mock.web.MockMultipartFile("image","demo.png","image/png",buffer.toByteArray());
        mvc.perform(multipart("/api/posts").file(body).file(image).header("Authorization",owner)).andExpect(status().isCreated());
        var latest = posts.findAllByOrderByCreatedAtDescIdDesc(org.springframework.data.domain.PageRequest.of(0,1))
                .getContent().getFirst();
        String reader=login("Peer"), path="/api/posts/"+latest.getId();
        var result=mvc.perform(get(path+"/image").header("Authorization",reader)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        var decoded=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(result));
        Assertions.assertEquals(30,decoded.getWidth());
        Assertions.assertEquals(10,decoded.getHeight());
        mvc.perform(put(path+"/like").header("Authorization",reader)).andExpect(status().isOk());
        mvc.perform(get(path+"/likes").header("Authorization",owner)).andExpect(jsonPath("$[0].displayName").value("Peer"))
                .andExpect(jsonPath("$[0].email").doesNotExist());
        mvc.perform(put("/api/users/{id}/block",latest.getAuthor().getId()).header("Authorization",reader)).andExpect(status().isOk());
        mvc.perform(get(path+"/likes").header("Authorization",owner)).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(path+"/image").header("Authorization",reader)).andExpect(status().isNotFound());
    }
}
