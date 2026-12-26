package com.skillswap.common;

import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import static org.springframework.http.HttpStatus.*;

public final class ImageUpload {
    private ImageUpload() {}

    public static byte[] resize(MultipartFile file, boolean avatar) {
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
                int sw = avatar ? Math.min(w,h) : w, sh = avatar ? sw : h;
                double scale = Math.min(1.0, (avatar ? 512.0 : 1440.0)/Math.max(sw,sh));
                int width = Math.max(1,(int)Math.round(sw*scale));
                int height = Math.max(1,(int)Math.round(sh*scale));
                int x = (w-sw)/2, y = (h-sh)/2;
                var output = new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
                var graphics = output.createGraphics();
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    graphics.drawImage(source,0,0,width,height,x,y,x+sw,y+sh,null);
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

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(BAD_REQUEST, "Choose a valid JPEG or PNG up to 16 megapixels");
    }

}
