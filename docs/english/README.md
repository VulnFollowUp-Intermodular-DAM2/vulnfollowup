# English Technical Documentation & Glossary (`docs/english/`)

---







## 1. Technical Summary

**VulnFollowUp** is a centralized cybersecurity management platform designed to track IT assets, catalog known vulnerabilities using standardized **CVSS** scoring, coordinate remediation workflows, and supervise third-party ICT suppliers under the European **DORA** regulation (*Digital Operational Resilience Act*, Regulation (EU) 2022/2554).

### 1.1. System Architecture
The platform follows a decoupled, backend-centric **3-tier client-server architecture**:
- **Database Layer (`PostgreSQL 16.8` in Docker)**: Enforces strict relational integrity across versioned migrations (`V001`–`V004`), storing users, roles, ICT suppliers, contracts/SLAs, assets, vulnerabilities, findings, remediations, technical comments, `SHA-256` evidence metadata, and batch import logs. Client applications never connect directly to PostgreSQL.
- **Backend Layer (`Java 25` + `Spring Boot` + `JDBC` / `HikariCP`)**: Exposes a secure **REST API** over **`HTTPS/TLS` (port `8443`)** backed by a `PKCS#12` keystore (`localhost.p12`). External infrastructure settings are validated fail-fast at startup through **`XML/XSD`** schema validation (`infra-config/infraestructura.xml`), while sensitive credentials remain isolated in git-ignored `secrets/` files.
- **Client Layer (`desktop-client` in Angular/Ionic & `android-app`)**: Consumes the REST API via typed HTTP services, enforcing authentication and role-based interface guards.


### 1.2. Security, Concurrency, and Data Integrity Highlights
- **Authentication & RBAC**: Passwords are hashed with `BCrypt` (`strength 12`), and role-based authorization (`ADMIN`, `ANALYST`, `VIEWER`) is enforced in the Java security layer (`SecurityConfig`), blocking write operations from read-only `VIEWER` auditors with `HTTP 403 Forbidden` and enforcing separation of duties during remediation double-verification (`HTTP 409 Conflict` on self-verification).
- **Transactional Batch Ingestion & Concurrency**: Large JSON vulnerability datasets are processed asynchronously via `ExecutorService` using manual JDBC transaction control (`setAutoCommit(false)`, `commit()`, `rollback()`). If any record fails semantic CVSS validation or SQL constraints, the entire batch rolls back cleanly, preserving zero corrupted records.
- **Concurrent Report Generation with SSE**: Executive and technical PDF/CSV reports are queued using a bounded Producer-Consumer pipeline (`ArrayBlockingQueue`, `ThreadPoolExecutor`, `ConcurrentHashMap`) and push real-time completion notifications to the frontend using **Server-Sent Events (`SseEmitter`)**.
- **Tamper-Evident Auditability**: Remediation evidence files are fingerprinted with a 64-character **`SHA-256`** cryptographic hash verified at database level (`CHECK` constraint), complemented by SLF4J audit logging and `importaciones_lote` tracking (with `logs/audit-*.jsonl` scheduled on the future roadmap).

---







## 2. Technical Glossary

