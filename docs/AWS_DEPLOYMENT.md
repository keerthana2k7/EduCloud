# EduCloud — AWS Deployment Blueprint

> **Status:** Deployment **preparation guide only** — no AWS resources are provisioned by this repository. Follow the steps below when deploying to your own AWS account, and always execute the cleanup checklist afterward to avoid ongoing charges.

---

## 1. Target Architecture

```text
Internet (HTTPS 443)
   │
   ▼
Security Group: educloud-web-sg (80/443 from 0.0.0.0/0, 22 from YOUR_IP/32)
   │
   ▼
AWS EC2 (t3.small, Ubuntu 24.04 LTS, IAM Instance Profile)
   ├── Nginx (TLS via Let's Encrypt / Certbot + reverse proxy)
   ├── React + Vite static SPA container
   └── Spring Boot 3.5.16 container (SPRING_PROFILES_ACTIVE=prod)
          ├── Private RDS MySQL 8.0 (port 3306 from educloud-web-sg ONLY)
          ├── Private S3 Bucket (Block Public Access ON, presigned URLs)
          └── CloudWatch Logs Agent / Docker awslogs driver
```

> **Implementation Note:** `S3StorageService.java` is now implemented with AWS SDK v2 (`2.33.2`, `S3Client` + `S3Presigner`, `DefaultCredentialsProvider`, SSE-AES256, short-lived presigned attachment URLs) and verified by unit tests (`S3StorageServiceTest`). Live S3 connectivity still requires provisioning the private bucket and IAM Instance Profile on AWS.

---

## 2. Step-by-Step Provisioning

### A. Set Up Billing Guardrails First
1. Open **AWS Billing → Budgets** and create a monthly **Zero-Spend / Cost Budget** (e.g., USD `10.00`) with email alerts at 50%, 80%, and 100%.

### B. Security Groups
| Name | Inbound Rules | Purpose |
|------|---------------|---------|
| `educloud-web-sg` | `80/TCP` (`0.0.0.0/0`), `443/TCP` (`0.0.0.0/0`), `22/TCP` (`YOUR_IP/32` only) | Public HTTPS/HTTP + restricted SSH |
| `educloud-rds-sg` | `3306/TCP` (**Source: `educloud-web-sg` only**) | Isolates RDS MySQL from the internet |

### C. Amazon RDS (MySQL 8.0)
- **Template:** Free Tier / Single-AZ `db.t3.micro` (or `db.t4g.micro`).
- **Engine:** MySQL 8.0.x, 20 GB `gp3` storage, automated backups (7 days).
- **Public access:** **No** (attach `educloud-rds-sg`).
- **Database name:** `educloud`.
- **Encryption:** Enable storage encryption (AWS KMS default key).
- Store generated master password safely in **AWS Secrets Manager** or SSM Parameter Store; create a least-privilege `educloud_user` for the application.

### D. Private Amazon S3 Bucket
- Create bucket (e.g., `educloud-docs-<unique-suffix>`) in `ap-south-1`.
- **Block ALL public access:** ON.
- **Default encryption:** SSE-S3 (`AES-256`).
- **Versioning:** Optional (recommended for academic documents).
- Do **not** create IAM access keys—attach an IAM Role to EC2 instead.

### E. IAM Instance Profile (Least Privilege)
Attach a role `educloud-ec2-role` to EC2 with:
1. Inline S3 policy scoped **strictly** to `arn:aws:s3:::educloud-docs-<unique-suffix>/*` (`s3:PutObject`, `s3:GetObject`, `s3:DeleteObject`).
2. `CloudWatchAgentServerPolicy` (or scoped `logs:CreateLogGroup`, `logs:CreateLogStream`, `logs:PutLogEvents` on `/educloud/prod/*`).

### F. EC2 Instance & Docker Setup
1. Launch Ubuntu 24.04 LTS (`t3.small` recommended for smooth Maven/JVM builds; `t2.micro`/`t3.micro` requires 2 GB swap).
2. Attach `educloud-web-sg` and `educloud-ec2-role`.
3. Install Docker Engine + Compose plugin, clone the repo to `/opt/educloud`.
4. Populate `/opt/educloud/.env` on the server (**never commit it**):
   - `SPRING_PROFILES_ACTIVE=prod`
   - `DB_URL=jdbc:mysql://<rds-endpoint>:3306/educloud?sslMode=REQUIRED&serverTimezone=UTC`
   - `DB_USERNAME=educloud_user`
   - `DB_PASSWORD=<from-secrets-manager>`
   - `JWT_SECRET=<fresh-openssl-rand-base64-32>`
   - `COOKIE_SECURE=true`
   - `CORS_ALLOWED_ORIGINS=https://<your-domain>`
   - `SWAGGER_ENABLED=false`
   - `TRUST_PROXY_HEADERS=true`
   - `STORAGE_TYPE=s3` (after provisioning the private S3 bucket and attaching `educloud-ec2-role`)
5. Launch: `docker compose up -d --build`.

### G. HTTPS / TLS Configuration
- Point your domain DNS `A` record to the EC2 Elastic IP.
- Terminate TLS on Nginx with Let's Encrypt (`certbot --nginx -d educloud.example.com`) and enable HTTP → HTTPS `301` redirect.
- Confirm `COOKIE_SECURE=true` so `educloud_refresh_token` and `XSRF-TOKEN` transmit over HTTPS only.

### H. CloudWatch Logs & Alarms
- Ship container logs using the Docker `awslogs` driver or CloudWatch Agent to `/educloud/prod/backend`.
- Create alarms for: EC2 CPU `> 80%`, RDS free storage `< 2 GB`, and repeated `5xx` / health-check failures.

### I. GitHub Actions Deploy Secrets
In **GitHub → Settings → Environments → `production`**, enable **Required reviewers** (manual approval), then set secrets:
- `EC2_HOST`, `EC2_USER`, `EC2_SSH_KEY`, `EC2_DEPLOY_PATH` (`/opt/educloud`).
- [`.github/workflows/ci.yml`](../.github/workflows/ci.yml) runs `secret-scan`, `backend-ci`, `frontend-ci`, `docker-verify`, and pauses for approval before `deploy-production`.

---

## 3. Estimated Monthly Cost (Single-AZ Portfolio Demo)

*(Approximate `ap-south-1` on-demand prices; verify current pricing in the AWS Pricing Calculator.)*

| Service | Sizing | Approx. Monthly Cost (USD) |
|---------|--------|----------------------------|
| EC2 | `t3.small` (2 vCPU, 2 GB RAM) | ~$15–18 (Free Tier `t2.micro`/`t3.micro`: ~$0 for 12 mo) |
| RDS MySQL 8 | `db.t3.micro` Single-AZ, 20 GB `gp3` | ~$14–18 (Free Tier eligible for 12 mo) |
| S3 | < 5 GB docs, private | ~$0.15 |
| CloudWatch | Basic logs & 2 alarms | ~$0–2 |
| **Total** | | **~$0–38/mo** (depending on Free Tier eligibility) |

---

## 4. Complete Cleanup / Teardown Checklist

To stop all charges after a demo:
1. Delete **RDS MySQL** instance (disable deletion protection; skip final snapshot if unneeded).
2. Terminate **EC2** instance and release any **Elastic IP**.
3. Empty and delete the **S3** bucket.
4. Delete **CloudWatch** log groups and alarms.
5. Delete custom **Security Groups** (`educloud-rds-sg`, `educloud-web-sg`), **IAM Role** (`educloud-ec2-role`), and any **Secrets Manager** secrets.
6. Confirm zero running billable resources under **AWS Billing → Bills** the next day.
