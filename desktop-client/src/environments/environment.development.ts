// Configuración de entorno de desarrollo local apuntando a Spring Boot HTTPS (puerto 8443)
// Nunca incluir contraseñas ni claves privadas en archivos del cliente.
export const environment = {
  production: false,
  appName: 'VulnFollowUp (Desarrollo)',
  apiUrl: 'https://localhost:8443/api/v1'
};
