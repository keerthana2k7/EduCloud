# Security Policy — EduCloud

## Supported Versions

| Version / Branch | Supported |
|------------------|-----------|
| `main` (Spring Boot `3.5.16` backend + React `18.3.1` frontend) | Active development |

## Reporting a Vulnerability

If you discover a security vulnerability in EduCloud, please **do not** open a public issue containing exploit details, credentials, or sensitive data.

Instead, report it privately to the repository maintainer via GitHub Security Advisories (Private Vulnerability Reporting) or direct maintainer contact, including:
- Affected endpoint or component
- Steps to reproduce (using non-production data only)
- Potential impact and suggested remediation (if known)

## Security Architecture Highlights

- **Zero secrets in source control:** All database credentials, JWT signing keys, and dev account bootstrap passwords are supplied strictly through environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `DEV_*_PASSWORD`). Missing required secrets fail startup safely.
- **Authentication & sessions:** Stateless JWT access tokens (`jjwt`), BCrypt password hashing (cost 10), SHA-256-hashed rotating refresh tokens in `HttpOnly`, `SameSite=Lax` cookies with reuse revocation, and double-submit CSRF protection on cookie-authenticated routes (`/refresh`, `/logout`).
- **Authorization & abuse controls:** Method-level RBAC (`@PreAuthorize`), centralized ownership checks (`AccessControlService`), bounded sliding-window login rate limiting, trusted-proxy-gated client IP extraction, and magic-byte upload validation.
- **Production isolation:** No default active Spring profile; `prod` excludes development seed migrations (`db/dev`), disables Swagger/OpenAPI endpoints by default, enforces `COOKIE_SECURE=true`, and uses AWS SDK v2 `DefaultCredentialsProvider` (IAM Instance Profiles) in `S3StorageService`.
- **Secret-leak prevention:** Install local Git pre-commit hooks using `./scripts/install-hooks.ps1` (Windows) or `./scripts/install-hooks.sh` (Linux/macOS), backed by `.gitleaks.toml`.
