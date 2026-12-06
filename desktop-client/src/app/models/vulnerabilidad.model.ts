// Severidades CVSS permitidas en PostgreSQL (V003)
export type SeveridadCvss = 'INFORMATIVA' | 'BAJA' | 'MEDIA' | 'ALTA' | 'CRITICA';

// DTO alineado con VulnerabilidadDto.java (record Java 25)
export interface VulnerabilidadDto {
  id?: number | null;
  cveId: string;
  titulo: string;
  descripcion: string;
  vectorCvss?: string | null;
  puntuacionCvss: number;
  severidad: SeveridadCvss | string;
  publicadaEn?: string | null;
  creadoEn?: string | null;
  actualizadoEn?: string | null;
}
