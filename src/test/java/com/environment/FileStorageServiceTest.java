package com.environment;
import com.environment.service.FileStorageService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {
    @TempDir Path directory;
    private FileStorageService files;
    @BeforeEach void setup() {
        files = new FileStorageService();
        ReflectionTestUtils.setField(files, "uploadsDir", directory.toString());
    }
    @Test void acceptsAndReencodesValidPng() throws Exception {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), "png", bytes);
        String url = files.saveFile(new MockMultipartFile("file", "misleading.html", "application/octet-stream", bytes.toByteArray()));
        assertTrue(url.endsWith(".png"));
        var image = files.load(url.substring("/uploads/".length()));
        assertEquals("image/png", image.mediaType().toString());
        try (var input = image.resource().getInputStream()) {
            assertEquals(10, ImageIO.read(input).getWidth());
        }
    }
    @Test void rejectsDisguisedHtml() {
        var bad = new MockMultipartFile("file", "fake.png", "image/png", "<html>not an image</html>".getBytes());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class, () -> files.saveFile(bad)).getStatusCode());
    }
    @Test void rejectsEmptyUpload() {
        var empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class, () -> files.saveFile(empty)).getStatusCode());
    }
    @Test void rejectsOversizedUpload() {
        var big = new MockMultipartFile("file", "big.png", "image/png", new byte[5_000_001]);
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, assertThrows(ResponseStatusException.class, () -> files.saveFile(big)).getStatusCode());
    }
    @Test void rejectsUnsafeFilePath() {
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class, () -> files.load("../private.txt")).getStatusCode());
    }
}
