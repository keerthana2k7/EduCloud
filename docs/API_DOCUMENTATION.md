# EduCloud — REST API Reference

Base URL: `/api/v1` (e.g., `http://localhost:8080/api/v1` directly or `http://localhost/api/v1` behind Nginx).  
Interactive OpenAPI docs (enabled in `dev` profile only): `/swagger-ui.html` and `/v3/api-docs`.

---

## Authentication & Security Conventions

- **Access Token:** Short-lived JWT (default 15 min) sent as `Authorization: Bearer <accessToken>`.
- **Refresh Token:** Opaque token stored as a SHA-256 hash in `refresh_tokens`, issued via `HttpOnly`, `SameSite=Lax` cookie (`educloud_refresh_token`) scoped to `/api/v1/auth`. Rotated on every use with reuse detection.
- **CSRF:** Double-submit cookie (`XSRF-TOKEN` → `X-XSRF-TOKEN` header) required strictly on `POST /api/v1/auth/refresh` and `POST /api/v1/auth/logout`.
- **Standard Error Shape (`ApiErrorResponse`):**
  ```json
  {
    "timestamp": "2026-12-30T03:40:00Z",
    "status": 400,
    "error": "Bad Request",
    "message": "Validation failed",
    "path": "/api/v1/students",
    "fieldErrors": { "email": "Valid email address is required" }
  }
  ```
- **Paginated Envelope (`PageResponse<T>`):** `{ content, page, size, totalElements, totalPages, first, last }`.

---

## Endpoint Catalog (14 Controllers)

### 1. Authentication (`/api/v1/auth`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/csrf` | Public | Issues `XSRF-TOKEN` cookie and returns `{ headerName, token }` |
| `POST` | `/login` | Public (rate-limited) | Authenticates email/password, returns `AuthResponse`, sets refresh cookie |
| `POST` | `/refresh` | Public + Cookie + CSRF | Rotates refresh token and returns fresh access token |
| `POST` | `/logout` | Public + Cookie + CSRF | Revokes current refresh token and clears cookie (`204`) |
| `GET` | `/me` | Authenticated | Returns current user summary, roles, `studentId`/`facultyId` |
| `POST` | `/change-password` | Authenticated | Validates policy, updates BCrypt hash, revokes all refresh tokens |

### 2. Dashboards (`/api/v1/dashboard`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/admin` | `ADMIN` | Institution KPIs, low-attendance count, audit count, department distribution |
| `GET` | `/faculty` | `FACULTY` | Assigned courses, enrolled student totals, low-attendance alerts |
| `GET` | `/student` | `STUDENT` | CGPA, overall attendance, warning flag, course breakdown |

### 3. Departments (`/api/v1/departments`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/` | Authenticated | List departments (`?activeOnly=false`) |
| `GET` | `/{id}` | Authenticated | Get department by ID |
| `POST` | `/` | `ADMIN` | Create department (uppercase normalized code) |
| `PUT` | `/{id}` | `ADMIN` | Update department |
| `DELETE` | `/{id}` | `ADMIN` | Soft-deactivate department (`204`) |

### 4. Students (`/api/v1/students`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/` | `ADMIN` | Search/filter/sort/paginate (`departmentId`, `semester`, `status`, `search`, `page`, `size`, `sortBy`, `sortDir`) |
| `GET` | `/me` | `STUDENT` | Authenticated student's profile |
| `PATCH` | `/me` | `STUDENT` | Update restricted contact fields (`phone`, `address`, `guardianName`, `guardianPhone`) |
| `GET` | `/{id}` | Ownership-protected | Admin: any · Faculty: taught students · Student: self |
| `POST` | `/` | `ADMIN` | Create user account + student profile |
| `PUT` | `/{id}` | `ADMIN` | Update student record & status |
| `DELETE` | `/{id}` | `ADMIN` | Soft-deactivate student & revoke refresh tokens |

### 5. Faculty (`/api/v1/faculty`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/` | `ADMIN` | Search/filter/sort/paginate faculty |
| `GET` | `/me` | `FACULTY` | Authenticated faculty member's profile |
| `GET` | `/me/courses` | `FACULTY` | Courses assigned to authenticated faculty |
| `GET` | `/{id}` | Ownership-protected | Admin: any · Faculty: self |
| `POST` | `/` | `ADMIN` | Create user account + faculty profile |
| `PUT` | `/{id}` | `ADMIN` | Update faculty record & status |
| `DELETE` | `/{id}` | `ADMIN` | Soft-deactivate faculty & revoke sessions |
| `GET` | `/{id}/courses` | Ownership-protected | List course assignments |
| `POST` | `/{id}/courses` | `ADMIN` | Assign course for academic year |
| `DELETE` | `/{id}/courses/{assignmentId}` | `ADMIN` | Unassign course |

