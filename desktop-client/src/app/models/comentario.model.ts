// DTO alineado con ComentarioDto.java (record Java 25)
export interface ComentarioDto {
  id?: number | null;
  hallazgoId: number;
  usuarioId?: number | null;
  autorNombre?: string | null;
  contenido: string;
  creadoEn?: string | null;
}
