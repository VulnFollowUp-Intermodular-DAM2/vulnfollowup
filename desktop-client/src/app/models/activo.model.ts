// Valores permitidos en PostgreSQL (V002: chk_activos_criticidad / chk_proveedores_criticidad)
export type Criticidad = 'BAJA' | 'MEDIA' | 'ALTA' | 'CRITICA';

// Tipos de activo permitidos en PostgreSQL (V002: chk_activos_tipo)
export type TipoActivo =
  | 'SERVIDOR'
  | 'ESTACION_TRABAJO'
  | 'DISPOSITIVO_RED'
  | 'BASE_DATOS'
  | 'APLICACION_WEB'
  | 'SERVICIO_CLOUD'
  | 'OTRO';

// DTO alineado con ActivoDto.java (record Java 25)
export interface ActivoDto {
  id?: number | null;
  nombre: string;
  codigoInventario?: string | null;
  tipoActivo: TipoActivo | string;
  direccionIp?: string | null;
  fqdn?: string | null;
  ubicacion?: string | null;
  criticidad?: Criticidad | string | null;
  responsableId?: number | null;
  proveedorId?: number | null;
  contratoId?: number | null;
  activo?: boolean | null;
  creadoEn?: string | null;
  actualizadoEn?: string | null;
}
