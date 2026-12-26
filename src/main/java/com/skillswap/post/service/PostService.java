package com.skillswap.post.service;

import com.skillswap.post.dto.*;
import com.skillswap.common.ImageUpload;
import org.springframework.web.multipart.MultipartFile;
import com.skillswap.post.entity.Post;
import com.skillswap.post.repository.PostRepository;
import com.skillswap.skill.entity.Skill;
import com.skillswap.skill.repository.SkillRepository;
import com.skillswap.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional(readOnly = true)
public class PostService {
    private final CommunityService community;
    private final PostRepository posts;
    private final UserRepository users;
    private final SkillRepository skills;

    public PostService(PostRepository posts, UserRepository users, SkillRepository skills, CommunityService community) {
        this.community = community;
        this.posts = posts;
        this.users = users;
        this.skills = skills;
    }

    @Transactional
    public PostResponse create(long member, PostRequest input) {
        var post = new Post(users.getReferenceById(member), input.type(), input.content(), tag(input.skillId()));
        post.setLanguage(community.language(input.language()));
        return PostResponse.from(posts.save(post));
    }

    @Transactional
    public PostResponse update(long member, long id, PostRequest input) {
        var post = owned(member, id);
        if (input.language() != null) post.setLanguage(community.language(input.language()));
        post.edit(input.type(), input.content(), tag(input.skillId()));
        posts.flush();
        return PostResponse.from(post);
    }

    @Transactional
    public void delete(long member, long id) {
        var post = owned(member, id);
        community.clearNotices(id);
        posts.delete(post);
        posts.flush();
    }

    @Transactional
    public PostResponse publish(long member, Long id, PostRequest input, MultipartFile image, boolean remove) {
        var post = id == null ? create(member,input) : update(member,id,input);
        if (image != null) community.saveImage(post.id(),ImageUpload.resize(image,false));
        else if (remove) community.saveImage(post.id(),null);
        return post;
    }

    private Post find(long id) {
        return posts.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    private Post owned(long member, long id) {
        var post = find(id);
        if (post.getAuthor().getId() != member) throw new ResponseStatusException(FORBIDDEN);
        return post;
    }

    private Skill tag(Long id) {
        return id == null ? null : skills.findById(id)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Unknown skill"));
    }
}
