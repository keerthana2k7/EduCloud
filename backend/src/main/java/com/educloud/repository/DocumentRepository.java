package com.educloud.repository;

import com.educloud.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);
    List<Document> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    Optional<Document> findByStorageKey(String storageKey);
}
