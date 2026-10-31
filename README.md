# VulnFollowUp

**VulnFollowUp** is a centralized vulnerability tracking, asset management, and remediation coordination platform developed as the second-year **DAM (Multiplatform Application Development)** intermodular project.

---

## 1. Project Overview & Scope

VulnFollowUp enables security and IT teams to register corporate assets, catalog vulnerabilities with **CVSS** scoring, track specific findings (asset–vulnerability associations), coordinate remediation workflows with evidence and comments, manage ICT suppliers and contracts, audit state transitions, and import/export structured JSON reports.

### Core Domain Capabilities
- **Users & Role-Based Access Control**: Authentication and role management (`ADMIN`, `ANALYST`, `VIEWER`) stored in relational tables (`usuarios`, `roles`, `usuario_rol`), with authorization policies enforced directly in the Java backend (no database permission tables).
- **Asset Inventory**: Registration and classification of hardware, software, network, and cloud assets.
- **Vulnerability Catalog & CVSS**: Management of vulnerability definitions and standardized CVSS severity assessments.
- **Findings (`Hallazgos`)**: Tracking the lifecycle of vulnerabilities detected on specific assets.
- **Remediation, Comments & Evidence**: Action plans, technician commentary, and attachment metadata for verification.
- **ICT Suppliers & Contracts**: Tracking third-party vendors and SLAs linked to asset maintenance and remediation.
- **JSON Import, Auditing & Reporting**: Batch ingestion of valid/invalid JSON datasets, audit logs, and technical/executive summaries.
- **Concurrency & External Process Execution**: Safe multi-thread processing and external process invocation in Java.

---

## 2. Architecture Summary

```
+----------------------+       +----------------------+
|    desktop-client    |       |     android-app      |
| (Angular / Ionic TS) |       | (Pending PMDM Conf.) |
+----------+-----------+       +----------+-----------+
           |                              |
           +--------------+---------------+
                          | HTTPS / REST (JSON)
                          v
           +------------------------------+
           |           backend            |
           |    (Java REST API + RBAC)    |
           +--------------+---------------+
                          | JDBC / JPA (Pending ADR)
                          v
           +------------------------------+
           |          database            |
           |  (PostgreSQL 16.8 in Docker) |
           +------------------------------+
```

- **Single Backend Entrypoint**: Both the desktop/web client (`desktop-client`) and the mobile application (`android-app`) communicate exclusively with the **Java REST API** (`backend`).
- **Database Isolation**: Client applications **never** connect directly to PostgreSQL.
- **Pending Technical Decisions**:
  - **Persistence Layer**: Evaluation between raw **JDBC** and **JPA/Hibernate** is documented in [`docs/architecture/decisions.md`](./docs/architecture/decisions.md).
  - **Android Client Strategy**: Technology stack and potential reuse of the Angular/Ionic codebase are pending confirmation with the **PMDM** module faculty.

---

## 3. Repository Structure

| Path | Description |
| :--- | :--- |
| `backend/` | Java REST API server, domain logic, concurrency, external process runner, and RBAC enforcement. |
| `desktop-client/` | Angular / Ionic (TypeScript) client application. |
| `android-app/` | Android client workspace (architecture and Ionic reuse pending confirmation with PMDM). |
| `database/migrations/` | Versioned, sequential SQL schema migration scripts. |
| `database/seeds/` | Synthetic sample datasets for local development and testing. |
| `data/valid/` | Valid JSON payloads for import and parser testing. |
| `data/invalid/` | Malformed or rule-violating JSON payloads for negative testing. |
| `docs/architecture/` | Architecture Decision Records (ADRs) and system design diagrams. |
| `docs/api/` | REST API contracts, endpoints, and payload specifications. |
| `docs/planning/` | Weekly workflow (`weekly-workflow.md`) and AI usage guidelines (`ai-usage.md`). |
| `docs/testing/` | Test plans, acceptance criteria, and verification records. |
| `docs/english/` | Technical documentation and deliverables in English. |
| `docs/ipe/` | Deliverables for *Itinerario Personal para la Empleabilidad*. |
| `docs/sge/` | Deliverables for *Sistemas de Gestión Empresarial*. |
| `docs/digitalizacion/` | Deliverables for *Digitalización Aplicada a los Sectores Productivos*. |
| `docs/sostenibilidad/` | Deliverables for *Sostenibilidad Aplicada al Sistema Productivo*. |
| `.github/` | Issue templates, Pull Request template, and GitHub Actions workflows. |

---

## 4. Local PostgreSQL Setup (Docker)

Each developer runs an isolated PostgreSQL instance locally via Docker Compose. Shared SQL migrations (`database/migrations/`) and synthetic seeds (`database/seeds/`) ensure all local databases stay structurally identical without sharing physical database files.

### Prerequisites
- **Git** 2.40+
- **Docker Desktop** (with `docker compose` v2+)

### Step 1: Create your local `.env` file
Copy the versioned template `.env.example` to `.env` in the repository root (PowerShell):

```powershell
Copy-Item .env.example .env
```

Edit `.env` and set your own strong local password for `POSTGRES_PASSWORD`.
> **Important**: `.env` is excluded by `.gitignore` and must **never** be committed. `compose.yaml` refuses to start if required environment variables are missing.

### Step 2: Start the PostgreSQL service
```powershell
docker compose up -d
```

### Step 3: Verify service status and healthcheck
```powershell
docker compose ps
docker inspect --format='{{json .State.Health}}' vulnfollowup-postgres
```
Wait until the status reports `(healthy)`. The database port is bound strictly to `127.0.0.1:${POSTGRES_PORT}` (`127.0.0.1:5432` by default) and is not accessible from external networks.

### Step 4: Seed the database with test data (CU1)
To populate or re-seed the local database idempotently with synthetic test accounts, ICT providers (DORA), assets, findings, and remediation records:

```powershell
.\database\seed.ps1
```

Or on Linux / macOS:
```bash
./database/seed.sh
```

All test credentials and BCrypt hashes are documented in [`database/seeds/README.md`](./database/seeds/README.md).

### Step 5: Stop the service (normal daily shutdown)
```powershell
docker compose stop
# Or to stop and remove the container while keeping the persistent volume:
docker compose down
```

> **Warning on Volume Deletion**:
> Running `docker compose down -v` or `docker volume rm vulnfollowup_pgdata` **permanently deletes** all local database data. Do **not** include `-v` in your normal shutdown routine; use it only when intentionally resetting your local database from scratch.
>
> **Note on Initialization Scripts**:
> Official PostgreSQL image initialization hooks (`/docker-entrypoint-initdb.d`) only run when the data volume is empty on first creation. They **do not replace** a proper schema migration workflow (`database/migrations/`).

---

## 5. Branching Strategy & Collaboration

We maintain **four permanent branches**:
1. `main`: Stable milestones ready for demonstration or release.
2. `desarrollo`: Shared integration and joint testing branch.
3. `trabajo/ivanna`: Ivanna's personal working branch.
4. `trabajo/mateo`: Mateo's personal working branch.

All collaboration rules, PowerShell Git commands, code review policies, and weekly cadence are detailed in:
- [`CONTRIBUTING.md`](./CONTRIBUTING.md) (Spanish)
- [`docs/planning/weekly-workflow.md`](./docs/planning/weekly-workflow.md)
- [`SECURITY.md`](./SECURITY.md)
