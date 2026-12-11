# VulnFollowUp

**VulnFollowUp** is a centralized vulnerability tracking, asset management, and remediation coordination platform developed as the second-year **DAM (Multiplatform Application Development)** intermodular project.

---

## 1. Project Overview & Scope

VulnFollowUp enables security and IT teams to register corporate assets, catalog vulnerabilities with **CVSS** scoring, track specific findings (asset–vulnerability associations), coordinate remediation workflows with evidence and comments, manage ICT suppliers and SLA contracts under **DORA** rules, batch-import structured JSON payloads, and generate executive reports concurrently.

### Implemented Core Capabilities (`backend/`, `database/`, `desktop-client/`)
- **Users & Stateless RBAC (`ADR-002`)**: Authentication (`BCryptPasswordEncoder` cost 12) and role management (`ADMIN`, `ANALYST`, `VIEWER`) stored in relational tables (`usuarios`, `roles`, `usuario_rol`), with stateless HTTP Basic authentication, CORS policies, identity resolution (`SecurityContextHelper`), and route/method authorization enforced in Spring Security.
- **Asset Inventory**: CRUD and logical deactivation (`activo = FALSE`) for hardware, software, network, and cloud assets with literal IPv4/IPv6 validation (`INET`) and foreign-key coherence.
- **Vulnerability Catalog & CVSS**: Management of vulnerability definitions, standardized CVSS v3.1/v4.0 severity assessments, and idempotent `UPSERT` ingestion.
- **Findings (`Hallazgos`)**: Lifecycle state machine (`ABIERTO` -> `EN_REVISION` -> `EN_REMEDIACION` -> `RESUELTO` / `FALSO_POSITIVO` / `RIESGO_ACEPTADO`) enforced in explicit JDBC transactions.
- **Remediation, Comments & Evidence (`SHA-256`)**: Action plans, dual verification with **segregation of duties**, technical notes, and JSON/multipart evidence uploads with real `SHA-256` hashing and anti-Path-Traversal protections.
- **ICT Suppliers & DORA Contracts**: Vendor management, SLA contracts, and `/alertas-dora` detection (`VENCIDO`, `PROXIMO_A_VENCER`, `VIGENTE`, `INACTIVO`).
- **Batch JSON Import & Concurrent Reporting**: Asynchronous JSON import (`importacionExecutor`) with atomic all-or-nothing JDBC rollback, plus a Producer–Consumer PDF/CSV reporting engine (`ArrayBlockingQueue`, `Hilo-Despachador`, `ThreadPoolExecutor` + `CallerRunsPolicy`, `AtomicInteger` metrics, **SSE** `informe-listo`, and anti-CSV-Injection protection).
- **Hardened Configuration Bootstrap**: Fail-fast XML/XSD infrastructure configuration (`infra-config/infraestructura.xml`) with anti-XXE protection, local secret files (`secrets/`), and mandatory HTTPS/TLS (`8443`).
- **Web/Desktop Client Foundation (`desktop-client/`)**: Operational **Angular 22.1.8 + Ionic 9.0.15 + TypeScript** standalone application connected exclusively to `https://localhost:8443/api/v1` (`ADR-001`), featuring `LoginPage` (with TLS error `0` guidance), RBAC-driven `MainLayoutComponent` (`authGuard`, `guestGuard`, `roleGuard`, `authInterceptor`), full `ActivosPage` CRUD (KPI cards, filters, IP literal validator, provider/contract coherence), and all `11` TypeScript models and `11` HTTP/multipart/SSE/Blob services ready.

### Pending Scope (Final Phase 70–100 %)
- **Remaining Web Views (`desktop-client/`)**: Connect the remaining UI pages (`Hallazgos`, `Vulnerabilidades CVSS`, `Proveedores`, `Contratos DORA`, `Importación JSON`, `Informes / SSE`) reusing the 11 implemented Angular services once UI prototypes are finalized.
- **Android Client (`android-app/`)**: Architecture (Ionic/Capacitor vs. native Kotlin/Java) pending confirmation with **PMDM** (`ADR-005`).
- **Additional Planned Features**: Asset/provider batch import endpoints and file-based JSONL audit trails deferred to the final phase.

---

## 2. Architecture Summary

