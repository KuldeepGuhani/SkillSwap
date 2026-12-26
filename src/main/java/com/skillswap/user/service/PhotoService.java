package com.skillswap.user.service;

import com.skillswap.user.entity.ProfilePhoto;
import com.skillswap.user.repository.ProfilePhotoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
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

    private byte[] resize(MultipartFile file) {
        if (file.getSize() > 2097152) throw new ResponseStatusException(PAYLOAD_TOO_LARGE);
        try (var input = new MemoryCacheImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalid();
            var reader = readers.next();
            try {
                if (!"JPEG".equalsIgnoreCase(reader.getFormatName()) && !"PNG".equalsIgnoreCase(reader.getFormatName())) {
                    throw invalid();
                }
                reader.setInput(input);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 8192 || h > 8192 || (long) w*h > 16000000) throw invalid();
                var source = reader.read(0);
                int side = Math.min(w,h), size = Math.min(side,512);
                int x = (w-side)/2, y = (h-side)/2;
                var output = new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
                var graphics = output.createGraphics();
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    graphics.drawImage(source,0,0,size,size,x,y,x+side,y+side,null);
                } finally {
                    graphics.dispose();
                }
                var bytes = new ByteArrayOutputStream();
                ImageIO.write(output,"png",bytes);
                return bytes.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException e) {
            throw invalid();
        }
    }

    private ResponseStatusException invalid() {
        return new ResponseStatusException(BAD_REQUEST, "Choose a valid JPEG or PNG up to 16 megapixels");
    }

    @Transactional
    public void replace(long id, MultipartFile file) {
        byte[] image = resize(file);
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
