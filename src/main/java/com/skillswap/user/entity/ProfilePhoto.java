package com.skillswap.user.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "profile_photos")
public class ProfilePhoto {
    @Id @Column(name="user_id")
    private Long id;
    @Column(nullable=false)
    private byte[] image;

    protected ProfilePhoto() {}
    public ProfilePhoto(long id, byte[] image) {
        this.id = id;
        this.image = image;
    }
    public byte[] image() { return image; }
}