| Term / Acronym | Full Name | Technical Definition in VulnFollowUp |
| :--- | :--- | :--- |
| **CVSS v3.1 / v4.0** | *Common Vulnerability Scoring System* | Open industry standard (FIRST/NIST) used to assess vulnerability severity on a `0.0–10.0` numerical scale (`INFORMATIVA`, `BAJA`, `MEDIA`, `ALTA`, `CRITICA`) based on Base Metric vectors. |
| **DORA** | *Digital Operational Resilience Act* (Regulation (EU) 2022/2554) | EU regulatory framework requiring financial entities to maintain inventories of critical ICT assets, monitor third-party ICT suppliers, enforce contractual SLAs, and prove auditability. |
| **RBAC** | *Role-Based Access Control* | Security authorization model restricting REST endpoints according to user roles (`ADMIN`, `ANALYST`, `VIEWER`) enforced in Java (`SecurityConfig`) without permission tables in PostgreSQL. |
| **TLS / PKCS#12** | *Transport Layer Security / Public-Key Cryptography Standards #12* | Cryptographic protocol (`TLS`) ensuring encrypted HTTPS communication over port `8443`, configured via a password-protected binary keystore file (`.p12`) containing the local server certificate and private key. |
| **SSE** | *Server-Sent Events* | Unidirectional HTTP streaming standard (`text/event-stream`) implemented via Spring's `SseEmitter`, pushing real-time events (`informe-listo`) to the frontend once a concurrent PDF/CSV report finishes generating. |
| **SHA-256** | *Secure Hash Algorithm 256-bit* | Cryptographic hash function (`MessageDigest.getInstance("SHA-256")`) producing a fixed 64-character hexadecimal digest stored in PostgreSQL (`evidencias`) to guarantee file integrity and chain of custody. |
| **JDBC Rollback** | *Java Database Connectivity Transaction Rollback* | Manual transaction recovery (`conn.setAutoCommit(false)` and `conn.rollback()`) that undoes all partial `INSERT` statements during a batch import whenever a validation or SQL error occurs (`0` corrupted rows). |
| **XML / XSD** | *Extensible Markup Language / XML Schema Definition* | Structured external configuration file (`infra-config/infraestructura.xml`) validated at startup against an `.xsd` schema via `SchemaFactory` to detect misconfigurations before initializing the database pool. |
| **HikariCP** | *Hikari Connection Pool* | Lightweight, high-performance JDBC connection pool configured via `DataSourceConfig` and `DbProperties` that reuses persistent PostgreSQL connections, minimizing CPU and memory overhead. |
| **SLA** | *Service Level Agreement* | Contractual commitment with an external ICT provider specifying availability targets and critical incident response times documented in `contratos.nivel_sla`. |

---







## 3. Oral Defense Script & Key Phrases

### 3.1. Short Pitch (1-Minute Oral Defense)
> *"Good morning. Our project is **VulnFollowUp**, a centralized cybersecurity platform built to help financial organizations track IT assets, prioritize vulnerabilities using standardized **CVSS** scoring, and supervise third-party ICT providers under the European **DORA** regulation.*
>
> *The architecture relies on a **PostgreSQL 16** database in Docker, a **Java 25 + Spring Boot** backend using pure **JDBC** and **HikariCP**, and an **Angular/Ionic** desktop client. All communications run over **HTTPS on port 8443** using a **PKCS#12** certificate, while infrastructure parameters are validated at startup via **XML/XSD** and isolated in local `secrets/` files.*
>
> *Access control follows strict server-side **RBAC** (`ADMIN`, `ANALYST`, `VIEWER`) with `BCrypt` hashing and separation of duties during remediation double-verification (`409 Conflict` on self-verification). Batch vulnerability imports guarantee **ACID** atomicity via manual **JDBC rollback**, evidence files are protected with **SHA-256** integrity hashes, and concurrent PDF/CSV reports stream real-time updates through **Server-Sent Events (SSE)**. Thank you."*


### 3.2. Key Technical Sentences for Q&A
- *"VulnFollowUp centralizes vulnerability tracking and DORA third-party ICT governance behind a single HTTPS REST API on port 8443."*
- *"To ensure database atomicity during batch JSON imports, our Java backend disables auto-commit and triggers a full JDBC rollback whenever an invalid CVSS vector is detected."*
- *"Evidence immutability is guaranteed by computing a 64-character SHA-256 cryptographic digest in Java and validating it at PostgreSQL constraint level."*
- *"Report generation uses a bounded Producer-Consumer queue (`ArrayBlockingQueue`) and streams completion events (`informe-listo`) directly to the Angular client via Server-Sent Events (SSE)."*
