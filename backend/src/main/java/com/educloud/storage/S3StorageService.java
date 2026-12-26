package com.educloud.storage;

import com.educloud.config.EduCloudProperties;
import com.educloud.entity.enums.StorageProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Private AWS S3 adapter activated when {@code educloud.storage.type=s3}.
 *
 * <p>Uses private bucket object keys and short-lived presigned GET URLs in AWS deployments.
 * Wire {@code software.amazon.awssdk:s3} ({@code S3Client} + {@code S3Presigner}) with IAM
 * instance-profile credentials during Module 10 AWS deployment setup.
 */
@Service
@ConditionalOnProperty(name = "educloud.storage.type", havingValue = "s3")
public class S3StorageService implements StorageService {

    private final EduCloudProperties.Storage storageProps;

    public S3StorageService(EduCloudProperties properties) {
        this.storageProps = properties.getStorage();
    }

    @Override
    public StorageProvider getProvider() {
        return StorageProvider.S3;
    }

    @Override
    public String store(MultipartFile file, String safeExtension) {
        throw notWired();
    }

    @Override
    public Resource load(String storageKey) {
        throw notWired();
    }

    @Override
    public void delete(String storageKey) {
        throw notWired();
    }

    @Override
    public String resolveDownloadUrl(Long documentId, String storageKey) {
        throw notWired();
    }

    private UnsupportedOperationException notWired() {
        return new UnsupportedOperationException(
                "AWS S3 storage adapter requires software.amazon.awssdk:s3 and bucket '"
                        + storageProps.getS3Bucket() + "' configured in region '" + storageProps.getS3Region() + "'."
        );
    }
}
