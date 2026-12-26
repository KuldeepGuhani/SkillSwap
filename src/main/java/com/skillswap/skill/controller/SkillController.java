package com.skillswap.skill.controller;

import com.skillswap.skill.dto.SkillResponse;
import com.skillswap.skill.dto.UserSkillResponse;
import com.skillswap.skill.entity.Direction;
import com.skillswap.skill.service.SkillService;
import com.skillswap.user.dto.PublicProfileResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class SkillController {
    private final SkillService skills;

    public SkillController(SkillService skills) {
        this.skills = skills;
    }

    @GetMapping("/users/me/matches")
    public List<PublicProfileResponse> myMatches(@AuthenticationPrincipal Jwt jwt) {
        return skills.matches(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/skills")
    public List<SkillResponse> listSkills() {
        return skills.listSkills();
    }

    @GetMapping("/users/me/skills")
    public List<UserSkillResponse> mySkills(@AuthenticationPrincipal Jwt jwt) {
        return skills.userSkills(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/users/{userId}/skills")
    public List<UserSkillResponse> memberSkills(@PathVariable long userId) {
        return skills.userSkills(userId);
    }

    @PutMapping("/users/me/skills/{skillId}/{direction}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void selectSkill(@AuthenticationPrincipal Jwt jwt, @PathVariable long skillId,
                            @PathVariable Direction direction) {
        long myId = Long.parseLong(jwt.getSubject());
        skills.selectSkill(myId, skillId, direction);
    }

    @DeleteMapping("/users/me/skills/{skillId}/{direction}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeSkill(@AuthenticationPrincipal Jwt jwt, @PathVariable long skillId,
                            @PathVariable Direction direction) {
        long myId = Long.parseLong(jwt.getSubject());
        skills.removeSkill(myId, skillId, direction);
    }
}
