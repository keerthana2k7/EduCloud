package com.educloud.controller;

import com.educloud.entity.Course;
import com.educloud.entity.Department;
import com.educloud.entity.Faculty;
import com.educloud.entity.FacultyCourse;
import com.educloud.entity.Role;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.entity.enums.FacultyStatus;
import com.educloud.entity.enums.RoleName;
import com.educloud.entity.enums.StudentStatus;
import com.educloud.repository.AnnouncementRepository;
import com.educloud.repository.AttendanceRepository;
import com.educloud.repository.AuditLogRepository;
import com.educloud.repository.CourseRepository;
import com.educloud.repository.DepartmentRepository;
import com.educloud.repository.DocumentRepository;
import com.educloud.repository.EnrollmentRepository;
import com.educloud.repository.ExaminationRepository;
import com.educloud.repository.FacultyCourseRepository;
import com.educloud.repository.FacultyRepository;
import com.educloud.repository.MarkRepository;
import com.educloud.repository.RefreshTokenRepository;
import com.educloud.repository.RoleRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.repository.UserRepository;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.security.JwtTokenProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcademicOperationsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private PasswordEncoder passwordEncoder;

    @Autowired private DocumentRepository documentRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private MarkRepository markRepository;
    @Autowired private ExaminationRepository examinationRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private FacultyCourseRepository facultyCourseRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private FacultyRepository facultyRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;

    private String adminToken;
    private String facultyToken;
    private String student1Token;
    private String student2Token;

    private Department cse;
    private Department ece;
    private Course cs301;
    private Student student1;
    private Student student2;

    @BeforeEach
    void setUp() {
        cleanDb();

        Role adminRole = roleRepository.save(new Role(RoleName.ROLE_ADMIN, "Admin"));
        Role facultyRole = roleRepository.save(new Role(RoleName.ROLE_FACULTY, "Faculty"));
        Role studentRole = roleRepository.save(new Role(RoleName.ROLE_STUDENT, "Student"));

        cse = departmentRepository.save(new Department("CSE", "Computer Science", "CSE Dept"));
        ece = departmentRepository.save(new Department("ECE", "Electronics", "ECE Dept"));

        User adminUser = saveUser("admin@educloud.dev", "Admin User", adminRole);
        User facultyUser = saveUser("fac@educloud.dev", "Dr. Nair", facultyRole);
        User s1User = saveUser("s1@educloud.dev", "Aarav", studentRole);
        User s2User = saveUser("s2@educloud.dev", "=MaliciousName", studentRole);

        Faculty faculty = new Faculty();
        faculty.setUser(facultyUser);
        faculty.setEmployeeCode("FAC-100");
        faculty.setDepartment(cse);
        faculty.setDesignation("Professor");
        faculty.setJoiningDate(LocalDate.of(2020, 1, 1));
        faculty.setStatus(FacultyStatus.ACTIVE);
        faculty = facultyRepository.save(faculty);

        student1 = saveStudent(s1User, "REG-101", cse, 5);
        student2 = saveStudent(s2User, "REG-102", ece, 5);

        cs301 = new Course();
        cs301.setCourseCode("CS301");
        cs301.setCourseName("DBMS");
        cs301.setCredits(new BigDecimal("4.0"));
        cs301.setDepartment(cse);
        cs301.setSemester(5);
        cs301.setActive(true);
        cs301 = courseRepository.save(cs301);

        facultyCourseRepository.save(new FacultyCourse(faculty, cs301, "2026-2027"));

        adminToken = "Bearer " + jwtTokenProvider.generateAccessToken(EduCloudUserPrincipal.fromUser(adminUser));
        facultyToken = "Bearer " + jwtTokenProvider.generateAccessToken(EduCloudUserPrincipal.fromUser(facultyUser));
        student1Token = "Bearer " + jwtTokenProvider.generateAccessToken(EduCloudUserPrincipal.fromUser(s1User));
        student2Token = "Bearer " + jwtTokenProvider.generateAccessToken(EduCloudUserPrincipal.fromUser(s2User));
    }

    @AfterEach
    void tearDown() {
        cleanDb();
    }

    private void cleanDb() {
        documentRepository.deleteAll();
        announcementRepository.deleteAll();
        markRepository.deleteAll();
        examinationRepository.deleteAll();
        attendanceRepository.deleteAll();
        auditLogRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        enrollmentRepository.deleteAll();
        facultyCourseRepository.deleteAll();
        courseRepository.deleteAll();
        studentRepository.deleteAll();
        facultyRepository.deleteAll();
        userRepository.deleteAll();
        departmentRepository.deleteAll();
        roleRepository.deleteAll();
    }

    private User saveUser(String email, String fullName, Role role) {
        User u = new User(email, passwordEncoder.encode("REDACTED_TEST_CREDENTIAL"), fullName);
        u.setActive(true);
        u.setRoles(Set.of(role));
        return userRepository.save(u);
    }

    private Student saveStudent(User user, String regNo, Department dept, int semester) {
        Student s = new Student();
        s.setUser(user);
        s.setRegistrationNumber(regNo);
        s.setDepartment(dept);
        s.setSemester(semester);
        s.setAcademicYear("2026-2027");
        s.setEnrollmentDate(LocalDate.of(2024, 8, 1));
        s.setStatus(StudentStatus.ACTIVE);
        return studentRepository.save(s);
    }

    private void enrollStudent(Student s) throws Exception {
        mockMvc.perform(post("/api/v1/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", s.getId(),
                                "courseId", cs301.getId(),
                                "academicYear", "2026-2027"
                        ))))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Enrollment, Attendance (bulk + duplicate check + <75% warning), Exams, Marks, Transcript & Dashboards")
    void shouldExecuteFullAcademicWorkflow() throws Exception {
        // 1. Enroll student1 and verify duplicate prevention
        enrollStudent(student1);
        mockMvc.perform(post("/api/v1/enrollments")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", student1.getId(),
                                "courseId", cs301.getId(),
                                "academicYear", "2026-2027"
                        ))))
                .andExpect(status().isConflict());

        // 2. Faculty marks bulk attendance (day 1 PRESENT, day 2-4 ABSENT => 25.00% warning)
        mockMvc.perform(post("/api/v1/attendance/bulk")
                        .header(HttpHeaders.AUTHORIZATION, facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", cs301.getId(),
                                "attendanceDate", "2026-12-01",
                                "overwriteExisting", false,
                                "records", List.of(Map.of("studentId", student1.getId(), "status", "PRESENT"))
                        ))))
                .andExpect(status().isCreated());

        // Duplicate bulk attendance without overwriteExisting -> 409
        mockMvc.perform(post("/api/v1/attendance/bulk")
                        .header(HttpHeaders.AUTHORIZATION, facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", cs301.getId(),
                                "attendanceDate", "2026-12-01",
                                "overwriteExisting", false,
                                "records", List.of(Map.of("studentId", student1.getId(), "status", "ABSENT"))
                        ))))
                .andExpect(status().isConflict());

        // Day 2 ABSENT => 50% attendance (< 75% warning)
        mockMvc.perform(post("/api/v1/attendance")
                        .header(HttpHeaders.AUTHORIZATION, facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", student1.getId(),
                                "courseId", cs301.getId(),
                                "attendanceDate", "2026-12-02",
                                "status", "ABSENT"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/attendance/me/summary")
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallPercentage").value(50.00))
                .andExpect(jsonPath("$.hasWarning").value(true));

        // 3. Examination & Marks with server-side grading + SGPA/CGPA transcript
        MvcResult examRes = mockMvc.perform(post("/api/v1/examinations")
                        .header(HttpHeaders.AUTHORIZATION, facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", cs301.getId(),
                                "title", "Midterm",
                                "examType", "MIDTERM",
                                "academicYear", "2026-2027",
                                "examDate", "2026-12-10",
                                "maxMarks", 100,
                                "passingMarks", 40,
                                "weightagePercent", 100
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long examId = objectMapper.readTree(examRes.getResponse().getContentAsString()).get("id").asLong();

        // Exceeds maxMarks -> 400
        mockMvc.perform(post("/api/v1/marks")
                        .header(HttpHeaders.AUTHORIZATION, facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "examinationId", examId,
                                "studentId", student1.getId(),
                                "marksObtained", 105
                        ))))
                .andExpect(status().isBadRequest());

        // Valid mark 92/100 -> O (10.00)
        mockMvc.perform(post("/api/v1/marks")
                        .header(HttpHeaders.AUTHORIZATION, facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "examinationId", examId,
                                "studentId", student1.getId(),
                                "marksObtained", 92
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gradeLetter").value("O"))
                .andExpect(jsonPath("$.gradePoint").value(10.00));

        mockMvc.perform(get("/api/v1/marks/me/transcript")
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cgpa").value(10.00))
                .andExpect(jsonPath("$.semesters[0].sgpa").value(10.00));

        // 4. Dashboards & CSV export (with formula-injection neutralization!)
        mockMvc.perform(get("/api/v1/dashboard/admin").header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(2))
                .andExpect(jsonPath("$.lowAttendanceCount").value(1));

        mockMvc.perform(get("/api/v1/dashboard/faculty").header(HttpHeaders.AUTHORIZATION, facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedCourseCount").value(1))
                .andExpect(jsonPath("$.lowAttendanceStudentsCount").value(1));

        mockMvc.perform(get("/api/v1/dashboard/student").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cgpa").value(10.00))
                .andExpect(jsonPath("$.lowAttendanceWarning").value(true));

        MvcResult csvRes = mockMvc.perform(get("/api/v1/reports/students.csv")
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"))
                .andReturn();
        assertThat(csvRes.getResponse().getContentAsString()).contains("'=MaliciousName");

        // 5. Audit logs (admin only)
        mockMvc.perform(get("/api/v1/audit-logs").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/audit-logs").header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    @DisplayName("Announcements enforce role-scoped visibility and publishing restrictions")
    void shouldScopeAnnouncements() throws Exception {
        // Admin publishes INSTITUTION + ECE department announcements
        mockMvc.perform(post("/api/v1/announcements")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Holiday Notice",
                                "content", "Campus closed Friday",
                                "scope", "INSTITUTION",
                                "priority", "HIGH"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/announcements")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "ECE Lab",
                                "content", "ECE only notice",
                                "scope", "DEPARTMENT",
                                "departmentId", ece.getId()
                        ))))
                .andExpect(status().isCreated());

        // Faculty cannot publish INSTITUTION announcement -> 403
        mockMvc.perform(post("/api/v1/announcements")
                        .header(HttpHeaders.AUTHORIZATION, facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Nope",
                                "content", "Not allowed",
                                "scope", "INSTITUTION"
                        ))))
                .andExpect(status().isForbidden());

        // Student1 (CSE) sees only INSTITUTION announcement (1); Student2 (ECE) sees both (2)
        mockMvc.perform(get("/api/v1/announcements").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/announcements").header(HttpHeaders.AUTHORIZATION, student2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("Document upload validates extensions, protects downloads, and cleans up files")
    void shouldManageDocumentsSafely() throws Exception {
        // Reject dangerous .html / .exe uploads
        MockMultipartFile badFile = new MockMultipartFile(
                "file", "evil.html", "text/html", "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/documents/upload")
                        .file(badFile)
                        .param("documentType", "OTHER")
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isBadRequest());

        // Valid PDF upload by student1
        MockMultipartFile goodFile = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "EduCloud document test".getBytes(StandardCharsets.UTF_8)
        );
        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/documents/upload")
                        .file(goodFile)
                        .param("documentType", "ASSIGNMENT_FILE")
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.storageProvider").value("LOCAL"))
                .andReturn();
        JsonNode docJson = objectMapper.readTree(uploadRes.getResponse().getContentAsString());
        long docId = docJson.get("id").asLong();

        // Student2 cannot download student1's document -> 403
        mockMvc.perform(get("/api/v1/documents/{id}/download", docId)
                        .header(HttpHeaders.AUTHORIZATION, student2Token))
                .andExpect(status().isForbidden());

        // Student1 downloads safely as attachment with nosniff
        mockMvc.perform(get("/api/v1/documents/{id}/download", docId)
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        // Student1 deletes own document
        mockMvc.perform(delete("/api/v1/documents/{id}", docId)
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isNoContent());
    }
}
