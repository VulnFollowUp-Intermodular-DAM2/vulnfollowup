// DTO de entrada JSON alineado con EvidenciaRequestDto.java
export interface EvidenciaRequestDto {
  hallazgoId: number;
  remediacionId?: number | null;
  nombreFichero: string;
  tipoMime: string;
  rutaAlmacenamiento?: string | null;
  tamanoBytes?: number | null;
  contenidoBase64?: string | null;
  contenidoTexto?: string | null;
  subidoPor?: number | null;
}

// DTO de salida alineado con EvidenciaResponseDto.java
export interface EvidenciaResponseDto {
  id: number;
  hallazgoId: number;
  remediacionId?: number | null;
  nombreFichero: string;
  hashSha256: string;
  tipoMime: string;
  rutaAlmacenamiento: string;
  tamanoBytes: number;
  subidoPor?: number | null;
  subidoPorNombre?: string | null;
  subidoEn?: string | null;
}
