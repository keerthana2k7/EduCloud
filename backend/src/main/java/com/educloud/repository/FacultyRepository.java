package com.educloud.repository;

import com.educloud.entity.Faculty;
import com.educloud.entity.enums.FacultyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {

    Optional<Faculty> findByUserId(Long userId);

    Optional<Faculty> findByEmployeeCodeIgnoreCase(String employeeCode);

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    long countByStatus(FacultyStatus status);

    @Query(
            value = """
                    SELECT f FROM Faculty f
                    JOIN FETCH f.user u
                    JOIN FETCH f.department d
                    WHERE (:departmentId IS NULL OR d.id = :departmentId)
                      AND (:status IS NULL OR f.status = :status)
                      AND (:search IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(f.employeeCode) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(f) FROM Faculty f
                    JOIN f.user u
                    JOIN f.department d
                    WHERE (:departmentId IS NULL OR d.id = :departmentId)
                      AND (:status IS NULL OR f.status = :status)
                      AND (:search IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(f.employeeCode) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Faculty> searchFaculty(
            @Param("departmentId") Long departmentId,
            @Param("status") FacultyStatus status,
            @Param("search") String search,
            Pageable pageable
    );
}
