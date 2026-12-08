# VulnFollowUp

**VulnFollowUp** is a centralized vulnerability tracking, asset management, and remediation coordination platform developed as the second-year **DAM (Multiplatform Application Development)** intermodular project.

---

## 1. Project Overview & Scope

VulnFollowUp enables security and IT teams to register corporate assets, catalog vulnerabilities with **CVSS** scoring, track specific findings (asset–vulnerability associations), coordinate remediation workflows with evidence and comments, manage ICT suppliers and SLA contracts under **DORA** rules, batch-import structured JSON payloads, and generate executive reports concurrently.

### Implemented Core Capabilities (`backend/` + `database/`)
- **Users & Stateless RBAC (`ADR-002`)**: Authentication (`BCryptPasswordEncoder` cost 12) and role management (`ADMIN`, `ANALYST`, `VIEWER`) stored in relational tables (`usuarios`, `roles`, `usuario_rol`), with stateless HTTP Basic authentication, CORS policies, identity resolution (`SecurityContextHelper`), and route/method authorization enforced in Spring Security.
- **Asset Inventory**: CRUD and logical deactivation (`activo = FALSE`) for hardware, software, network, and cloud assets with literal IPv4/IPv6 validation (`INET`) and foreign-key coherence.
- **Vulnerability Catalog & CVSS**: Management of vulnerability definitions, standardized CVSS v3.1/v4.0 severity assessments, and idempotent `UPSERT` ingestion.
- **Findings (`Hallazgos`)**: Lifecycle state machine (`ABIERTO` -> `EN_REVISION` -> `EN_REMEDIACION` -> `RESUELTO` / `FALSO_POSITIVO` / `RIESGO_ACEPTADO`) enforced in explicit JDBC transactions.
- **Remediation, Comments & Evidence (`SHA-256`)**: Action plans, dual verification with **segregation of duties**, technical notes, and JSON/multipart evidence uploads with real `SHA-256` hashing and anti-Path-Traversal protections.
- **ICT Suppliers & DORA Contracts**: Vendor management, SLA contracts, and `/alertas-dora` detection (`VENCIDO`, `PROXIMO_A_VENCER`, `VIGENTE`, `INACTIVO`).
- **Batch JSON Import & Concurrent Reporting**: Asynchronous JSON import (`importacionExecutor`) with atomic all-or-nothing JDBC rollback, plus a Producer–Consumer PDF/CSV reporting engine (`ArrayBlockingQueue`, `Hilo-Despachador`, `ThreadPoolExecutor` + `CallerRunsPolicy`, `AtomicInteger` metrics, **SSE** `informe-listo`, and anti-CSV-Injection protection).
- **Hardened Configuration Bootstrap**: Fail-fast XML/XSD infrastructure configuration (`infra-config/infraestructura.xml`) with anti-XXE protection, local secret files (`secrets/`), and mandatory HTTPS/TLS (`8443`).

### Pending Scope (Next Phases)
- **Web/Desktop Client (`desktop-client/`)**: Angular / Ionic workspace reserved for UI implementation.
- **Android Client (`android-app/`)**: Architecture and Ionic/native choice pending confirmation with **PMDM** (`ADR-005`).
- **Additional Planned Features**: External process invocation (`ProcessBuilder`) and file-based JSONL audit trails referenced in the initial weekly plan are not implemented in the current backend cut.

---

## 2. Architecture Summary

```text
+----------------------+       +----------------------+
|    desktop-client    |       |     android-app      |
| (Angular/Ionic - TBD)|       | (Pending PMDM ADR-5) |
+----------+-----------+       +----------+-----------+
           |                              |
           +--------------+---------------+
                          | HTTPS / REST (JSON + SSE) - Port 8443
                          v
           +------------------------------+
           |           backend            |
           | Java 25 + Spring Boot 3.5.7  |
           |  Stateless RBAC + XML/XSD    |
           +--------------+---------------+
                          | JDBC + HikariCP + DAO (ADR-004)
                          v
           +------------------------------+
           |          database            |
           |  PostgreSQL 16.8 in Docker   |
           |  (127.0.0.1:5433 + Secrets)  |
           +------------------------------+
```

- **Single Backend Entrypoint (`ADR-001`)**: Both `desktop-client` and `android-app` communicate exclusively with the **Java REST API** (`backend/`) over HTTPS (`8443`).
- **Database Isolation**: Client applications **never** connect directly to PostgreSQL.
- **Closed-Layer Architecture**: `Controller -> DTO (Java 25 record) -> Service -> DAO (JDBC PreparedStatement) -> PostgreSQL`.
- **Persistence Strategy (`ADR-004`)**: Approved for pure **JDBC + HikariCP + DAO** with explicit manual transactions (`setAutoCommit(false)` / `commit` / `rollback`) and no JPA/Hibernate.
- **Pending Technical Decision (`ADR-005`)**: Android client stack (Capacitor reuse vs. native Kotlin/Java) pending confirmation with the **PMDM** faculty.

---

## 3. Repository Structure

