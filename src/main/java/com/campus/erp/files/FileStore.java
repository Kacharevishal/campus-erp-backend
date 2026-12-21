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
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class FileStore {

    private static final Set<String> DEFAULT_EXTENSIONS = Set.of(
            "pdf", "png", "jpg", "jpeg", "gif", "webp",
            "doc", "docx", "xls", "xlsx", "csv", "txt"
    );

    private static final Set<String> DEFAULT_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/gif",
            "image/webp",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "text/csv",
            "text/plain",
            "application/csv"
    );

    private final Path directory;
    private final long maxBytes;
    private final Set<String> allowedExtensions;
    private final Set<String> allowedContentTypes;

    public FileStore(CampusProperties properties) {
        CampusProperties.Files files = properties.getFiles();
        this.directory = Path.of(files.getDirectory()).toAbsolutePath().normalize();
        this.maxBytes = files.getMaxBytes();
        this.allowedExtensions = parseList(files.getAllowedExtensions(), DEFAULT_EXTENSIONS);
        this.allowedContentTypes = parseList(files.getAllowedContentTypes(), DEFAULT_CONTENT_TYPES);
    }

    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Choose a file");
        }
        if (file.getSize() > maxBytes) {
            throw ApiException.badRequest("File exceeds the maximum allowed size");
        }

        String original = file.getOriginalFilename() == null ? "file" : Path.of(file.getOriginalFilename()).getFileName().toString();
        String extension = extensionOf(original);
        if (extension.isBlank() || !allowedExtensions.contains(extension)) {
            throw ApiException.badRequest("File type is not allowed");
        }

        String contentType = file.getContentType() == null ? "" : file.getContentType().trim().toLowerCase(Locale.ROOT);
        if (!contentType.isBlank() && !allowedContentTypes.contains(contentType)) {
            throw ApiException.badRequest("File content type is not allowed");
        }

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

    private static String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static Set<String> parseList(String raw, Set<String> defaults) {
        if (raw == null || raw.isBlank()) {
            return defaults;
        }
        return Stream.of(raw.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .map(item -> item.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }
}
