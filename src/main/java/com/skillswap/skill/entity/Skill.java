package com.skillswap.skill.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "skills")
public class Skill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    protected Skill() {}

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