### 6. Courses (`/api/v1/courses`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/` | Authenticated | Search/filter/sort/paginate courses (`departmentId`, `semester`, `active`, `search`) |
| `GET` | `/{id}` | Authenticated | Course details incl. enrollment count & assigned faculty |
| `POST` | `/` | `ADMIN` | Create course |
| `PUT` | `/{id}` | `ADMIN` | Update course |
| `DELETE` | `/{id}` | `ADMIN` | Soft-deactivate course |

### 7. Enrollments (`/api/v1/enrollments`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/me` | `STUDENT` | Current student's enrollments |
| `GET` | `/student/{studentId}` | Ownership-protected | Enrollments for a student |
| `GET` | `/course/{courseId}` | `ADMIN` or assigned `FACULTY` | Active student roster for a course |
| `POST` | `/` | `ADMIN` | Duplicate-safe enrollment |
| `PATCH` | `/{id}/status` | `ADMIN` | Transition status (`ENROLLED`, `DROPPED`, `COMPLETED`) |
| `DELETE` | `/{id}` | `ADMIN` | Soft drop (`DROPPED`) |

### 8. Attendance (`/api/v1/attendance`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `POST` | `/` | `ADMIN` or assigned `FACULTY` | Mark single attendance record |
| `POST` | `/bulk` | `ADMIN` or assigned `FACULTY` | Bulk mark session (`overwriteExisting` flag) |
| `PUT` | `/{id}` | `ADMIN` or assigned `FACULTY` | Update status/remarks |
| `GET` | `/course/{courseId}?date=YYYY-MM-DD` | `ADMIN` or assigned `FACULTY` | Course register for date |
| `GET` | `/me` | `STUDENT` | Own attendance history (`?courseId=`) |
| `GET` | `/me/summary` | `STUDENT` | Per-course percentage summary & `< 75%` warnings |
| `GET` | `/student/{studentId}` & `/summary` | Ownership-protected | Student attendance & summary |
| `GET` | `/warnings?threshold=75` | `ADMIN` or `FACULTY` | Low-attendance alerts |

### 9. Examinations (`/api/v1/examinations`) & Marks (`/api/v1/marks`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/examinations?courseId=` | Authenticated | List examinations |
| `GET` | `/examinations/{id}` | Authenticated | Examination details |
| `POST` / `PUT` | `/examinations` (`/{id}`) | `ADMIN` or assigned `FACULTY` | Create/update exam (`passingMarks <= maxMarks`) |
| `DELETE` | `/examinations/{id}` | `ADMIN` | Delete examination |
| `POST` / `POST /bulk` / `PUT /{id}` | `/marks` | `ADMIN` or assigned `FACULTY` | Enter/update marks with server-side CBCS grading |
| `GET` | `/marks/examination/{examId}` | `ADMIN` or assigned `FACULTY` | Marks list for an exam |
| `GET` | `/marks/me` & `/me/transcript` | `STUDENT` | Own marks & weighted SGPA/CGPA transcript |
| `GET` | `/marks/student/{id}` & `/transcript` | Ownership-protected | Student marks & transcript |

### 10. Announcements (`/api/v1/announcements`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/` | Authenticated | Active notices scoped by role, department & courses |
| `POST` | `/` | `ADMIN` (any scope) / `FACULTY` (assigned courses) | Publish announcement |
| `DELETE` | `/{id}` | `ADMIN` or creator | Soft-deactivate announcement |

### 11. Documents (`/api/v1/documents`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `POST` | `/upload` | Authenticated | Multipart upload (`file`, `documentType`, optional `studentId`); extension/MIME/magic-byte validation, 5 MB limit |
| `GET` | `/me` | Authenticated | Own documents |
| `GET` | `/student/{studentId}` | Ownership-protected | Documents attached to student |
| `GET` | `/{id}` & `/{id}/download` | Ownership-protected | Metadata (incl. presigned attachment URL when `STORAGE_TYPE=s3`) / attachment download (`nosniff`) |
| `DELETE` | `/{id}` | `ADMIN` or owner | Delete metadata & stored object |

### 12. Reports (`/api/v1/reports`) & Audit Logs (`/api/v1/audit-logs`)
| Method | Path | Access | Description |
|--------|------|--------|-------------|
| `GET` | `/reports/analytics?threshold=75` | `ADMIN` | KPI summary & low-attendance warnings |
| `GET` | `/reports/students.csv` | `ADMIN` | Formula-safe RFC-4180 student directory CSV |
| `GET` | `/reports/attendance-warnings.csv?threshold=75` | `ADMIN`, `FACULTY` | Warnings CSV |
| `GET` | `/reports/marks.csv?examinationId=` | `ADMIN` or assigned `FACULTY` | Marks & grades CSV |
| `GET` | `/audit-logs?action=&entityType=&page=&size=` | `ADMIN` | Paginated immutable audit trail |

Import [`postman/EduCloud.postman_collection.json`](../postman/EduCloud.postman_collection.json) into Postman to test all endpoints interactively.
