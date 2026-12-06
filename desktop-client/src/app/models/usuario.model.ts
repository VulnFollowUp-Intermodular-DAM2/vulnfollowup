// Roles oficiales del sistema según V001 y ADR-002 (sin tablas adicionales de permisos)
export type RolUsuario = 'ADMIN' | 'ANALYST' | 'VIEWER';

// DTO de entrada para POST /api/v1/auth/login (alineado con LoginRequestDto.java)
export interface LoginRequestDto {
  email: string;
  password: string;
}

// DTO de salida seguro de usuario autenticado (alineado con UsuarioResponseDto.java)
export interface UsuarioResponseDto {
  id: number;
  nombreUsuario: string;
  email: string;
  activo: boolean;
  rol: RolUsuario | string;
}
