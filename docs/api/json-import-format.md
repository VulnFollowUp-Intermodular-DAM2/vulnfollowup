## // Tengo que especificar el formato de los campos con nombres, tipos y restricciones que va a tener cada json.
## // En una aplicacion no se pueden aceptar datos a ciegas, hace falta fijar reglas.

## // En el json se definen las tres entidades del dominio: proveedores, activos y vulnerabilidades
## // También se definen los campos exactos que debe tener cada objeto, especificando si son obligatorios o no,
## // su tipo de dato y sus restricciones.




Este documento establece la especificación técnica y las reglas de validación para la carga inicial
e importación en lote de datos mediante archivos JSON en la plataforma VulnFollowUp.

El proceso de importación lee un archivo JSON estructurado que contiene información sobre Proveedores TIC,
Activos Tecnológicos y Vulnerabilidades.
