# Pautas de Uso Responsable de Inteligencia Artificial (`ai-usage.md`)

Este documento define las normas acordadas por el equipo de **VulnFollowUp** para utilizar asistentes de Inteligencia Artificial como apoyo al aprendizaje y desarrollo en segundo curso de DAM.

---

## 1. Principio Fundamental: Comprensión Total

- **Regla del 100 % de comprensión**: Ningún fragmento de código, consulta SQL, configuración Docker o documento generado con ayuda de IA se incorpora al repositorio si los tres integrantes del equipo (**Ivanna, Mateo y Sergio**) no pueden explicar su funcionamiento línea por línea durante una defensa técnica.
- **Autoría y responsabilidad**: La responsabilidad sobre la calidad, seguridad y corrección del código recae siempre en los tres estudiantes autores del proyecto, nunca en la herramienta.

---





## 2. Usos Permitidos y Recomendados

1. **Arranque y estructuración**: Generación de plantillas de documentación, configuración base de herramientas y explicación comparativa de alternativas técnicas (por ejemplo, JDBC frente a JPA).
2. **Resolución de dudas conceptuales**: Explicación de errores de compilación, sintaxis de consultas SQL en PostgreSQL, concurrencia en Java o tipado en TypeScript.
3. **Generación de datos sintéticos**: Creación de lotes JSON de prueba (`data/valid/`, `data/invalid/`) y datos semilla ficticios (`database/seeds/`).
4. **Revisión preliminar**: Detección de posibles casos límite, mejoras de legibilidad o validación de reglas de seguridad antes de abrir una Pull Request.

---







## 3. Prácticas Prohibidas

1. **Prohibido enviar secretos o datos reales**: Nunca se deben pegar contraseñas de `secrets/*.txt`, certificados `*.p12`, tokens de GitHub, claves privadas ni datos personales en prompts de IA.
2. **Prohibido copiar y pegar a ciegas**: No se aceptan bloques de código masivos sin probarlos localmente ni adaptarlos a la arquitectura real de `VulnFollowUp`.
3. **Prohibido inventar requisitos o lógica ficticia**: La IA no debe decidir reglas de negocio no acordadas ni introducir dependencias innecesarias.

---








  
## 4. Verificación en las Pull Requests

Al abrir o revisar una Pull Request en la que se haya empleado asistencia de IA:
- El autor debe haber probado manualmente los cambios en su entorno local.
- El revisor puede formular preguntas sobre el diseño o implementación en los comentarios de la PR antes de aprobarla.
