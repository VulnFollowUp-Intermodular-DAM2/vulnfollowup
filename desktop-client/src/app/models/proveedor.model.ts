import { Criticidad } from './activo.model';

// DTO alineado con ProveedorDto.java (record Java 25)
export interface ProveedorDto {
  id?: number | null;
  nombre: string;
  cifNif: string;
  emailContacto?: string | null;
  telefonoContacto?: string | null;
  criticidad?: Criticidad | string | null;
  activo?: boolean | null;
  creadoEn?: string | null;
  actualizadoEn?: string | null;
}
