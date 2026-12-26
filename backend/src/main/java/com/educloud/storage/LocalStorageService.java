package com.educloud.storage;

import com.educloud.config.EduCloudProperties;
import com.educloud.entity.enums.StorageProvider;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ResourceNotFoundException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Local filesystem implementation used in development and automated tests.
 * Stores files under UUID keys with strict canonical path-traversal guards.
 */
@Service
@ConditionalOnProperty(name = "educloud.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalStorageService implements StorageService {

    private final Path rootDir;

    public LocalStorageService(EduCloudProperties properties) {
        this.rootDir = Path.of(properties.getStorage().getLocalDir()).toAbsolutePath().normalize();
    }

    @Override
    public StorageProvider getProvider() {
        return StorageProvider.LOCAL;
    }

    @Override
    public String store(MultipartFile file, String safeExtension) {
        try {
            Files.createDirectories(rootDir);
            String key = UUID.randomUUID() + (safeExtension.isEmpty() ? "" : "." + safeExtension);
            Path target = resolveSafe(key);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return key;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file locally.", ex);
        }
    }

    @Override
    public Resource load(String storageKey) {
        try {
            Path file = resolveSafe(storageKey);
            if (!Files.exists(file) || !Files.isReadable(file)) {
                throw new ResourceNotFoundException("Stored document file could not be found.");
            }
            return new UrlResource(file.toUri());
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid stored document location.");
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Path file = resolveSafe(storageKey);
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // Best-effort cleanup so metadata deletion stays consistent.
        }
    }

    @Override
    public String resolveDownloadUrl(Long documentId, String storageKey) {
        return "/api/v1/documents/" + documentId + "/download";
    }

    private Path resolveSafe(String storageKey) {
        if (storageKey == null || storageKey.isBlank() || storageKey.contains("..") || storageKey.contains("/") || storageKey.contains("\\")) {
            throw new BadRequestException("Invalid storage key.");
        }
        Path resolved = rootDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new BadRequestException("Path traversal attempt rejected.");
        }
        return resolved;
    }
}
