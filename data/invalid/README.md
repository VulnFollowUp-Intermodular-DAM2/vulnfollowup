# Lotes JSON Inválidos (`data/invalid/`)

## Propósito
Contendrá archivos JSON sintéticos diseñados intencionadamente con errores sintácticos, campos obligatorios ausentes, puntuaciones CVSS fuera de rango (`< 0.0` o `> 10.0`) o tipos de datos incorrectos.

## Uso
- Verificar que el importador JSON del backend Java rechaza entradas inválidas de forma segura, registra el error esperado y no corrompe el estado de la base de datos (atomicidad/transaccionalidad).
