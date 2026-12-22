package com.educloud.repository;

import com.educloud.entity.Examination;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExaminationRepository extends JpaRepository<Examination, Long> {

    @Query("""
            SELECT e FROM Examination e
            JOIN FETCH e.course c
            WHERE (:courseId IS NULL OR c.id = :courseId)
            ORDER BY e.examDate DESC
            """)
    List<Examination> findByOptionalCourseId(@Param("courseId") Long courseId);

    List<Examination> findByCourseIdOrderByExamDateDesc(Long courseId);
}
