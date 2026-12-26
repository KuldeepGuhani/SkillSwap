package com.skillswap.post.entity;

import com.skillswap.skill.entity.Skill;
import com.skillswap.user.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "posts")
public class Post {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User author;
    @ManyToOne(fetch = FetchType.LAZY)
    private Skill skill;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PostType type;
    @Column(nullable = false, length = 2000)
    private String content;
    private String language = "English";
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    private Instant createdAt;
    private Instant updatedAt;

    protected Post() {}

    public Post(User author, PostType type, String content, Skill skill) {
        this.author = author;
        edit(type, content, skill);
        createdAt = updatedAt;
    }

    public void edit(PostType type, String content, Skill skill) {
        this.type = type;
        this.content = content.strip();
        this.skill = skill;
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getAuthor() { return author; }
    public Skill getSkill() { return skill; }
    public PostType getType() { return type; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
