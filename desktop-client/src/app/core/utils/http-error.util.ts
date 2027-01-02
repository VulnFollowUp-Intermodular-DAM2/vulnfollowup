import { HttpErrorResponse } from '@angular/common/http';

export interface ErrorHttpTraducido {
  status: number;
  mensaje: string;
  reintentable: boolean;
}

// Nos aseguramos de extraer el mensaje del servidor de forma segura, comprobando su longitud y que no esté vacío.
function extraerMensajeServidor(error: HttpErrorResponse): string | null {
  const cuerpo = error.error;

  if (typeof cuerpo === 'string' && cuerpo.trim().length > 0 && cuerpo.length < 220) {
    return cuerpo.trim();
  }

  if (cuerpo && typeof cuerpo === 'object') {
    const registro = cuerpo as Record<string, unknown>;
    const candidato = registro['mensaje'] ?? registro['message'] ?? registro['error'];

    if (typeof candidato === 'string' && candidato.trim().length > 0 && candidato.length < 220) {
      return candidato.trim();
    }
  }

  return null;
}

//Se traducen los errores extraidos del mensaje del servidor, según corresponda. 

export function traducirErrorHttp(error: unknown): ErrorHttpTraducido {
  if (!(error instanceof HttpErrorResponse)) {
    return {
      status: -1,
      mensaje: 'Ha ocurrido un error inesperado.',
      reintentable: false
    };
  }

  switch (error.status) {
    case 0:
      return {
        status: 0,
        mensaje: 'No se pudo conectar con el servidor HTTPS (localhost:8443). Comprueba que está encendido y el certificado aceptado correctamente.',
        reintentable: true
      };
    case 400:
      return {
        status: 400,
        mensaje: extraerMensajeServidor(error) ?? 'Los datos enviados no son válidos.',
        reintentable: false
      };
    case 401:
      return {
        status: 401,
        mensaje: 'Sesión no válida o expirada.',
        reintentable: false
      };
    case 403:
      return {
        status: 403,
        mensaje: 'Acceso restringido.',
        reintentable: false
      };
    case 409:
      return {
        status: 409,
        mensaje: extraerMensajeServidor(error) ?? 'La operación entra en conflicto con el estado actual.',
        reintentable: false
      };
    case 413:
      return {
        status: 413,
        mensaje: 'El archivo supera el tamaño máximo permitido (10 MB).',
        reintentable: false
      };
    case 429:
      return {
        status: 429,
        mensaje: 'El servicio está ocupado en este momento. Inténtalo de nuevo en unos segundos.',
        reintentable: true
      };
    default:
      return {
        status: error.status,
        mensaje: 'Error interno del servidor. Inténtalo de nuevo.',
        reintentable: error.status >= 500
      };
  }
}
