package com.skillswap.user.repository;

import com.skillswap.user.dto.MemberResult;
import com.skillswap.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface DiscoveryRepository extends Repository<User, Long> {
    String FILTER = """
            FROM users u
            LEFT JOIN (SELECT recipient_id, round(avg(rating),2) score, count(*) total
                       FROM reviews GROUP BY recipient_id) r ON r.recipient_id=u.id
            WHERE NOT EXISTS (SELECT 1 FROM hidden_members WHERE viewer=:me AND member=u.id)
            AND (:language='' OR EXISTS (SELECT 1 FROM user_languages WHERE user_id=u.id AND language=:language))
            AND u.id<>:me AND coalesce(r.score,0)>=:rating
            AND strpos(lower(coalesce(u.location,'')),lower(:location))>0
            AND (strpos(lower(u.display_name),lower(:q))>0 OR EXISTS (
                SELECT 1 FROM user_skills pick JOIN skills sk ON sk.id=pick.skill_id
                WHERE pick.user_id=u.id AND strpos(lower(sk.name),lower(:q))>0))
            AND (:teach=0 OR EXISTS (SELECT 1 FROM user_skills t
                 WHERE t.user_id=u.id AND t.direction='TEACH' AND t.skill_id=:teach))
            AND (:learn=0 OR EXISTS (SELECT 1 FROM user_skills l
                 WHERE l.user_id=u.id AND l.direction='LEARN' AND l.skill_id=:learn))
            """;

    @Query(nativeQuery=true, countQuery="SELECT count(*) " + FILTER, value="""
            SELECT u.id, u.display_name AS "displayName", u.profile_image_url AS "profileImageUrl",
                   u.bio, u.location,
                   (SELECT string_agg(language, ', ' ORDER BY language) FROM user_languages WHERE user_id=u.id) AS languages, r.score AS "averageRating", coalesce(r.total,0) AS "reviewCount",
                   (SELECT string_agg(s.name, ', ' ORDER BY s.name) FROM user_skills t JOIN skills s ON t.skill_id=s.id
                    WHERE t.user_id=u.id AND t.direction='TEACH') AS teaches,
                   (SELECT string_agg(s.name, ', ' ORDER BY s.name) FROM user_skills t JOIN skills s ON t.skill_id=s.id
                    WHERE t.user_id=u.id AND t.direction='LEARN') AS learns
            """ + FILTER + """
            ORDER BY CASE WHEN :byRating THEN r.score END DESC NULLS LAST, lower(u.display_name), u.id
            """)
    Page<MemberResult> search(long me, String q, String location, String language, long teach, long learn,
                              double rating, boolean byRating, Pageable pageable);
}
