package com.environment.controller;

import com.environment.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

@RestController
@RequiredArgsConstructor
public class FileController {
    private final FileStorageService files;

    @PostMapping({"/api/files/upload", "/api/upload"})
    public ResponseEntity<String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(files.saveFile(file));
    }
    @GetMapping("/uploads/{filename:.+}")
    public ResponseEntity<Resource> view(@PathVariable String filename) throws IOException {
        return image(filename, false);
    }
    @GetMapping("/api/files/download/{filename:.+}")
    public ResponseEntity<Resource> download(@PathVariable String filename) throws IOException {
        return image(filename, true);
    }
    private ResponseEntity<Resource> image(String filename, boolean attachment) throws IOException {
        var image = files.load(filename);
        ContentDisposition disposition = (attachment ? ContentDisposition.attachment()
                : ContentDisposition.inline()).filename(filename).build();
        return ResponseEntity.ok().contentType(image.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(image.resource());
    }
}
