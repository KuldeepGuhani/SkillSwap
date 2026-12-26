package com.skillswap.user;

import com.skillswap.auth.service.AuthService;
import com.skillswap.skill.entity.Direction;
import com.skillswap.skill.repository.SkillRepository;
import com.skillswap.skill.repository.UserSkillRepository;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.UUID;
import javax.imageio.ImageIO;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class DiscoveryTests {
    @Autowired WebApplicationContext context;
    @Autowired @Qualifier("springSecurityFilterChain") Filter security;
    @Autowired AuthService auth;
    @Autowired SkillRepository catalog;
    @Autowired UserSkillRepository selections;
    MockMvc mvc;
    String token;
    long id;
    final String password = "Local test password 42";

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        var member = auth.register("App Tester", UUID.randomUUID()+"@example.com",password);
        token = "Bearer "+auth.login(member.getEmail(),password).accessToken();
        id = member.getId();
    }

    @Test
    void memberCardsBatchOnlyPublicData() throws Exception {
        var skill = catalog.findAllByOrderByNameAsc().getFirst();
        selections.selectSkill(id,skill.getId(),Direction.TEACH.name());
        String path = "/api/users/cards";
        String body = "{\"ids\":["+id+"]}";
        mvc.perform(post(path).contentType("application/json").content(body)).andExpect(status().isUnauthorized());
        mvc.perform(post(path).header("Authorization",token).contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].displayName").value("App Tester"))
                .andExpect(jsonPath("$[0].reviewCount").value(0))
                .andExpect(jsonPath("$[0].skills[0].name").value(skill.getName()))
                .andExpect(jsonPath("$[0].email").doesNotExist());
        mvc.perform(post(path).header("Authorization",token).contentType("application/json").content("{\"ids\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void discoverFiltersAndPaginatesPublicFields() throws Exception {
        String path = "/api/users/discover";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        var skill = catalog.findAllByOrderByNameAsc().get(0);
        String tag = UUID.randomUUID().toString();
        for (String name : new String[]{"Zoe","Amy"}) {
            var member = auth.register(name,UUID.randomUUID()+"@example.com",password);
            member.updateProfile(name,null,tag,null);
            selections.selectSkill(member.getId(),skill.getId(),Direction.TEACH.name());
        }
        mvc.perform(get(path).header("Authorization",token).param("size","1")
                .param("q",skill.getName()).param("location",tag).param("teach",skill.getId().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.pages").value(2)).andExpect(jsonPath("$.members[0].displayName").value("Amy"))
                .andExpect(jsonPath("$.members[0].email").doesNotExist());
        mvc.perform(get(path).header("Authorization",token).param("location",tag).param("rating","4").param("sort","RATING"))
                .andExpect(jsonPath("$.total").value(0));
        mvc.perform(get(path).header("Authorization",token).param("size","1000")).andExpect(status().isBadRequest());
    }

    @Test
    void photosRequireValidContentAndSupportRemoval() throws Exception {
        var buffer = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20,10,BufferedImage.TYPE_INT_RGB),"png",buffer);
        String path="/api/users/me/photo";
        String read="/api/users/"+id+"/photo";
        var bad = new MockMultipartFile("file","fake.jpg","image/jpeg",new byte[]{1,2,3});
        mvc.perform(multipart(path).file(bad).with(r->{r.setMethod("PUT");return r;}).header("Authorization",token))
                .andExpect(status().isBadRequest());
        var photo = new MockMultipartFile("file","avatar.png","image/png",buffer.toByteArray());
        mvc.perform(multipart(path).file(photo).with(r->{r.setMethod("PUT");return r;}).header("Authorization",token))
                .andExpect(status().isNoContent());
        mvc.perform(get(read)).andExpect(status().isUnauthorized());
        mvc.perform(get(read).header("Authorization",token)).andExpect(status().isOk())
                .andExpect(content().contentType("image/png"));
        mvc.perform(delete(path).header("Authorization",token)).andExpect(status().isNoContent());
        mvc.perform(get(read).header("Authorization",token)).andExpect(status().isNotFound());
    }
}
