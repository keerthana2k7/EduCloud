package com.educloud.repository;

import com.educloud.entity.FacultyCourse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FacultyCourseRepository extends JpaRepository<FacultyCourse, Long> {

    boolean existsByFacultyIdAndCourseIdAndAcademicYear(Long facultyId, Long courseId, String academicYear);

    boolean existsByFacultyIdAndCourseId(Long facultyId, Long courseId);

    @Query("""
            SELECT fc FROM FacultyCourse fc
            JOIN FETCH fc.course c
            JOIN FETCH c.department
            WHERE fc.faculty.id = :facultyId
            ORDER BY c.courseCode ASC
            """)
    List<FacultyCourse> findByFacultyIdWithCourse(@Param("facultyId") Long facultyId);

    @Query("""
            SELECT fc FROM FacultyCourse fc
            JOIN FETCH fc.faculty f
            JOIN FETCH f.user
            WHERE fc.course.id = :courseId
            """)
    List<FacultyCourse> findByCourseIdWithFaculty(@Param("courseId") Long courseId);
}
