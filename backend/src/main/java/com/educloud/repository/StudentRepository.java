package com.educloud.repository;

import com.educloud.entity.Student;
import com.educloud.entity.enums.StudentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);

    Optional<Student> findByRegistrationNumberIgnoreCase(String registrationNumber);

    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);

    long countByStatus(StudentStatus status);

    @Query(
            value = """
                    SELECT s FROM Student s
                    JOIN FETCH s.user u
                    JOIN FETCH s.department d
                    WHERE (:departmentId IS NULL OR d.id = :departmentId)
                      AND (:semester IS NULL OR s.semester = :semester)
                      AND (:status IS NULL OR s.status = :status)
                      AND (:search IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(s.registrationNumber) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(s) FROM Student s
                    JOIN s.user u
                    JOIN s.department d
                    WHERE (:departmentId IS NULL OR d.id = :departmentId)
                      AND (:semester IS NULL OR s.semester = :semester)
                      AND (:status IS NULL OR s.status = :status)
                      AND (:search IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(s.registrationNumber) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Student> searchStudents(
            @Param("departmentId") Long departmentId,
            @Param("semester") Integer semester,
            @Param("status") StudentStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("""
            SELECT d.name AS departmentName, d.code AS departmentCode, COUNT(s) AS studentCount
            FROM Student s
            JOIN s.department d
            WHERE s.status = com.educloud.entity.enums.StudentStatus.ACTIVE
            GROUP BY d.id, d.name, d.code
            ORDER BY d.name ASC
            """)
    List<DepartmentStudentCount> countActiveStudentsByDepartment();

    interface DepartmentStudentCount {
        String getDepartmentName();
        String getDepartmentCode();
        Long getStudentCount();
    }
}
