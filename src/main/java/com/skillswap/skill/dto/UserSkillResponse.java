package com.skillswap.skill.dto;

import com.skillswap.skill.entity.Direction;
import com.skillswap.skill.entity.UserSkill;

public record UserSkillResponse(Long skillId, String name, Direction direction) {
    public UserSkillResponse(UserSkill selection) {
        this(selection.getSkill().getId(), selection.getSkill().getName(), selection.getDirection());
    }
}
