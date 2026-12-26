package com.skillswap.user.service;

import com.skillswap.user.dto.UpdateProfileRequest;
import com.skillswap.user.entity.User;
import com.skillswap.user.repository.UserRepository;
import com.skillswap.user.repository.ProfilePhotoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {
    private final UserRepository users;

    private final ProfilePhotoRepository photos;

    public UserService(UserRepository users, ProfilePhotoRepository photos) {
        this.users = users;
        this.photos = photos;
    }

    public User findUser(long id) {
        return users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional
    public User updateProfile(long id, UpdateProfileRequest request) {
        User user = findUser(id);
        String url = request.profileImageUrl();
        if (user.getProfileImageUrl() != null && user.getProfileImageUrl().startsWith("/api/users/")) {
            if (url == null || url.isBlank()) url = user.getProfileImageUrl();
            else photos.deleteById(id);
        }
        user.updateProfile(request.displayName(), request.bio(), request.location(), url);
        return users.saveAndFlush(user);
    }
}
