package com.educloud.controller;

import com.educloud.entity.Course;
import com.educloud.entity.Department;
import com.educloud.entity.Enrollment;
import com.educloud.entity.Faculty;
import com.educloud.entity.FacultyCourse;
import com.educloud.entity.Role;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.entity.enums.EnrollmentStatus;
import com.educloud.entity.enums.FacultyStatus;
import com.educloud.entity.enums.RoleName;
import com.educloud.entity.enums.StudentStatus;
import com.educloud.repository.AuditLogRepository;
import com.educloud.repository.CourseRepository;
import com.educloud.repository.DepartmentRepository;
import com.educloud.repository.EnrollmentRepository;
import com.educloud.repository.FacultyCourseRepository;
import com.educloud.repository.FacultyRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcademicManagementIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtTokenProvider jwtTokenProvider;
    @Autowired private PasswordEncoder passwordEncoder;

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
    private String faculty1Token;
    private String faculty2Token;
    private String student1Token;
    private Department cseDept;
    private Faculty faculty1;
    private Faculty faculty2;
    private Student student1;
    private Student student2;
    private Course cs101;

    @BeforeEach
    void setUp() {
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

        Role adminRole = roleRepository.save(new Role(RoleName.ROLE_ADMIN, "Admin"));
        Role facultyRole = roleRepository.save(new Role(RoleName.ROLE_FACULTY, "Faculty"));
        Role studentRole = roleRepository.save(new Role(RoleName.ROLE_STUDENT, "Student"));

        cseDept = departmentRepository.save(new Department("CSE", "Computer Science", "CS Department"));

        User adminUser = saveUser("admin@educloud.dev", "Admin User", adminRole);
        User f1User = saveUser("faculty1@educloud.dev", "Dr. Alice", facultyRole);
        User f2User = saveUser("faculty2@educloud.dev", "Dr. Bob", facultyRole);
        User s1User = saveUser("student1@educloud.dev", "Carol Student", studentRole);
        User s2User = saveUser("student2@educloud.dev", "Dave Student", studentRole);

        faculty1 = saveFaculty(f1User, "FAC-001", cseDept, "Professor");
        faculty2 = saveFaculty(f2User, "FAC-002", cseDept, "Assistant Professor");

        student1 = saveStudent(s1User, "REG-001", cseDept, 3);
        student2 = saveStudent(s2User, "REG-002", cseDept, 3);

        cs101 = new Course();
        cs101.setCourseCode("CS101");
        cs101.setCourseName("Data Structures");
        cs101.setDescription("Core DS");
        cs101.setCredits(new BigDecimal("4.0"));
        cs101.setDepartment(cseDept);
        cs101.setSemester(3);
        cs101.setActive(true);
        cs101 = courseRepository.save(cs101);

        // faculty1 teaches cs101; only student1 is enrolled in cs101
        facultyCourseRepository.save(new FacultyCourse(faculty1, cs101, "2026-2027"));
        Enrollment e1 = new Enrollment();
        e1.setStudent(student1);
        e1.setCourse(cs101);
        e1.setAcademicYear("2026-2027");
        e1.setEnrolledOn(LocalDate.of(2026, 8, 1));
        e1.setStatus(EnrollmentStatus.ENROLLED);
        enrollmentRepository.save(e1);

        adminToken = "Bearer " + jwtTokenProvider.generateAccessToken(EduCloudUserPrincipal.fromUser(adminUser));
        faculty1Token = "Bearer " + jwtTokenProvider.generateAccessToken(EduCloudUserPrincipal.fromUser(f1User));
        faculty2Token = "Bearer " + jwtTokenProvider.generateAccessToken(EduCloudUserPrincipal.fromUser(f2User));
        student1Token = "Bearer " + jwtTokenProvider.generateAccessToken(EduCloudUserPrincipal.fromUser(s1User));
    }

    @AfterEach
    void tearDown() {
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

    private Faculty saveFaculty(User user, String code, Department dept, String designation) {
        Faculty f = new Faculty();
        f.setUser(user);
        f.setEmployeeCode(code);
        f.setDepartment(dept);
        f.setDesignation(designation);
        f.setJoiningDate(LocalDate.of(2022, 6, 1));
        f.setStatus(FacultyStatus.ACTIVE);
        return facultyRepository.save(f);
    }

    private Student saveStudent(User user, String regNo, Department dept, int semester) {
        Student s = new Student();
        s.setUser(user);
        s.setRegistrationNumber(regNo);
        s.setDepartment(dept);
        s.setSemester(semester);
        s.setAcademicYear("2026-2027");
        s.setEnrollmentDate(LocalDate.of(2025, 8, 1));
        s.setStatus(StudentStatus.ACTIVE);
        return studentRepository.save(s);
    }

    @Test
    @DisplayName("Department CRUD enforces admin RBAC, uniqueness, and soft deactivation")
    void shouldManageDepartments() throws Exception {
        // Student can list departments
        mockMvc.perform(get("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("CSE"));

        // Student cannot create department -> 403
        mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "ECE",
                                "name", "Electronics",
                                "description", "ECE Dept"
                        ))))
                .andExpect(status().isForbidden());

        // Admin creates department (lowercase normalized to uppercase)
        MvcResult createRes = mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "ece",
                                "name", "Electronics",
                                "description", "ECE Dept"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("ECE"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();

        long eceId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate code -> 409 Conflict
        mockMvc.perform(post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "ECE",
                                "name", "Other Name"
                        ))))
                .andExpect(status().isConflict());

        // Update department
        mockMvc.perform(put("/api/v1/departments/{id}", eceId)
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "ECE",
                                "name", "Electronics & Comm",
                                "description", "Updated"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Electronics & Comm"));

        // Soft deactivate
        mockMvc.perform(delete("/api/v1/departments/{id}", eceId)
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/departments?activeOnly=true")
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        assertThat(auditLogRepository.findAll())
                .anyMatch(a -> "DEPARTMENT_CREATED".equals(a.getAction()))
                .anyMatch(a -> "DEPARTMENT_DEACTIVATED".equals(a.getAction()));
    }

    @Test
    @DisplayName("Student CRUD supports search, sorting, pagination, self-update, and soft deactivation")
    void shouldManageStudents() throws Exception {
        // Create student
        MvcResult createRes = mockMvc.perform(post("/api/v1/students")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("fullName", "Eve Adams"),
                                Map.entry("email", "eve@educloud.dev"),
                                Map.entry("initialPassword", "EvePass@123"),
                                Map.entry("phone", "9876543210"),
                                Map.entry("registrationNumber", "reg-003"),
                                Map.entry("departmentId", cseDept.getId()),
                                Map.entry("semester", 4),
                                Map.entry("academicYear", "2026-2027"),
                                Map.entry("enrollmentDate", "2025-08-10")
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.registrationNumber").value("REG-003"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        JsonNode eveJson = objectMapper.readTree(createRes.getResponse().getContentAsString());
        long eveId = eveJson.get("id").asLong();
        long eveUserId = eveJson.get("userId").asLong();

        // Duplicate registration number -> 409
        mockMvc.perform(post("/api/v1/students")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("fullName", "Dup"),
                                Map.entry("email", "dup@educloud.dev"),
                                Map.entry("initialPassword", "DupPass@123"),
                                Map.entry("registrationNumber", "REG-003"),
                                Map.entry("departmentId", cseDept.getId()),
                                Map.entry("semester", 4),
                                Map.entry("academicYear", "2026-2027"),
                                Map.entry("enrollmentDate", "2025-08-10")
                        ))))
                .andExpect(status().isConflict());

        // Search & sort by fullName desc
        mockMvc.perform(get("/api/v1/students?search=eve&semester=4&sortBy=fullName&sortDir=desc")
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].registrationNumber").value("REG-003"));

        // Unsupported sort field -> 400
        mockMvc.perform(get("/api/v1/students?sortBy=passwordHash")
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isBadRequest());

        // Student self profile read & patch
        mockMvc.perform(get("/api/v1/students/me")
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationNumber").value("REG-001"));

        mockMvc.perform(patch("/api/v1/students/me")
                        .header(HttpHeaders.AUTHORIZATION, student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "phone", "9998887776",
                                "address", "12 Campus Road"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("9998887776"))
                .andExpect(jsonPath("$.address").value("12 Campus Road"));

        // Admin soft-deactivates student -> status INACTIVE and user login disabled
        mockMvc.perform(delete("/api/v1/students/{id}", eveId)
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNoContent());

        Student reloaded = studentRepository.findById(eveId).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(StudentStatus.INACTIVE);
        assertThat(userRepository.findById(eveUserId).orElseThrow().isActive()).isFalse();
    }

    @Test
    @DisplayName("IDOR ownership checks strictly isolate student and faculty records")
    void shouldEnforceResourceOwnership() throws Exception {
        // Non-admin cannot list full directories
        mockMvc.perform(get("/api/v1/students").header(HttpHeaders.AUTHORIZATION, faculty1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/students").header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/faculty").header(HttpHeaders.AUTHORIZATION, faculty1Token))
                .andExpect(status().isForbidden());

        // Student1 can view self, NOT student2
        mockMvc.perform(get("/api/v1/students/{id}", student1.getId())
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/students/{id}", student2.getId())
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isForbidden());

        // Faculty1 teaches student1 (via CS101) -> 200; does NOT teach student2 -> 403
        mockMvc.perform(get("/api/v1/students/{id}", student1.getId())
                        .header(HttpHeaders.AUTHORIZATION, faculty1Token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/students/{id}", student2.getId())
                        .header(HttpHeaders.AUTHORIZATION, faculty1Token))
                .andExpect(status().isForbidden());

        // Faculty2 does NOT teach student1 -> 403
        mockMvc.perform(get("/api/v1/students/{id}", student1.getId())
                        .header(HttpHeaders.AUTHORIZATION, faculty2Token))
                .andExpect(status().isForbidden());

        // Faculty1 can view self & own courses, NOT faculty2
        mockMvc.perform(get("/api/v1/faculty/{id}", faculty1.getId())
                        .header(HttpHeaders.AUTHORIZATION, faculty1Token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/faculty/{id}", faculty2.getId())
                        .header(HttpHeaders.AUTHORIZATION, faculty1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/faculty/me/courses")
                        .header(HttpHeaders.AUTHORIZATION, faculty1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].courseCode").value("CS101"));
    }

    @Test
    @DisplayName("Faculty course assignment and Course CRUD return enriched details")
    void shouldManageFacultyAssignmentsAndCourses() throws Exception {
        // Admin creates course CS201
        MvcResult courseRes = mockMvc.perform(post("/api/v1/courses")
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseCode", "cs201",
                                "courseName", "Operating Systems",
                                "description", "OS concepts",
                                "credits", 3.5,
                                "departmentId", cseDept.getId(),
                                "semester", 4
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseCode").value("CS201"))
                .andReturn();
        long cs201Id = objectMapper.readTree(courseRes.getResponse().getContentAsString()).get("id").asLong();

        // Assign faculty2 to CS201
        MvcResult assignRes = mockMvc.perform(post("/api/v1/faculty/{id}/courses", faculty2.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", cs201Id,
                                "academicYear", "2026-2027"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseCode").value("CS201"))
                .andReturn();
        long assignmentId = objectMapper.readTree(assignRes.getResponse().getContentAsString()).get("assignmentId").asLong();

        // Duplicate assignment -> 409
        mockMvc.perform(post("/api/v1/faculty/{id}/courses", faculty2.getId())
                        .header(HttpHeaders.AUTHORIZATION, adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", cs201Id,
                                "academicYear", "2026-2027"
                        ))))
                .andExpect(status().isConflict());

        // Cross-faculty unassign attempt -> 404
        mockMvc.perform(delete("/api/v1/faculty/{id}/courses/{aid}", faculty1.getId(), assignmentId)
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNotFound());

        // Course GET returns enriched enrollment count and assigned faculty
        mockMvc.perform(get("/api/v1/courses/{id}", cs101.getId())
                        .header(HttpHeaders.AUTHORIZATION, student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enrolledStudentCount").value(1))
                .andExpect(jsonPath("$.assignedFaculty[0].employeeCode").value("FAC-001"));

        // Course search
        MvcResult listRes = mockMvc.perform(get("/api/v1/courses?search=operating&sortBy=courseName&sortDir=asc")
                        .header(HttpHeaders.AUTHORIZATION, faculty2Token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode listJson = objectMapper.readTree(listRes.getResponse().getContentAsString());
        assertThat(listJson.get("totalElements").asLong()).isEqualTo(1L);

        // Unassign faculty2 and deactivate CS201
        mockMvc.perform(delete("/api/v1/faculty/{id}/courses/{aid}", faculty2.getId(), assignmentId)
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/courses/{id}", cs201Id)
                        .header(HttpHeaders.AUTHORIZATION, adminToken))
                .andExpect(status().isNoContent());
        assertThat(courseRepository.findById(cs201Id).orElseThrow().isActive()).isFalse();
    }
}
