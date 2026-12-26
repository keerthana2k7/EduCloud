package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.config.EduCloudProperties;
import com.educloud.dto.document.DocumentResponse;
import com.educloud.entity.Document;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.entity.enums.DocumentType;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.ForbiddenOperationException;
import com.educloud.exception.ResourceNotFoundException;
import com.educloud.repository.DocumentRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.repository.UserRepository;
import com.educloud.security.AccessControlService;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.storage.StorageService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class DocumentService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "webp", "txt", "doc", "docx");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/webp",
            "text/plain",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final StorageService storageService;
    private final AccessControlService accessControlService;
    private final AuditLogService auditLogService;
    private final long maxBytes;

    public DocumentService(DocumentRepository documentRepository,
                           UserRepository userRepository,
                           StudentRepository studentRepository,
                           StorageService storageService,
                           AccessControlService accessControlService,
                           AuditLogService auditLogService,
                           EduCloudProperties properties) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.storageService = storageService;
        this.accessControlService = accessControlService;
        this.auditLogService = auditLogService;
        this.maxBytes = (long) properties.getStorage().getMaxFileSizeMb() * 1024L * 1024L;
    }

    @Transactional
    public DocumentResponse upload(MultipartFile file, DocumentType documentType, Long studentId,
                                   EduCloudUserPrincipal principal, String ipAddress) {
        validateFile(file);

        String sanitizedFilename = sanitizeFilename(file.getOriginalFilename());
        String ext = extractExtension(sanitizedFilename);
        String contentType = normalizeContentType(file.getContentType(), ext);

        User uploader = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Student targetStudent = null;
        User owner = uploader;

        if (studentId != null) {
            accessControlService.requireCanViewStudent(principal, studentId);
            targetStudent = studentRepository.findById(studentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));
            owner = targetStudent.getUser();
        } else if (accessControlService.isStudent(principal)) {
            targetStudent = studentRepository.findByUserId(principal.getId()).orElse(null);
        }

        String storageKey = storageService.store(file, ext);

        Document doc = new Document();
        doc.setOwnerUser(owner);
        doc.setStudent(targetStudent);
        doc.setDocumentType(documentType);
        doc.setOriginalFilename(sanitizedFilename);
        doc.setContentType(contentType);
        doc.setFileSizeBytes(file.getSize());
        doc.setStorageProvider(storageService.getProvider());
        doc.setStorageKey(storageKey);
        doc.setUploadedByUser(uploader);

        Document saved = documentRepository.save(doc);

        if (documentType == DocumentType.PROFILE_PICTURE) {
            owner.setAvatarDocumentId(saved.getId());
            userRepository.save(owner);
        }

        auditLogService.record(
                uploader,
                "DOCUMENT_UPLOADED",
                "DOCUMENT",
                String.valueOf(saved.getId()),
                Map.of("documentType", documentType.name(), "provider", saved.getStorageProvider().name(), "size", saved.getFileSizeBytes()),
                ipAddress
        );
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listMyDocuments(Long userId) {
        return documentRepository.findByOwnerUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listStudentDocuments(Long studentId, EduCloudUserPrincipal principal) {
        accessControlService.requireCanViewStudent(principal, studentId);
        return documentRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse getMetadata(Long id, EduCloudUserPrincipal principal) {
        Document doc = findAndAuthorizeRead(id, principal);
        return toResponse(doc);
    }

    @Transactional(readOnly = true)
    public DownloadResult download(Long id, EduCloudUserPrincipal principal) {
        Document doc = findAndAuthorizeRead(id, principal);
        Resource resource = storageService.load(doc.getStorageKey());
        return new DownloadResult(doc.getOriginalFilename(), doc.getContentType(), resource);
    }

    @Transactional
    public void delete(Long id, EduCloudUserPrincipal principal, String ipAddress) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));
        if (!accessControlService.isAdmin(principal) && !doc.getOwnerUser().getId().equals(principal.getId())) {
            throw new ForbiddenOperationException("You are not authorized to delete this document.");
        }

        String storageKey = doc.getStorageKey();
        if (doc.getOwnerUser().getAvatarDocumentId() != null
                && doc.getOwnerUser().getAvatarDocumentId().equals(doc.getId())) {
            doc.getOwnerUser().setAvatarDocumentId(null);
            userRepository.save(doc.getOwnerUser());
        }

        documentRepository.delete(doc);
        storageService.delete(storageKey);

        auditLogService.record(
                userRepository.findById(principal.getId()).orElse(null),
                "DOCUMENT_DELETED",
                "DOCUMENT",
                String.valueOf(id),
                Map.of("originalFilename", doc.getOriginalFilename()),
                ipAddress
        );
    }

    private Document findAndAuthorizeRead(Long id, EduCloudUserPrincipal principal) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));
        if (accessControlService.isAdmin(principal) || doc.getOwnerUser().getId().equals(principal.getId())) {
            return doc;
        }
        if (doc.getStudent() != null) {
            accessControlService.requireCanViewStudent(principal, doc.getStudent().getId());
            return doc;
        }
        throw new ForbiddenOperationException("You are not authorized to access this document.");
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file must not be empty.");
        }
        if (file.getSize() > maxBytes) {
            throw new BadRequestException("Uploaded file exceeds the maximum allowed size.");
        }
        String sanitized = sanitizeFilename(file.getOriginalFilename());
        String ext = extractExtension(sanitized);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Unsupported file extension: ." + ext + ". Allowed: " + ALLOWED_EXTENSIONS);
        }
        String ct = file.getContentType();
        if (ct != null && !ct.isBlank() && !ALLOWED_CONTENT_TYPES.contains(ct.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Unsupported content type: " + ct);
        }
        validateMagicBytes(file, ext);
    }

    private void validateMagicBytes(MultipartFile file, String ext) {
        byte[] header = new byte[16];
        int bytesRead;
        try (InputStream in = file.getInputStream()) {
            bytesRead = in.read(header);
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded file content.");
        }
        if (bytesRead <= 0) {
            throw new BadRequestException("Uploaded file must not be empty.");
        }
        boolean valid = switch (ext) {
            case "pdf" -> bytesRead >= 4
                    && header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46; // %PDF
            case "png" -> bytesRead >= 8
                    && (header[0] & 0xFF) == 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47
                    && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A;
            case "jpg", "jpeg" -> bytesRead >= 3
                    && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
            case "webp" -> bytesRead >= 12
                    && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
            case "doc" -> bytesRead >= 4
                    && (header[0] & 0xFF) == 0xD0 && (header[1] & 0xFF) == 0xCF
                    && (header[2] & 0xFF) == 0x11 && (header[3] & 0xFF) == 0xE0; // OLE2
            case "docx" -> bytesRead >= 4
                    && header[0] == 0x50 && header[1] == 0x4B && header[2] == 0x03 && header[3] == 0x04; // ZIP
            case "txt" -> isSafePlainText(header, bytesRead);
            default -> false;
        };
        if (!valid) {
            throw new BadRequestException("File content signature does not match ." + ext + " extension.");
        }
    }

    private boolean isSafePlainText(byte[] header, int bytesRead) {
        for (int i = 0; i < bytesRead; i++) {
            if (header[i] == 0x00) {
                return false; // Reject binary disguised as .txt
            }
        }
        String preview = new String(header, 0, bytesRead, StandardCharsets.UTF_8).trim().toLowerCase(Locale.ROOT);
        return !preview.startsWith("<script") && !preview.startsWith("<!doctype") && !preview.startsWith("<html");
    }

    private String sanitizeFilename(String original) {
        if (original == null || original.isBlank()) {
            return "file";
        }
        String base = original.replace('\\', '/');
        int slash = base.lastIndexOf('/');
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        return base.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String normalizeContentType(String contentType, String ext) {
        if (contentType != null && !contentType.isBlank()) {
            return contentType.toLowerCase(Locale.ROOT);
        }
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "webp" -> "image/webp";
            case "txt" -> "text/plain";
            default -> "application/octet-stream";
        };
    }

    private DocumentResponse toResponse(Document d) {
        return new DocumentResponse(
                d.getId(),
                d.getOwnerUser().getId(),
                d.getStudent() != null ? d.getStudent().getId() : null,
                d.getDocumentType(),
                d.getOriginalFilename(),
                d.getContentType(),
                d.getFileSizeBytes(),
                d.getStorageProvider(),
                storageService.resolveDownloadUrl(d.getId(), d.getStorageKey()),
                d.getCreatedAt()
        );
    }

    public record DownloadResult(String filename, String contentType, Resource resource) {
    }
}
