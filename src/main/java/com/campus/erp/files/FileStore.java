package com.campus.erp.files;

import com.campus.erp.common.ApiException;
import com.campus.erp.config.CampusProperties;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class FileStore {

    private final Path directory;

    public FileStore(CampusProperties properties) {
        this.directory = Path.of(properties.getFiles().getDirectory()).toAbsolutePath().normalize();
    }

    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Choose a file");
        }
        String original = file.getOriginalFilename() == null ? "file" : Path.of(file.getOriginalFilename()).getFileName().toString();
        String key = UUID.randomUUID() + "-" + original.replaceAll("[^A-Za-z0-9._-]", "_");
        try {
            Files.createDirectories(directory);
            Path target = resolve(key);
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target);
            }
            return key;
        } catch (IOException exception) {
            throw ApiException.badRequest("The file could not be stored");
        }
    }

    public Resource load(String key) {
        Path path = resolve(key);
        if (!Files.exists(path)) {
            throw ApiException.notFound("File not found");
        }
        return new FileSystemResource(path);
    }

    private Path resolve(String key) {
        if (key == null || key.isBlank() || key.contains("..") || key.contains("/") || key.contains("\\")) {
            throw ApiException.notFound("File not found");
        }
        Path path = directory.resolve(key).normalize();
        if (!path.startsWith(directory)) {
            throw ApiException.notFound("File not found");
        }
        return path;
    }
}
