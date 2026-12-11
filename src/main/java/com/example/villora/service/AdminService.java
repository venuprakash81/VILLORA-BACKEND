
package com.example.villora.service;

import com.example.villora.entity.Admin;
import com.example.villora.repository.AdminRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class AdminService {

    private final AdminRepository repository;
    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    public AdminService(AdminRepository repository) {
        this.repository = repository;
    }

    public Admin register(
            String name,
            String email,
            String password,
            String mobile,
            MultipartFile image) throws Exception {

        if (repository.findByEmail(email).isPresent()) {
            throw new RuntimeException("Email already exists");
        }

        if (image == null || image.isEmpty()) {
            throw new RuntimeException("Image required");
        }

        String type = image.getContentType();

        if (type == null ||
            !type.matches("image/(jpeg|png|webp)")) {
            throw new RuntimeException("Invalid image format");
        }

        String extension = switch (type) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };

        String filename = UUID.randomUUID() + extension;

        Path folder = Paths.get("uploads/admins");
        Files.createDirectories(folder);

        Files.copy(image.getInputStream(),
                folder.resolve(filename));

        Admin admin = new Admin();
        admin.setName(name);
        admin.setEmail(email);
        admin.setPassword(encoder.encode(password));
        admin.setMobile(mobile);
        admin.setImage("/uploads/admins/" + filename);

        return repository.save(admin);
    }
}
