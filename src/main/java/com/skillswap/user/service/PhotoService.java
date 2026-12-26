package com.skillswap.user.service;

import com.skillswap.user.entity.ProfilePhoto;
import com.skillswap.user.repository.ProfilePhotoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.skillswap.common.ImageUpload;
import java.util.UUID;
import static org.springframework.http.HttpStatus.*;

@Service
public class PhotoService {
    private final UserService users;
    private final ProfilePhotoRepository photos;

    public PhotoService(UserService users, ProfilePhotoRepository photos) {
        this.users = users;
        this.photos = photos;
    }

    @Transactional
    public void replace(long id, MultipartFile file) {
        byte[] image = ImageUpload.resize(file,true);
        var user = users.findUser(id);
        photos.save(new ProfilePhoto(id,image));
        user.setProfileImageUrl("/api/users/" + id + "/photo?v=" + UUID.randomUUID());
    }

    @Transactional
    public void remove(long id) {
        users.findUser(id).setProfileImageUrl(null);
        photos.deleteById(id);
    }

    public byte[] get(long id) {
        return photos.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND)).image();
    }
}