| Path | Description |
| :--- | :--- |
| `backend/` | Java 25 / Spring Boot 3.5.7 REST API server, XML/XSD bootstrap, RBAC security, concurrency, JDBC DAOs, and JUnit 5 test suites. |
| `infra-config/` | External infrastructure XML (`infraestructura.xml`) and strict W3C XSD schema (`infraestructura.xsd`). |
| `secrets/` | Secret templates (`*.example`) and git-ignored local secret files (`db_password.txt`, `ssl_keystore_password.txt`). |
| `scripts/` | Development TLS certificate generators (`generar-certificado-dev.ps1` / `.sh`) creating local PKCS#12 keystores. |
| `keystore/` | Local git-ignored TLS keystore directory (`localhost.p12` generated by `scripts/`). |
| `database/migrations/` | Versioned, sequential SQL schema migration scripts (`V001`–`V004`). |
| `database/seeds/` | Synthetic sample datasets (`S001`–`S004`) and consolidated idempotent `seed.sql`. |
| `data/valid/` | Valid JSON payloads (`assets.json`, `providers.json`, `vulnerabilities_valid.json`). |
| `data/invalid/` | Malformed or rule-violating JSON payloads for negative & rollback testing. |
| `desktop-client/` | Reserved workspace for the Angular / Ionic (TypeScript) client application. |
| `android-app/` | Reserved workspace for the Android client (`ADR-005`). |
| `docs/architecture/` | Architecture Decision Records (`decisions.md`). |
| `docs/api/` | REST API documentation and JSON import contract (`json-import-format.md`). |
| `docs/planning/` | Weekly workflow (`weekly-workflow.md`) and AI usage policy (`ai-usage.md`). |
| `docs/testing/`, `docs/sge/`, `docs/digitalizacion/`, `docs/sostenibilidad/`, `docs/ipe/`, `docs/english/` | Verification and cross-curricular DAM module documentation spaces. |
| `.github/` | Issue/PR templates, `CODEOWNERS`, and repository hygiene CI workflow (`repo-hygiene.yml`). |

---

## 4. Local Setup: Secrets, TLS, PostgreSQL (Docker) & Backend

Each developer runs an isolated local PostgreSQL instance via Docker Compose using **Docker Secrets** (no `.env` file is required). Shared migrations (`database/migrations/`) and synthetic seeds (`database/seeds/`) keep every local database identical.

### Prerequisites
- **Git** 2.40+
- **Java JDK 25** and **Maven** 3.9+
- **Docker Desktop** (with `docker compose` v2+)

### Step 1: Create local secret files (`secrets/`)
Copy the versioned `*.example` templates in `secrets/` (PowerShell from repository root):

```powershell
Copy-Item secrets\db_password.txt.example secrets\db_password.txt
Copy-Item secrets\ssl_keystore_password.txt.example secrets\ssl_keystore_password.txt
```

Edit both `.txt` files with single-line UTF-8 passwords (`ssl_keystore_password.txt` requires **at least 6 characters** for `keytool`).
> **Important**: `secrets/*.txt` and `keystore/*.p12` are excluded by `.gitignore` and must **never** be committed.

### Step 2: Generate the local TLS certificate (`keystore/localhost.p12`)
```powershell
.\scripts\generar-certificado-dev.ps1
```
Or on Linux / macOS:
```bash
./scripts/generar-certificado-dev.sh
```

### Step 3: Start PostgreSQL and verify healthcheck
```powershell
docker compose up -d
docker compose ps
docker inspect --format='{{json .State.Health}}' vulnfollowup-postgres
```
Wait until the status reports `(healthy)`. PostgreSQL binds strictly to `127.0.0.1:5433` (configurable via optional `POSTGRES_PORT`) and mounts `secrets/db_password.txt` as a read-only Docker Secret.

### Step 4: Apply migrations and seed synthetic test data
```powershell
.\database\seed.ps1
```
Or on Linux / macOS:
```bash
./database/seed.sh
```
This reads the target user/database from `infra-config/infraestructura.xml`, applies `V001`–`V004` and `database/seed.sql` idempotently, and prints table row counts. Test accounts and BCrypt hashes are documented in [`database/seeds/README.md`](./database/seeds/README.md).

### Step 5: Run the Java REST API (`https://127.0.0.1:8443`) & tests
```powershell
cd backend
mvn spring-boot:run
```
To execute the JUnit 5 test suite (unit, MockMvc RBAC, concurrency, and Docker PostgreSQL integration tests):
```powershell
cd backend
mvn test
```
Full backend endpoint documentation and examples are in [`backend/README.md`](./backend/README.md).

### Step 6: Stop PostgreSQL (normal daily shutdown)
```powershell
docker compose stop
# Or stop and remove the container while keeping the persistent volume:
docker compose down
```
> **Warning on Volume Deletion**: Running `docker compose down -v` or `docker volume rm vulnfollowup_pgdata` **permanently deletes** all local database data. Use it only when resetting your local database from scratch.

---

## 5. Branching Strategy & Collaboration

We maintain **four permanent branches**:
1. `main`: Stable milestones ready for demonstration or release.
2. `desarrollo`: Shared integration and joint testing branch.
3. `trabajo/ivanna`: Ivanna's personal working branch.
4. `trabajo/mateo`: Mateo's personal working branch.

All collaboration rules, PowerShell Git commands, PR review policies, and team task distribution (including transversal deliverables assigned to Sergio) are detailed in:
- [`CONTRIBUTING.md`](./CONTRIBUTING.md) (Spanish)
- [`docs/planning/weekly-workflow.md`](./docs/planning/weekly-workflow.md)
- [`SECURITY.md`](./SECURITY.md)
