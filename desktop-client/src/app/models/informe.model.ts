// Evento recibido mediante Server-Sent Events (EventSource) desde la API Java
export interface NotificacionSseEvento {
  tipo: string;
  mensaje: string;
  timestamp?: string;
  payload?: unknown;
}

// Filtros opcionales para exportación de informes PDF/CSV
export interface FiltroInformeParams {
  criticidad?: string;
  estado?: string;
  desde?: string;
  hasta?: string;
}
