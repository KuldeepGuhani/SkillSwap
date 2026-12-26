package com.skillswap.post.repository;

import com.skillswap.post.entity.Post;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface PostRepository extends JpaRepository<Post, Long> {
    @EntityGraph(attributePaths = {"author", "skill"})
    Slice<Post> findAllByOrderByCreatedAtDescIdDesc(Pageable page);

    @EntityGraph(attributePaths = {"author", "skill"})
    Slice<Post> findByAuthorIdOrderByCreatedAtDescIdDesc(long authorId, Pageable page);
}
