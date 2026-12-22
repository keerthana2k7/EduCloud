package com.educloud.repository;

import com.educloud.entity.Mark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MarkRepository extends JpaRepository<Mark, Long> {

    Optional<Mark> findByExaminationIdAndStudentId(Long examinationId, Long studentId);

    boolean existsByExaminationIdAndStudentId(Long examinationId, Long studentId);

    @Query("""
            SELECT m FROM Mark m
            JOIN FETCH m.examination e
            JOIN FETCH e.course c
            WHERE m.student.id = :studentId
            ORDER BY c.semester ASC, c.courseCode ASC, e.examDate ASC
            """)
    List<Mark> findByStudentIdWithDetails(@Param("studentId") Long studentId);

    @Query("""
            SELECT m FROM Mark m
            JOIN FETCH m.student s
            JOIN FETCH s.user
            WHERE m.examination.id = :examinationId
            ORDER BY s.registrationNumber ASC
            """)
    List<Mark> findByExaminationIdWithStudent(@Param("examinationId") Long examinationId);
}
