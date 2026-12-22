package com.educloud.repository;

import com.educloud.entity.Attendance;
import com.educloud.entity.Course;
import com.educloud.entity.Department;
import com.educloud.entity.Enrollment;
import com.educloud.entity.Examination;
import com.educloud.entity.Faculty;
import com.educloud.entity.FacultyCourse;
import com.educloud.entity.Mark;
import com.educloud.entity.Role;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.entity.enums.AttendanceStatus;
import com.educloud.entity.enums.EnrollmentStatus;
import com.educloud.entity.enums.ExamType;
import com.educloud.entity.enums.FacultyStatus;
import com.educloud.entity.enums.RoleName;
import com.educloud.entity.enums.StudentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class EduCloudRepositoryTest {

    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private FacultyRepository facultyRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private FacultyCourseRepository facultyCourseRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private ExaminationRepository examinationRepository;
    @Autowired private MarkRepository markRepository;

    private SeedFixture createMinimalFixture() {
        Role studentRole = roleRepository.save(new Role(RoleName.ROLE_STUDENT, "Student"));
        Role facultyRole = roleRepository.save(new Role(RoleName.ROLE_FACULTY, "Faculty"));

        Department cse = departmentRepository.save(new Department("CSE", "Computer Science", "CSE Dept"));

        User studentUser = new User("ananya@educloud.dev", "$2a$10$dummyhashvalue123456789012345678901234567890123456", "Ananya Rao");
        studentUser.setRoles(Set.of(studentRole));
        studentUser = userRepository.save(studentUser);

        Student student = new Student();
        student.setUser(studentUser);
        student.setRegistrationNumber("EDU2026CSE001");
        student.setDepartment(cse);
        student.setSemester(5);
        student.setAcademicYear("2026-2027");
        student.setEnrollmentDate(LocalDate.of(2024, 8, 1));
        student.setStatus(StudentStatus.ACTIVE);
        student = studentRepository.save(student);

        User facultyUser = new User("vikram@educloud.dev", "$2a$10$dummyhashvalue123456789012345678901234567890123456", "Dr. Vikram Nair");
        facultyUser.setRoles(Set.of(facultyRole));
        facultyUser = userRepository.save(facultyUser);

        Faculty faculty = new Faculty();
        faculty.setUser(facultyUser);
        faculty.setEmployeeCode("FAC2026001");
        faculty.setDepartment(cse);
        faculty.setDesignation("Associate Professor");
        faculty.setJoiningDate(LocalDate.of(2020, 6, 15));
        faculty.setStatus(FacultyStatus.ACTIVE);
        faculty = facultyRepository.save(faculty);

        Course course = new Course();
        course.setCourseCode("CS501");
        course.setCourseName("Database Management Systems");
        course.setCredits(new BigDecimal("4.0"));
        course.setDepartment(cse);
        course.setSemester(5);
        course.setActive(true);
        course = courseRepository.save(course);

        facultyCourseRepository.save(new FacultyCourse(faculty, course, "2026-2027"));

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setAcademicYear("2026-2027");
        enrollment.setEnrolledOn(LocalDate.of(2026, 7, 15));
        enrollment.setStatus(EnrollmentStatus.ENROLLED);
        enrollmentRepository.save(enrollment);

        return new SeedFixture(cse, student, faculty, course);
    }

    @Test
    @DisplayName("Student search, pagination, and department counts work cleanly")
    void shouldSearchAndCountStudents() {
        SeedFixture f = createMinimalFixture();

        Page<Student> page = studentRepository.searchStudents(
                f.department().getId(), 5, StudentStatus.ACTIVE, "ananya", PageRequest.of(0, 10)
        );
        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getRegistrationNumber()).isEqualTo("EDU2026CSE001");

        List<StudentRepository.DepartmentStudentCount> counts = studentRepository.countActiveStudentsByDepartment();
        assertThat(counts).hasSize(1);
        assertThat(counts.get(0).getDepartmentCode()).isEqualTo("CSE");
        assertThat(counts.get(0).getStudentCount()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Unique constraint blocks duplicate enrollment for same student, course, and year")
    void shouldRejectDuplicateEnrollment() {
        SeedFixture f = createMinimalFixture();

        Enrollment duplicate = new Enrollment();
        duplicate.setStudent(f.student());
        duplicate.setCourse(f.course());
        duplicate.setAcademicYear("2026-2027");
        duplicate.setEnrolledOn(LocalDate.of(2026, 7, 20));
        duplicate.setStatus(EnrollmentStatus.ENROLLED);

        assertThatThrownBy(() -> enrollmentRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Attendance summary counts PRESENT and LATE as attended and blocks duplicates")
    void shouldSummarizeAttendanceAndRejectDuplicates() {
        SeedFixture f = createMinimalFixture();

        Attendance day1 = new Attendance();
        day1.setStudent(f.student());
        day1.setCourse(f.course());
        day1.setMarkedByFaculty(f.faculty());
        day1.setAttendanceDate(LocalDate.of(2026, 12, 1));
        day1.setStatus(AttendanceStatus.PRESENT);
        attendanceRepository.save(day1);

        Attendance day2 = new Attendance();
        day2.setStudent(f.student());
        day2.setCourse(f.course());
        day2.setMarkedByFaculty(f.faculty());
        day2.setAttendanceDate(LocalDate.of(2026, 12, 2));
        day2.setStatus(AttendanceStatus.LATE);
        attendanceRepository.save(day2);

        Attendance day3 = new Attendance();
        day3.setStudent(f.student());
        day3.setCourse(f.course());
        day3.setMarkedByFaculty(f.faculty());
        day3.setAttendanceDate(LocalDate.of(2026, 12, 3));
        day3.setStatus(AttendanceStatus.ABSENT);
        attendanceRepository.saveAndFlush(day3);

        List<AttendanceRepository.CourseAttendanceSummary> summary =
                attendanceRepository.summarizeByStudentId(f.student().getId());
        assertThat(summary).hasSize(1);
        assertThat(summary.get(0).getTotalSessions()).isEqualTo(3L);
        assertThat(summary.get(0).getAttendedSessions()).isEqualTo(2L);

        Attendance dup = new Attendance();
        dup.setStudent(f.student());
        dup.setCourse(f.course());
        dup.setMarkedByFaculty(f.faculty());
        dup.setAttendanceDate(LocalDate.of(2026, 12, 1));
        dup.setStatus(AttendanceStatus.PRESENT);

        assertThatThrownBy(() -> attendanceRepository.saveAndFlush(dup))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Examination and mark persistence support student lookup and faculty checks")
    void shouldPersistMarksAndVerifyFacultyAssignment() {
        SeedFixture f = createMinimalFixture();

        assertThat(facultyCourseRepository.existsByFacultyIdAndCourseId(f.faculty().getId(), f.course().getId()))
                .isTrue();

        Examination exam = new Examination();
        exam.setCourse(f.course());
        exam.setTitle("Internal Assessment 1");
        exam.setExamType(ExamType.INTERNAL);
        exam.setAcademicYear("2026-2027");
        exam.setExamDate(LocalDate.of(2026, 11, 15));
        exam.setMaxMarks(new BigDecimal("50.00"));
        exam.setPassingMarks(new BigDecimal("20.00"));
        exam.setWeightagePercent(new BigDecimal("40.00"));
        exam = examinationRepository.save(exam);

        Mark mark = new Mark();
        mark.setExamination(exam);
        mark.setStudent(f.student());
        mark.setMarksObtained(new BigDecimal("44.50"));
        mark.setGradeLetter("A+");
        mark.setGradePoint(new BigDecimal("9.00"));
        mark.setEnteredByUser(f.faculty().getUser());
        markRepository.saveAndFlush(mark);

        List<Mark> studentMarks = markRepository.findByStudentIdWithDetails(f.student().getId());
        assertThat(studentMarks).hasSize(1);
        assertThat(studentMarks.get(0).getGradeLetter()).isEqualTo("A+");
    }

    private record SeedFixture(Department department, Student student, Faculty faculty, Course course) {
    }
}
