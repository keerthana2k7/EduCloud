package com.educloud.repository;

import com.educloud.entity.Enrollment;
import com.educloud.entity.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCourseIdAndAcademicYear(Long studentId, Long courseId, String academicYear);

    Optional<Enrollment> findByStudentIdAndCourseIdAndAcademicYear(Long studentId, Long courseId, String academicYear);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.course c
            JOIN FETCH c.department
            WHERE e.student.id = :studentId
            ORDER BY c.semester ASC, c.courseCode ASC
            """)
    List<Enrollment> findByStudentIdWithCourse(@Param("studentId") Long studentId);

    @Query("""
            SELECT e FROM Enrollment e
            JOIN FETCH e.student s
            JOIN FETCH s.user
            JOIN FETCH s.department
            WHERE e.course.id = :courseId AND e.status = :status
            ORDER BY s.registrationNumber ASC
            """)
    List<Enrollment> findByCourseIdAndStatusWithStudent(
            @Param("courseId") Long courseId,
            @Param("status") EnrollmentStatus status
    );

    long countByCourseIdAndStatus(Long courseId, EnrollmentStatus status);

    @Query("""
            SELECT COUNT(e) > 0
            FROM Enrollment e
            JOIN FacultyCourse fc ON fc.course.id = e.course.id
            WHERE e.student.id = :studentId
              AND fc.faculty.id = :facultyId
            """)
    boolean isStudentTaughtByFaculty(
            @Param("studentId") Long studentId,
            @Param("facultyId") Long facultyId
    );
}
