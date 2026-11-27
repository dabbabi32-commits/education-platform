package com.example.education_platform.ServiceImlpl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.NoSuchElementException;
import java.util.UUID;

// Keeps the video files on the server's disk, outside any folder that is served publicly.
// Later this can be replaced by a cloud storage / video hosting service without touching the controllers.
@Slf4j
@Service
public class VideoStorageImpl {

    public record Stored(String fileName, String contentType, long size) {}

    private final Path root;

    public VideoStorageImpl(@Value("${app.video.storage-dir:uploads/videos}") String directory) throws IOException {
        this.root = Path.of(directory).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    public Stored store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please choose a video file");
        }
        try {
            String contentType = detectType(file);
            String extension = contentType.equals("video/webm") ? ".webm" : ".mp4";
            String fileName = UUID.randomUUID() + extension;
            Path target = root.resolve(fileName).normalize();
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target);
            }
            return new Stored(fileName, contentType, Files.size(target));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the video file", e);
        }
    }

    // Looks at the first bytes of the file, not at its name or at what the browser claims
    private String detectType(MultipartFile file) throws IOException {
        byte[] head = new byte[12];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.readNBytes(head, 0, head.length);
        }
        if (read == head.length) {
            boolean mp4 = head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p';
            if (mp4) {
                return "video/mp4";
            }
            boolean webm = (head[0] & 0xFF) == 0x1A && (head[1] & 0xFF) == 0x45
                    && (head[2] & 0xFF) == 0xDF && (head[3] & 0xFF) == 0xA3;
            if (webm) {
                return "video/webm";
            }
        }
        throw new IllegalArgumentException("Only MP4 and WebM videos are accepted");
    }

    public Resource load(String fileName) {
        Path path = root.resolve(fileName).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) {
            throw new NoSuchElementException("The video file was not found on the server");
        }
        return new FileSystemResource(path);
    }

    public void delete(String fileName) {
        try {
            Files.deleteIfExists(root.resolve(fileName).normalize());
        } catch (IOException e) {
            log.warn("Could not delete video file {}", fileName, e);
        }
    }
}
