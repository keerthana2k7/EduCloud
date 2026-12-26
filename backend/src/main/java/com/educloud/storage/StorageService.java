package com.educloud.storage;

import com.educloud.entity.enums.StorageProvider;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Storage strategy abstraction decoupling document services from local disk vs. private AWS S3.
 */
public interface StorageService {

    StorageProvider getProvider();

    /**
     * Persists a validated file and returns the unique storage key.
     */
    String store(MultipartFile file, String safeExtension);

    Resource load(String storageKey);

    void delete(String storageKey);

    /**
     * Returns either a backend API download URL (local dev) or a short-lived presigned URL (S3 prod).
     */
    String resolveDownloadUrl(Long documentId, String storageKey);
}
