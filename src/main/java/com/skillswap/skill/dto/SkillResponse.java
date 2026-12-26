package com.skillswap.skill.dto;

import com.skillswap.skill.entity.Skill;

public record SkillResponse(Long id, String name) {
    public SkillResponse(Skill skill) {
        this(skill.getId(), skill.getName());
    }
}
