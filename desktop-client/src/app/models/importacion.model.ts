// Estados posibles de un lote de importación masiva (V004)
export type EstadoImportacionLote = 'EN_PROCESO' | 'COMPLETADO' | 'PARCIAL' | 'FALLIDO';

// DTO alineado con ImportacionLoteResponseDto.java
export interface ImportacionLoteResponseDto {
  id: number;
  nombreFichero: string;
  totalRegistros: number;
  registrosExito: number;
  registrosError: number;
  estado: EstadoImportacionLote | string;
  detallesError?: string | null;
  ejecutadoPor?: number | null;
  iniciadoEn?: string | null;
  finalizadoEn?: string | null;
}
