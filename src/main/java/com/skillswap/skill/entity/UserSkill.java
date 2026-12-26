package com.skillswap.skill.entity;

import com.skillswap.user.entity.User;
import jakarta.persistence.*;

@Entity
@Table(name = "user_skills", uniqueConstraints = @UniqueConstraint(
        columnNames = {"user_id", "skill_id", "direction"}))
public class UserSkill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Direction direction;

    protected UserSkill() {}

    public Skill getSkill() {
        return skill;
    }

    public Direction getDirection() {
        return direction;
    }
}
