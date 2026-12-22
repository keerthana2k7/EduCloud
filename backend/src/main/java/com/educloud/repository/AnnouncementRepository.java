package com.educloud.repository;

import com.educloud.entity.Announcement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    Page<Announcement> findByActiveTrueOrderByPublishedAtDesc(Pageable pageable);

    @Query("""
            SELECT a FROM Announcement a
            LEFT JOIN FETCH a.department
            LEFT JOIN FETCH a.course
            JOIN FETCH a.createdByUser
            WHERE a.active = true
              AND (a.scope = com.educloud.entity.enums.AnnouncementScope.INSTITUTION
                   OR (a.scope = com.educloud.entity.enums.AnnouncementScope.DEPARTMENT AND a.department.id = :departmentId)
                   OR (a.scope = com.educloud.entity.enums.AnnouncementScope.COURSE AND a.course.id IN :courseIds))
            ORDER BY a.publishedAt DESC
            """)
    List<Announcement> findVisibleAnnouncements(
            @Param("departmentId") Long departmentId,
            @Param("courseIds") Collection<Long> courseIds
    );
}
