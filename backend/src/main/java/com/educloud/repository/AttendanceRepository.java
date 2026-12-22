package com.educloud.repository;

import com.educloud.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByStudentIdAndCourseIdAndAttendanceDate(
            Long studentId, Long courseId, LocalDate attendanceDate
    );

    boolean existsByStudentIdAndCourseIdAndAttendanceDate(
            Long studentId, Long courseId, LocalDate attendanceDate
    );

    List<Attendance> findByCourseIdAndAttendanceDateOrderByStudentRegistrationNumberAsc(
            Long courseId, LocalDate attendanceDate
    );

    @Query("""
            SELECT a FROM Attendance a
            JOIN FETCH a.course c
            WHERE a.student.id = :studentId
              AND (:courseId IS NULL OR c.id = :courseId)
            ORDER BY a.attendanceDate DESC
            """)
    List<Attendance> findByStudentIdOptionalCourse(
            @Param("studentId") Long studentId,
            @Param("courseId") Long courseId
    );

    @Query("""
            SELECT a.course.id AS courseId,
                   a.course.courseCode AS courseCode,
                   a.course.courseName AS courseName,
                   COUNT(a) AS totalSessions,
                   SUM(CASE WHEN a.status IN (
                       com.educloud.entity.enums.AttendanceStatus.PRESENT,
                       com.educloud.entity.enums.AttendanceStatus.LATE
                   ) THEN 1 ELSE 0 END) AS attendedSessions
            FROM Attendance a
            WHERE a.student.id = :studentId
            GROUP BY a.course.id, a.course.courseCode, a.course.courseName
            ORDER BY a.course.courseCode ASC
            """)
    List<CourseAttendanceSummary> summarizeByStudentId(@Param("studentId") Long studentId);

    @Query("""
            SELECT COUNT(a) FROM Attendance a
            WHERE a.status IN (
                com.educloud.entity.enums.AttendanceStatus.PRESENT,
                com.educloud.entity.enums.AttendanceStatus.LATE
            )
            """)
    long countAttendedSessions();

    interface CourseAttendanceSummary {
        Long getCourseId();
        String getCourseCode();
        String getCourseName();
        Long getTotalSessions();
        Long getAttendedSessions();
    }
}
