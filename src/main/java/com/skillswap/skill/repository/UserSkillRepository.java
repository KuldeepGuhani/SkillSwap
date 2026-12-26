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
    @Query("""
            select u from User u
            where u.id <> :userId
              and exists (
                  select 1 from UserSkill mine, UserSkill theirs
                  where mine.user.id = :userId and theirs.user = u
                    and mine.skill = theirs.skill
                    and mine.direction = LEARN and theirs.direction = TEACH
              )
              and exists (
                  select 1 from UserSkill mine, UserSkill theirs
                  where mine.user.id = :userId and theirs.user = u
                    and mine.skill = theirs.skill
                    and mine.direction = TEACH and theirs.direction = LEARN
              )
            order by u.displayName, u.id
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