```text
+---------------------------+       +----------------------+
|      desktop-client       |       |     android-app      |
| Angular 22 + Ionic 9 (TS) |       | (Pending PMDM ADR-5) |
+-------------+-------------+       +----------+-----------+
              |                                |
              +---------------+----------------+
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
- **Persistence Strategy (`ADR-004`)**: Pure **JDBC + HikariCP + DAO** with explicit manual transactions (`setAutoCommit(false)` / `commit` / `rollback`) and zero JPA/Hibernate.
- **Pending Technical Decision (`ADR-005`)**: Android client stack pending confirmation with the **PMDM** faculty.

---

## 3. Repository Structure

| Path | Description |
| :--- | :--- |
| `backend/` | Java 25 / Spring Boot 3.5.7 REST API server, XML/XSD bootstrap, RBAC security, concurrency, JDBC DAOs, and JUnit 5 test suites. |
| `backend/tests/` | Automated **Postman** collection (`VulnFollowUp.postman_collection.json`, 53 requests), environment template (`VulnFollowUp-Local.postman_environment.example.json`), sample evidence, and guide. |
| `desktop-client/` | Angular 22.1.8 + Ionic 9.0.15 + TypeScript client (Login, RBAC split-pane layout, Assets CRUD, 11 models and 11 API services). |
| `android-app/` | Reserved workspace for the Android client (`ADR-005`). |
| `infra-config/` | External infrastructure XML (`infraestructura.xml`) and strict W3C XSD schema (`infraestructura.xsd`). |
| `secrets/` | Secret templates (`*.example`) and git-ignored local secret files (`db_password.txt`, `ssl_keystore_password.txt`). |
| `scripts/` | Local TLS certificate generators (`generar-certificado-dev.ps1` / `.sh`), Newman test runner (`run-postman-tests.ps1`), and safe ZIP packager. |
| `keystore/` | Local git-ignored TLS keystore directory (`localhost.p12` generated by `scripts/`). |
| `database/` | Versioned migrations (`V001`–`V004`), synthetic seeds (`S001`–`S004`), `seed.sql`, `seed.ps1`/`.sh`, and unified EER diagram ([`diagrama-eer.svg`](./database/diagrama-eer.svg)). |
| `data/` | Valid (`assets.json`, `providers.json`, `vulnerabilities_valid.json`) and invalid (`assets_invalid.json`, `providers_invalid.json`, rollback & malformed syntax) JSON payloads. |
| `docs/ui/` | Static UI/UX backup (`Navegacion_movil_VulnFollowUp.pdf`, `Navegacion_movil_VulnFollowUp.png`, `logo_vulnfollowup.jpeg`), role visibility, and UI ↔ REST endpoint map. |
| `docs/architecture/` | ADRs (`decisions.md`), use cases (`use-cases.md`, `use-cases-and-flows.md`), RBAC model (`user-role-model.md`), and 4 SVG flow/sequence diagrams (`diagrams/`). |
| `docs/api/` | REST API reference (`API.md`) and JSON import schema specification (`json-import-format.md`). |
| `docs/deployment/` | ASIR deployment & Tailscale demo verification guide ([`asir-demo-tailscale.md`](./docs/deployment/asir-demo-tailscale.md)). |
| `docs/testing/` | Core manual test plan (`test-plan-core.md`) and testing index (`TESTING.md`). |
| `docs/overleaf/` | LaTeX sources (`actividad-1`, `actividad-2`, `actividad-3`, `memoria-hito-seguimiento`) ready for Overleaf compilation. |
| `docs/planning/`, `docs/sge/`, `docs/digitalizacion/`, `docs/sostenibilidad/`, `docs/ipe/`, `docs/english/` | Weekly workflow, formal AI declaration (`ai-usage.md`), and cross-curricular DAM deliverables. |
| `.github/` | Issue/PR templates, `CODEOWNERS`, and repository hygiene CI workflow (`repo-hygiene.yml`). |

---

## 4. UI/UX Design & Prototypes

- **Public read-only Figma prototype:** [VulnFollowUp — Figma Prototype (read-only)](https://www.figma.com/design/UalTdT8uMbViLj1Qv78czX/VulnFollowUp?node-id=0-1&t=UUslq3kpTIEFZCdK-1)
- **Static backup in repository:** [`docs/ui/`](./docs/ui/UI.md) — contains the 5-screen mobile navigation flow (`390x844 px`: `1. Login` → `2. Dashboard` → `3. Hallazgos` → `4. Detalle del hallazgo` → `5. Activos`) exported in [`Navegacion_movil_VulnFollowUp.pdf`](./docs/ui/Navegacion_movil_VulnFollowUp.pdf) and [`Navegacion_movil_VulnFollowUp.png`](./docs/ui/Navegacion_movil_VulnFollowUp.png), the official logo ([`logo_vulnfollowup.jpeg`](./docs/ui/logo_vulnfollowup.jpeg)), RBAC screen rules, and the UI ↔ REST endpoint mapping table.

---

## 5. Local Setup: Secrets, TLS, PostgreSQL, Backend, Client & Postman

Each developer runs an isolated local PostgreSQL instance via Docker Compose using **Docker Secrets** (no `.env` file is required). Shared migrations (`database/migrations/`) and synthetic seeds (`database/seeds/`) keep every local database identical.

### Prerequisites
- **Git** 2.40+
- **Java JDK 25** and **Maven** 3.9+
- **Docker Desktop** (with `docker compose` v2+)
- **Node.js 22 LTS + npm 10+** (only required for `desktop-client/` or Newman CLI)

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
This reads the target user/database from `infra-config/infraestructura.xml`, applies `V001`–`V004` and `database/seed.sql` idempotently, and prints table row counts. Synthetic test accounts (`ADMIN`, `ANALYST`, `VIEWER`) and BCrypt hashes are documented in [`database/seeds/DATABASE-SEEDS.md`](./database/seeds/DATABASE-SEEDS.md).

### Step 5: Run the Java REST API (`https://127.0.0.1:8443`) & JUnit 5 tests
```powershell
mvn -f backend\pom.xml spring-boot:run
```
To execute the JUnit 5 test suite (unit, MockMvc RBAC, concurrency, and Docker PostgreSQL integration tests):
```powershell
mvn -f backend\pom.xml test
```
Full backend endpoint documentation is in [`backend/BACKEND.md`](./backend/BACKEND.md).

