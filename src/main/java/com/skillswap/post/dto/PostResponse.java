package com.skillswap.post.dto;

import com.skillswap.post.entity.Post;
import com.skillswap.post.entity.PostType;
import java.time.Instant;

public record PostResponse(long id, long authorId, String displayName, String profileImageUrl,
                           PostType type, String content, Long skillId, String skillName,
                           Instant createdAt, Instant updatedAt, String language) {
    public static PostResponse from(Post post) {
        var author = post.getAuthor();
        var skill = post.getSkill();
        return new PostResponse(post.getId(), author.getId(), author.getDisplayName(),
                author.getProfileImageUrl(), post.getType(), post.getContent(),
                skill == null ? null : skill.getId(), skill == null ? null : skill.getName(),
                post.getCreatedAt(), post.getUpdatedAt(), post.getLanguage());
    }
}
