import { EstadoHallazgo } from './hallazgo.model';
import { SeveridadCvss } from './vulnerabilidad.model';

// Formatos soportados por el motor concurrente de informes (InformeService.java)
export type FormatoInforme = 'PDF' | 'CSV';

// Estados de ciclo de vida de generación asíncrona de informes
export type EstadoInforme = 'EN_COLA' | 'GENERANDO' | 'COMPLETADO' | 'FALLIDO';

// DTO de entrada alineado con InformeRequestDto.java (record Java 25)
export interface InformeRequestDto {
  formato?: FormatoInforme;
  estadoHallazgo?: EstadoHallazgo | string | null;
  severidad?: SeveridadCvss | string | null;
  titulo?: string | null;
}

// DTO de salida alineado con InformeEstadoDto.java (record Java 25)
export interface InformeEstadoDto {
  id: string;
  formato: FormatoInforme | string;
  titulo: string;
  estado: EstadoInforme | string;
  solicitadoPor?: number | null;
  solicitadoPorNombre?: string | null;
  nombreArchivo?: string | null;
  tamanoBytes?: number | null;
  mensajeError?: string | null;
  creadoEn?: string | null;
  finalizadoEn?: string | null;
}

// DTO de métricas concurrentes alineado con InformeMetricasDto.java (record Java 25)
export interface InformeMetricasDto {
  totalSolicitados: number;
  enCola: number;
  generandoActivos: number;
  completados: number;
  fallidos: number;
  rechazadosPorColaLlena: number;
  capacidadMaximaCola: number;
  hilosPoolActivos: number;
  tamanoMaximoPool: number;
  informesEnMemoria: number;
}

// Evento recibido por SSE en GET /api/v1/informes/{id}/eventos (evento 'informe-listo')
export interface InformeSseEvento {
  tipo: 'informe-listo' | string;
  id?: string;
  estado: InformeEstadoDto;
}
