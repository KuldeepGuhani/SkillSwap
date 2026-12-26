package com.skillswap.skill.service;

import com.skillswap.skill.dto.SkillResponse;
import com.skillswap.skill.dto.UserSkillResponse;
import com.skillswap.skill.entity.Direction;
import com.skillswap.skill.repository.SkillRepository;
import com.skillswap.skill.repository.UserSkillRepository;
import com.skillswap.user.service.UserService;
import com.skillswap.user.dto.PublicProfileResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SkillService {
    private final SkillRepository skills;
    private final UserSkillRepository selections;
    private final UserService users;

    public SkillService(SkillRepository skills, UserSkillRepository selections, UserService users) {
        this.skills = skills;
        this.selections = selections;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<PublicProfileResponse> matches(long userId) {
        users.findUser(userId);
        return selections.findMatches(userId).stream().map(PublicProfileResponse::new).toList();
    }

    public List<SkillResponse> listSkills() {
        return skills.findAllByOrderByNameAsc().stream().map(SkillResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public List<UserSkillResponse> userSkills(long userId) {
        users.findUser(userId);
        return selections.findByUserIdOrderBySkillNameAscDirectionAsc(userId)
                .stream().map(UserSkillResponse::new).toList();
    }

    @Transactional
    public void selectSkill(long userId, long skillId, Direction direction) {
        users.findUser(userId);
        if (!skills.existsById(skillId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill not found");
        }
        selections.selectSkill(userId, skillId, direction.name());
    }

    @Transactional
    public void removeSkill(long userId, long skillId, Direction direction) {
        selections.removeSkill(userId, skillId, direction);
    }
}
