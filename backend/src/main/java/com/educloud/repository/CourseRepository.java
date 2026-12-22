package com.educloud.repository;

import com.educloud.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {

    Optional<Course> findByCourseCodeIgnoreCase(String courseCode);

    boolean existsByCourseCodeIgnoreCase(String courseCode);

    long countByActiveTrue();

    @Query(
            value = """
                    SELECT c FROM Course c
                    JOIN FETCH c.department d
                    WHERE (:departmentId IS NULL OR d.id = :departmentId)
                      AND (:semester IS NULL OR c.semester = :semester)
                      AND (:active IS NULL OR c.active = :active)
                      AND (:search IS NULL OR LOWER(c.courseCode) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.courseName) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(c) FROM Course c
                    JOIN c.department d
                    WHERE (:departmentId IS NULL OR d.id = :departmentId)
                      AND (:semester IS NULL OR c.semester = :semester)
                      AND (:active IS NULL OR c.active = :active)
                      AND (:search IS NULL OR LOWER(c.courseCode) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.courseName) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Course> searchCourses(
            @Param("departmentId") Long departmentId,
            @Param("semester") Integer semester,
            @Param("active") Boolean active,
            @Param("search") String search,
            Pageable pageable
    );
}
