package com.educloud.storage;

import com.educloud.config.EduCloudProperties;
import com.educloud.entity.enums.StorageProvider;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ResourceNotFoundException;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.UUID;

/**
 * Private AWS S3 storage adapter activated when {@code educloud.storage.type=s3}.
 *
 * <p>Security design:
 * <ul>
 *   <li>Uses {@link DefaultCredentialsProvider} (EC2 IAM Instance Profile / ECS task role /
 *       environment chain) — never hardcodes or reads static access keys from application config.</li>
 *   <li>Stores objects under randomized UUID keys with SSE-AES256 encryption.</li>
 *   <li>Generates short-lived presigned GET URLs with {@code Content-Disposition: attachment};
 *       callers in {@code DocumentService} enforce RBAC/IDOR checks before requesting a URL.</li>
 *   <li>Validates storage keys to reject path-traversal sequences or unexpected characters.</li>
 * </ul>
 */
@Service
@ConditionalOnProperty(name = "educloud.storage.type", havingValue = "s3")
public class S3StorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(S3StorageService.class);
    private static final String KEY_PREFIX = "documents/";

    private final EduCloudProperties.Storage storageProps;
    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final boolean ownsClients;

    @Autowired
    public S3StorageService(EduCloudProperties properties) {
        this.storageProps = properties.getStorage();
        requireBucketConfigured();
        Region region = Region.of(
                storageProps.getS3Region() != null && !storageProps.getS3Region().isBlank()
                        ? storageProps.getS3Region()
                        : "ap-south-1"
        );
        DefaultCredentialsProvider credentialsProvider = DefaultCredentialsProvider.builder().build();
        this.s3Client = S3Client.builder()
                .region(region)
                .credentialsProvider(credentialsProvider)
                .build();
        this.s3Presigner = S3Presigner.builder()
                .region(region)
                .credentialsProvider(credentialsProvider)
                .build();
        this.ownsClients = true;
    }

    /** Package-private constructor for unit testing with mocked AWS clients. */
    S3StorageService(EduCloudProperties properties, S3Client s3Client, S3Presigner s3Presigner) {
        this.storageProps = properties.getStorage();
        requireBucketConfigured();
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.ownsClients = false;
    }

    @Override
    public StorageProvider getProvider() {
        return StorageProvider.S3;
    }

    @Override
    public String store(MultipartFile file, String safeExtension) {
        requireBucketConfigured();
        String ext = (safeExtension == null || safeExtension.isBlank()) ? "" : "." + safeExtension.replaceAll("[^a-zA-Z0-9]", "");
        String key = KEY_PREFIX + UUID.randomUUID() + ext;
        String contentType = (file.getContentType() != null && !file.getContentType().isBlank())
                ? file.getContentType()
                : "application/octet-stream";

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(storageProps.getS3Bucket())
                .key(key)
                .contentType(contentType)
                .contentLength(file.getSize())
                .serverSideEncryption(ServerSideEncryption.AES256)
                .build();

        try (InputStream in = file.getInputStream()) {
            s3Client.putObject(request, RequestBody.fromInputStream(in, file.getSize()));
            return key;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read uploaded file stream for S3 upload.", ex);
        } catch (S3Exception ex) {
            log.error("S3 putObject failed for bucket={} status={}", storageProps.getS3Bucket(), ex.statusCode());
            throw new IllegalStateException("Failed to store uploaded file in S3.", ex);
        }
    }

    @Override
    public Resource load(String storageKey) {
        requireBucketConfigured();
        String safeKey = validateStorageKey(storageKey);

        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(storageProps.getS3Bucket())
                .key(safeKey)
                .build();

        try {
            ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(request);
            return new ByteArrayResource(objectBytes.asByteArray());
        } catch (NoSuchKeyException ex) {
            throw new ResourceNotFoundException("Stored document object could not be found in S3.");
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new ResourceNotFoundException("Stored document object could not be found in S3.");
            }
            log.error("S3 getObjectAsBytes failed for bucket={} status={}", storageProps.getS3Bucket(), ex.statusCode());
            throw new IllegalStateException("Failed to load document from S3.", ex);
        }
    }

    @Override
    public void delete(String storageKey) {
        requireBucketConfigured();
        String safeKey = validateStorageKey(storageKey);

        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(storageProps.getS3Bucket())
                .key(safeKey)
                .build();

        try {
            s3Client.deleteObject(request);
        } catch (S3Exception ex) {
            log.warn("S3 deleteObject failed for bucket={} status={}", storageProps.getS3Bucket(), ex.statusCode());
        }
    }

    @Override
    public String resolveDownloadUrl(Long documentId, String storageKey) {
        requireBucketConfigured();
        String safeKey = validateStorageKey(storageKey);

        int ttlMinutes = Math.min(Math.max(storageProps.getPresignedUrlMinutes(), 1), 60);
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(storageProps.getS3Bucket())
                .key(safeKey)
                .responseContentDisposition("attachment")
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(ttlMinutes))
                .getObjectRequest(getObjectRequest)
                .build();

        PresignedGetObjectRequest presigned = s3Presigner.presignGetObject(presignRequest);
        return presigned.url().toString();
    }

    @PreDestroy
    public void shutdown() {
        if (!ownsClients) {
            return;
        }
        try {
            s3Presigner.close();
        } finally {
            s3Client.close();
        }
    }

    private void requireBucketConfigured() {
        if (storageProps.getS3Bucket() == null || storageProps.getS3Bucket().isBlank()) {
            throw new IllegalStateException("educloud.storage.s3-bucket (AWS_S3_BUCKET) must be configured when STORAGE_TYPE=s3.");
        }
    }

    private String validateStorageKey(String storageKey) {
        if (storageKey == null || storageKey.isBlank()
                || storageKey.contains("..")
                || storageKey.contains("\\")
                || storageKey.startsWith("/")
                || !storageKey.startsWith(KEY_PREFIX)) {
            throw new BadRequestException("Invalid S3 storage key.");
        }
        return storageKey;
    }
}
