package com.educloud.controller;

import com.educloud.dto.document.DocumentResponse;
import com.educloud.entity.enums.DocumentType;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.service.DocumentService;
import com.educloud.util.ClientIpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/documents")
@Tag(name = "Documents", description = "Validated document uploads via local/S3 storage abstraction")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a validated document (PDF, image, TXT, DOC/DOCX)")
    public ResponseEntity<DocumentResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam(value = "studentId", required = false) Long studentId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        DocumentResponse created = documentService.upload(
                file, documentType, studentId, principal, ClientIpUtil.extractIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/me")
    @Operation(summary = "List documents owned by the authenticated user")
    public ResponseEntity<List<DocumentResponse>> listMyDocuments(
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(documentService.listMyDocuments(principal.getId()));
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "List documents attached to a student (ownership-protected)")
    public ResponseEntity<List<DocumentResponse>> listStudentDocuments(
            @PathVariable Long studentId,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(documentService.listStudentDocuments(studentId, principal));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get document metadata and download URL (ownership-protected)")
    public ResponseEntity<DocumentResponse> getMetadata(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(documentService.getMetadata(id, principal));
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Download stored document bytes as an attachment (ownership-protected)")
    public ResponseEntity<Resource> download(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal) {
        DocumentService.DownloadResult result = documentService.download(id, principal);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(result.filename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(result.contentType()))
                .body(result.resource());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a document and its stored file (Admin or owner)")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            HttpServletRequest httpRequest) {
        documentService.delete(id, principal, ClientIpUtil.extractIp(httpRequest));
        return ResponseEntity.noContent().build();
    }
}
