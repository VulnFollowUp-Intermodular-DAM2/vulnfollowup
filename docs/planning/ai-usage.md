# Pautas y Declaración de Uso Responsable de Inteligencia Artificial (`ai-usage.md`)

Este documento recoge las normas acordadas por el equipo de **VulnFollowUp** (**Mateo García Carrasco**, **Ivanna Simosa Subero** y **Sergio Barahona Martín**) y la declaración formal de uso responsable de herramientas de Inteligencia Artificial durante el desarrollo del proyecto intermodular de 2.º curso de DAM (curso 2026–2027).

---

## 1. Principio Fundamental: Comprensión Total y Autoría

- **Regla del 100 % de comprensión:** ningún fragmento de código Java/TypeScript, consulta SQL, configuración Docker o documento generado con ayuda de IA se incorpora al repositorio si los tres integrantes del equipo no pueden explicar su funcionamiento línea por línea durante una revisión técnica.
- **Supervisión, pruebas y validación humana:** todo contenido o código sugerido ha sido analizado, adaptado, probado manualmente (JUnit 5, MockMvc, integración PostgreSQL, `tsc --noEmit` y Postman) e integrado mediante Pull Request.
- **Compromiso íntegro de autoría:** los integrantes del equipo asumen en su totalidad la autoría, el diseño arquitectónico (`ADR-001` a `ADR-005`), el funcionamiento del software y la documentación presentada en la memoria.

---

## 2. Herramientas Utilizadas y Ámbitos de Uso

El empleo de herramientas de IA se ha limitado estrictamente a tareas de organización, consultoría y asistencia técnica a partir de decisiones tomadas previamente por el equipo:

1. **ChatGPT (OpenAI):**
   - **Planificación y seguimiento semanal:** a partir de la arquitectura y el reparto de roles definidos por el equipo, se empleó para desglosar el trabajo en tareas ejecutables y generar los resúmenes semanales cada domingo con la hoja de ruta de cada integrante.
   - **Apoyo documental:** estructuración y mejora de cohesión en la memoria técnica partiendo siempre de borradores propios.
2. **Google Antigravity (IDE y asistente conversacional):**
   - **Asistencia en desarrollo:** agilización puntual en Java 25 / Spring Boot 3.5.7 / JDBC puro (`backend/`) y Angular 22 / Ionic 9 (`desktop-client/`), mantenimiento de JavaDoc en español y depuración de formatos (`UTF-8 sin BOM`, `LF`).
   - **Consultoría, aprendizaje y segundas opiniones:** resolución de dudas conceptuales (PostgreSQL, concurrencia, Angular Signals), explicaciones con analogías para afianzar conceptos y contraste de alternativas técnicas (como JDBC puro + DAO frente a JPA en `ADR-004`).
   - **Generación de datos sintéticos:** apoyo en la elaboración de lotes JSON ficticios (`data/valid/`, `data/invalid/`) y semillas sintéticas (`database/seeds/`).

---

## 3. Prácticas Prohibidas

1. **Prohibido enviar secretos o datos reales:** nunca se introducen contraseñas locales de `secrets/*.txt`, certificados `*.p12`, archivos `.env`, tokens ni datos personales reales en herramientas de IA.
2. **Prohibido copiar y pegar a ciegas:** no se aceptan bloques sin comprensión completa, pruebas locales ni encaje exacto con la arquitectura cerrada de **VulnFollowUp**.
3. **Prohibido delegar decisiones de negocio:** la IA no define requisitos funcionales, arquitectura ni cambios en ramas protegidas (`desarrollo` o `main`).

---

## 4. Verificación en las Pull Requests

Al abrir o revisar una Pull Request en la que se haya empleado asistencia de IA:
- El autor debe haber validado manualmente los cambios en su entorno local.
- El revisor puede formular preguntas sobre diseño, SQL, concurrencia o seguridad en los comentarios de la PR antes de aprobar la integración.
