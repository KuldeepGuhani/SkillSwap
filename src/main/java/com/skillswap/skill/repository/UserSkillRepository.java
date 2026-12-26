package com.skillswap.skill.repository;

import com.skillswap.skill.entity.Direction;
import com.skillswap.skill.entity.UserSkill;
import com.skillswap.user.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface UserSkillRepository extends JpaRepository<UserSkill, Long> {
    @Query(nativeQuery=true, value="""
            SELECT u.* FROM users u WHERE u.id<>:userId
            AND NOT EXISTS (SELECT 1 FROM hidden_members WHERE viewer=:userId AND member=u.id)
            AND EXISTS (SELECT 1 FROM user_skills mine JOIN user_skills theirs USING(skill_id)
              WHERE mine.user_id=:userId AND theirs.user_id=u.id AND mine.direction='LEARN' AND theirs.direction='TEACH')
            AND EXISTS (SELECT 1 FROM user_skills mine JOIN user_skills theirs USING(skill_id)
              WHERE mine.user_id=:userId AND theirs.user_id=u.id AND mine.direction='TEACH' AND theirs.direction='LEARN')
            ORDER BY u.display_name,u.id
            """)
    List<User> findMatches(long userId);

    @EntityGraph(attributePaths = "skill")
    List<UserSkill> findByUserIdOrderBySkillNameAscDirectionAsc(long userId);

    // PostgreSQL ignores repeated selections, even if two requests arrive together.
    @Modifying
    @Query(value = """
            INSERT INTO user_skills (user_id, skill_id, direction)
            VALUES (:userId, :skillId, :direction)
            ON CONFLICT (user_id, skill_id, direction) DO NOTHING
            """, nativeQuery = true)
    void selectSkill(long userId, long skillId, String direction);

    @Modifying
    @Query("""
            delete from UserSkill s
            where s.user.id = :userId and s.skill.id = :skillId and s.direction = :direction
            """)
    void removeSkill(long userId, long skillId, Direction direction);
}
