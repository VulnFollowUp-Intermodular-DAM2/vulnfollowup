// Estados de vigencia calculados por el backend para control DORA (SGE)
export type EstadoDora = 'VIGENTE' | 'PROXIMO_A_VENCER' | 'VENCIDO' | 'INACTIVO';

// DTO de entrada alineado con ContratoRequestDto.java
export interface ContratoRequestDto {
  proveedorId: number;
  codigoReferencia: string;
  descripcion?: string | null;
  fechaInicio: string;
  fechaFin?: string | null;
  nivelSla?: string | null;
  activo?: boolean | null;
}

// DTO de salida alineado con ContratoResponseDto.java
export interface ContratoResponseDto {
  id: number;
  proveedorId: number;
  proveedorNombre: string;
  codigoReferencia: string;
  descripcion?: string | null;
  fechaInicio: string;
  fechaFin?: string | null;
  nivelSla?: string | null;
  activo: boolean;
  estadoDora: EstadoDora | string;
  creadoEn?: string | null;
  actualizadoEn?: string | null;
}
