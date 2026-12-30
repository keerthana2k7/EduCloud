package com.educloud.storage;

import com.educloud.config.EduCloudProperties;
import com.educloud.entity.enums.StorageProvider;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class S3StorageServiceTest {

    private S3Client s3Client;
    private S3Presigner s3Presigner;
    private S3StorageService service;

    @BeforeEach
    void setUp() {
        EduCloudProperties properties = new EduCloudProperties();
        properties.getStorage().setType("s3");
        properties.getStorage().setS3Bucket("educloud-private-test-bucket");
        properties.getStorage().setS3Region("ap-south-1");
        properties.getStorage().setPresignedUrlMinutes(10);

        s3Client = mock(S3Client.class);
        s3Presigner = mock(S3Presigner.class);
        service = new S3StorageService(properties, s3Client, s3Presigner);
    }

    @Test
    void storeUploadsWithUuidKeyAndAes256Encryption() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "transcript.pdf", "application/pdf", "%PDF-1.7 sample".getBytes(StandardCharsets.UTF_8)
        );

        String key = service.store(file, "pdf");

        assertThat(service.getProvider()).isEqualTo(StorageProvider.S3);
        assertThat(key).startsWith("documents/").endsWith(".pdf");

        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().bucket()).isEqualTo("educloud-private-test-bucket");
        assertThat(captor.getValue().key()).isEqualTo(key);
        assertThat(captor.getValue().contentType()).isEqualTo("application/pdf");
        assertThat(captor.getValue().serverSideEncryption()).isEqualTo(ServerSideEncryption.AES256);
    }

    @Test
    void loadReturnsBytesAndTranslatesNoSuchKey() throws Exception {
        byte[] payload = "stored-bytes".getBytes(StandardCharsets.UTF_8);
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), payload));

        Resource resource = service.load("documents/abc-123.pdf");
        assertThat(resource.getContentAsByteArray()).isEqualTo(payload);

        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("missing").build());
        assertThatThrownBy(() -> service.load("documents/missing.pdf"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void resolveDownloadUrlCreatesShortLivedAttachmentPresignedUrl() throws Exception {
        PresignedGetObjectRequest presigned = mock(PresignedGetObjectRequest.class);
        when(presigned.url()).thenReturn(URI.create("https://educloud-private-test-bucket.s3.amazonaws.com/documents/abc.pdf?sig=ok").toURL());
        when(s3Presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenReturn(presigned);

        String url = service.resolveDownloadUrl(42L, "documents/abc.pdf");

        assertThat(url).startsWith("https://");
        ArgumentCaptor<GetObjectPresignRequest> captor = ArgumentCaptor.forClass(GetObjectPresignRequest.class);
        verify(s3Presigner).presignGetObject(captor.capture());
        assertThat(captor.getValue().signatureDuration()).isEqualTo(Duration.ofMinutes(10));
        assertThat(captor.getValue().getObjectRequest().responseContentDisposition()).isEqualTo("attachment");
    }

    @Test
    void deleteAndValidationRejectUnsafeKeysAndMissingBucket() {
        service.delete("documents/abc.pdf");
        verify(s3Client).deleteObject(any(DeleteObjectRequest.class));

        assertThatThrownBy(() -> service.load("documents/../secret.pdf"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.delete("other-prefix/abc.pdf"))
                .isInstanceOf(BadRequestException.class);

        EduCloudProperties emptyBucketProps = new EduCloudProperties();
        emptyBucketProps.getStorage().setType("s3");
        emptyBucketProps.getStorage().setS3Bucket("");
        assertThatThrownBy(() -> new S3StorageService(emptyBucketProps, s3Client, s3Presigner))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("AWS_S3_BUCKET");
    }
}
