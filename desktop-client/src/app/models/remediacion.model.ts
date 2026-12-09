// DTO de entrada alineado con RemediacionRequestDto.java
export interface RemediacionRequestDto {
  hallazgoId: number;
  planAccion: string;
  fechaLimite?: string | null;
  aplicadaEn?: string | null;
  remediadoPor?: number | null;
  verificadoPor?: number | null;
}

// DTO de salida alineado con RemediacionResponseDto.java
export interface RemediacionResponseDto {
  id: number;
  hallazgoId: number;
  hallazgoEstado?: string | null;
  planAccion: string;
  fechaLimite?: string | null;
  aplicadaEn?: string | null;
  remediadoPor?: number | null;
  remediadoPorNombre?: string | null;
  verificado: boolean;
  verificadoPor?: number | null;
  verificadoPorNombre?: string | null;
  verificadoEn?: string | null;
  creadoEn?: string | null;
  actualizadoEn?: string | null;
}
