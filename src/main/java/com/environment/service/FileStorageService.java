package com.environment.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.IIOException;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FileStorageService {
    private static final long MAX_INPUT = 5_000_000L;
    private static final long MAX_PIXELS = 12_000_000L;
    private static final long MAX_OUTPUT = 12_000_000L;

    @Value("${uploads.dir:uploads}")
    private String uploadsDir;

    public String saveFile(MultipartFile file) throws IOException {
        if (file.isEmpty()) throw badImage("Choose a non-empty image");
        if (file.getSize() > MAX_INPUT)
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Image exceeds 5 MB");

        BufferedImage image;
        String format;
        try (InputStream raw = file.getInputStream();
             ImageInputStream input = ImageIO.createImageInputStream(raw)) {
            if (input == null) throw badImage("Invalid image");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw badImage("Only real JPEG and PNG images are accepted");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!format.equals("jpeg") && !format.equals("png"))
                    throw badImage("Only JPEG and PNG images are accepted");
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width < 1 || height < 1 || (long) width * height > MAX_PIXELS)
                    throw badImage("Image exceeds 12 megapixels");
                image = reader.read(0);
                if (image == null) throw badImage("Invalid image content");
            } finally { reader.dispose(); }
        } catch (IIOException e) {
            throw badImage("Image could not be decoded");
        }

        Path root = root();
        Files.createDirectories(root);
        String filename = UUID.randomUUID() + (format.equals("png") ? ".png" : ".jpg");
        Path temporary = Files.createTempFile(root, "upload-", ".tmp");
        try {
            // Re-encode the decoded pixels instead of storing the original bytes or metadata.
            if (!ImageIO.write(image, format, temporary.toFile())) throw badImage("Unsupported image encoding");
            if (Files.size(temporary) > MAX_OUTPUT)
                throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Processed image is too large");
            Files.move(temporary, root.resolve(filename));
        } finally {
            image.flush();
            Files.deleteIfExists(temporary);
        }
        return "/uploads/" + filename;
    }

    public StoredImage load(String filename) throws IOException {
        if (filename == null || !filename.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(png|jpe?g)"))
            throw missing();
        Path path = root().resolve(filename).normalize();
        if (!path.startsWith(root()) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw missing();
        boolean png = filename.toLowerCase(Locale.ROOT).endsWith(".png");
        byte[] header;
        try (InputStream input = Files.newInputStream(path)) { header = input.readNBytes(8); }
        boolean validPng = header.length == 8 && (header[0] & 255) == 137 && header[1] == 80
                && header[2] == 78 && header[3] == 71 && header[4] == 13 && header[5] == 10
                && header[6] == 26 && header[7] == 10;
        boolean validJpeg = header.length >= 3 && (header[0] & 255) == 255
                && (header[1] & 255) == 216 && (header[2] & 255) == 255;
        if (png ? !validPng : !validJpeg) throw missing();
        return new StoredImage(new UrlResource(path.toUri()), png ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG);
    }
    private Path root() { return Paths.get(uploadsDir).toAbsolutePath().normalize(); }
    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found");
    }
    private ResponseStatusException badImage(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }
    public record StoredImage(Resource resource, MediaType mediaType) {}
}
