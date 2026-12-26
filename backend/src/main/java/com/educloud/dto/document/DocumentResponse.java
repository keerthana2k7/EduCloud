package com.educloud.dto.document;

import com.educloud.entity.enums.DocumentType;
import com.educloud.entity.enums.StorageProvider;

import java.time.Instant;

public record DocumentResponse(
        Long id,
        Long ownerUserId,
        Long studentId,
        DocumentType documentType,
        String originalFilename,
        String contentType,
        Long fileSizeBytes,
        StorageProvider storageProvider,
        String downloadUrl,
        Instant createdAt
) {
}
