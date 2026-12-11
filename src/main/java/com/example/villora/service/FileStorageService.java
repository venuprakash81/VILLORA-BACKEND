
package com.example.villora.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import java.util.Set;

@Service
public class FileStorageService {

    private final Path uploadPath =
            Paths.get("uploads/owners").toAbsolutePath().normalize();

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "webp");

    public FileStorageService() throws IOException {
        Files.createDirectories(uploadPath);
    }

    public String saveImage(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image is required");
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("Image must be below 5 MB");
        }

        String original = file.getOriginalFilename();

        if (original == null || !original.contains(".")) {
            throw new IllegalArgumentException("Invalid image filename");
        }

        String extension = original.substring(
                original.lastIndexOf(".") + 1
        ).toLowerCase();

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported image format");
        }

        String filename = UUID.randomUUID() + "." + extension;

        Path destination = uploadPath.resolve(filename).normalize();

        if (!destination.startsWith(uploadPath)) {
            throw new IllegalArgumentException("Invalid file path");
        }

        Files.copy(
                file.getInputStream(),
                destination,
                StandardCopyOption.REPLACE_EXISTING
        );

        return filename;
    }
}