### Step 6: Run the Web/Desktop Client (`desktop-client/`)
```powershell
cd desktop-client
npm install
npm run typecheck
npm start
```
Accept the local self-signed TLS certificate once by visiting `https://localhost:8443/api/v1/health` in your browser, then open `http://localhost:4200`. Full client guide in [`desktop-client/DESKTOP-CLIENT.md`](./desktop-client/DESKTOP-CLIENT.md).

### Step 7: Run the Postman / Newman API Suite (`backend/tests/`)
Import [`backend/tests/VulnFollowUp.postman_collection.json`](./backend/tests/VulnFollowUp.postman_collection.json) and a local copy of [`backend/tests/VulnFollowUp-Local.postman_environment.example.json`](./backend/tests/VulnFollowUp-Local.postman_environment.example.json) in Postman Desktop (disabling SSL certificate verification for the local self-signed cert and setting the synthetic passwords from `database/seeds/DATABASE-SEEDS.md`), or run via Newman in PowerShell:
```powershell
.\scripts\run-postman-tests.ps1
```
See [`backend/tests/BACKEND-TESTS.md`](./backend/tests/BACKEND-TESTS.md) for the full 53-request breakdown across `ADMIN`, `ANALYST`, and `VIEWER`.

### Step 8: Stop PostgreSQL (normal daily shutdown)
```powershell
docker compose stop
# Or stop and remove the container while keeping the persistent volume:
docker compose down
```
> **Warning on Volume Deletion**: Running `docker compose down -v` or `docker volume rm vulnfollowup_pgdata` **permanently deletes** all local database data. Use it only when resetting your local database from scratch.

---

## 6. Branching Strategy & Collaboration

We maintain **five team branches**:
1. `main`: Stable milestones ready for demonstration or release (protected).
2. `desarrollo`: Shared integration and joint testing branch (protected, integrated via PR).
3. `trabajo/mateo`: Mateo's personal working branch.
4. `trabajo/ivanna`: Ivanna's personal working branch.
5. `trabajo/sergio`: Sergio's personal working branch.

All collaboration rules, PowerShell Git commands, PR review policies, and team task distribution are detailed in:
- [`CONTRIBUTING.md`](./CONTRIBUTING.md) (Spanish)
- [`docs/planning/weekly-workflow.md`](./docs/planning/weekly-workflow.md)
- [`SECURITY.md`](./SECURITY.md)
