// Estados del ciclo de vida del hallazgo en V003
export type EstadoHallazgo =
  | 'ABIERTO'
  | 'EN_REVISION'
  | 'EN_REMEDIACION'
  | 'RESUELTO'
  | 'FALSO_POSITIVO'
  | 'RIESGO_ACEPTADO';

// Prioridades permitidas en V003
export type PrioridadHallazgo = 'BAJA' | 'MEDIA' | 'ALTA' | 'URGENTE';

// DTO de entrada alineado con HallazgoRequestDto.java
export interface HallazgoRequestDto {
  activoId?: number | null;
  vulnerabilidadId?: number | null;
  estado?: EstadoHallazgo | string | null;
  prioridad?: PrioridadHallazgo | string | null;
  asignadoA?: number | null;
  fechaLimite?: string | null;
}

// DTO de salida alineado con HallazgoResponseDto.java
export interface HallazgoResponseDto {
  id: number;
  activoId: number;
  activoNombre: string;
  vulnerabilidadId: number;
  vulnerabilidadCve: string;
  estado: EstadoHallazgo | string;
  prioridad: PrioridadHallazgo | string;
  detectadoEn?: string | null;
  asignadoA?: number | null;
  fechaLimite?: string | null;
  creadoEn?: string | null;
  actualizadoEn?: string | null;
}
