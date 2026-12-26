package com.skillswap.user.controller;

import com.skillswap.user.service.PhotoService;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users")
public class PhotoController {
    private final PhotoService photos;

    public PhotoController(PhotoService photos) { this.photos = photos; }

    @PutMapping(value="/me/photo", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void replace(@AuthenticationPrincipal Jwt jwt, @RequestParam MultipartFile file) {
        photos.replace(Long.parseLong(jwt.getSubject()), file);
    }

    @DeleteMapping("/me/photo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt) {
        photos.remove(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping(value="/{id}/photo", produces=MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> get(@PathVariable long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(photos.get(id));
    }
}
