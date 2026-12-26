package com.skillswap.user.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/users")
public class MemberCardsController {
    private final JdbcClient db;

    public MemberCardsController(JdbcClient db) {
        this.db = db;
    }

    public record Selection(@NotEmpty @Size(max=50) List<@NotNull @Positive Long> ids) {}

    // Only fields already visible on a member's public profile and skills page.
    @PostMapping("/cards")
    public List<Map<String,Object>> cards(@Valid @RequestBody Selection input) {
        var cards = db.sql("""
                SELECT u.id, u.display_name AS "displayName", u.bio, u.location,
                       u.profile_image_url AS "profileImageUrl", r.score AS "averageRating",
                       coalesce(r.total,0) AS "reviewCount"
                FROM users u LEFT JOIN (
                    SELECT recipient_id, round(avg(rating),2) score, count(*) total
                    FROM reviews WHERE recipient_id IN (:ids) GROUP BY recipient_id
                ) r ON r.recipient_id=u.id
                WHERE u.id IN (:ids)
                """).param("ids",input.ids()).query().listOfRows();
        var byMember = new HashMap<Long,List<Map<String,Object>>>();
        var skills = db.sql("""
                SELECT t.user_id, t.skill_id AS "skillId", s.name, t.direction
                FROM user_skills t JOIN skills s ON s.id=t.skill_id
                WHERE t.user_id IN (:ids) ORDER BY s.name, t.direction
                """).param("ids",input.ids()).query().listOfRows();
        for (var skill : skills) {
            long id = ((Number)skill.remove("user_id")).longValue();
            byMember.computeIfAbsent(id, ignored -> new ArrayList<>()).add(skill);
        }
        for (var card : cards) {
            card.put("skills", byMember.getOrDefault(card.get("id"),List.of()));
        }
        return cards;
    }
}
