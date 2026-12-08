import { HttpClient } from '@angular/common/http';
import { Injectable, NgZone, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from '../core/services/auth.service';
import {
  InformeEstadoDto,
  InformeMetricasDto,
  InformeRequestDto,
  InformeSseEvento
} from '../models';

/**
 * Servicio HTTP/SSE/Blob para el motor concurrente de informes (/api/v1/informes, PR #12).
 * Cubre solicitud asíncrona (202), métricas en tiempo real, consulta por UUID,
 * suscripción SSE al evento 'informe-listo' y descarga binaria PDF/CSV.
 */
@Injectable({ providedIn: 'root' })
export class InformesService {
  private readonly http = inject(HttpClient);
  private readonly ngZone = inject(NgZone);
  private readonly authService = inject(AuthService);
  private readonly baseUrl = `${environment.apiUrl}/informes`;

  /**
   * Encola la generación asíncrona de un informe (POST /api/v1/informes -> 202 Accepted).
   * Permitido para ADMIN y ANALYST según SecurityConfig.
   */
  solicitarInforme(request?: InformeRequestDto): Observable<InformeEstadoDto> {
    return this.http.post<InformeEstadoDto>(this.baseUrl, request ?? {});
  }

  /**
   * Consulta métricas en tiempo real de cola acotada y pool de workers (GET /api/v1/informes/metricas).
   */
  obtenerMetricas(): Observable<InformeMetricasDto> {
    return this.http.get<InformeMetricasDto>(`${this.baseUrl}/metricas`);
  }

  /**
   * Consulta el estado actual de un informe por su UUID (GET /api/v1/informes/{id}).
   */
  obtenerEstado(id: string): Observable<InformeEstadoDto> {
    return this.http.get<InformeEstadoDto>(`${this.baseUrl}/${id}`);
  }

  /**
   * Abre el canal Server-Sent Events (GET /api/v1/informes/{id}/eventos) que emite 'informe-listo'.
   * Cuando hay cabecera Authorization activa, utiliza fetch streaming con credentials: 'omit'
   * (compatible con CORS stateless de SecurityConfig sin allowCredentials).
   */
  suscribirEventos(id: string): Observable<InformeSseEvento> {
    const url = `${this.baseUrl}/${id}/eventos`;
    const authHeader = this.authService.getAuthorizationHeader();

    if (authHeader) {
      return this.conectarStreamAutenticado(url, authHeader);
    }

    return this.conectarEventSourceNativo(url);
  }

  /**
   * Descarga el archivo binario PDF o CSV de un informe completado (GET /api/v1/informes/{id}/descargar).
   */
  descargarInforme(id: string): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/${id}/descargar`, {
      responseType: 'blob'
    });
  }

  /**
   * Genera una URL temporal segura para iniciar la descarga del Blob en el navegador y la revoca tras su uso.
   */
  dispararDescargaBlob(blob: Blob, nombreFichero: string): void {
    const objectUrl = URL.createObjectURL(blob);
    const enlace = document.createElement('a');
    enlace.href = objectUrl;
    enlace.download = nombreFichero;
    enlace.click();
    setTimeout(() => URL.revokeObjectURL(objectUrl), 1000);
  }

  private conectarStreamAutenticado(url: string, authHeader: string): Observable<InformeSseEvento> {
    return new Observable<InformeSseEvento>((observer) => {
      const controller = new AbortController();

      void (async () => {
        try {
          const response = await fetch(url, {
            method: 'GET',
            headers: {
              Accept: 'text/event-stream',
              Authorization: authHeader
            },
            credentials: 'omit',
            signal: controller.signal
          });

          if (response.status === 401) {
            this.ngZone.run(() => {
              this.authService.logout(true);
              observer.error(new Error('Sesión expirada o no autorizada (HTTP 401) en stream SSE.'));
            });
            return;
          }

          if (!response.ok || !response.body) {
            this.ngZone.run(() => {
              observer.error(new Error(`No se pudo abrir el canal SSE (HTTP ${response.status}).`));
            });
            return;
          }

          const reader = response.body.getReader();
          const decoder = new TextDecoder('utf-8');
          let buffer = '';

          while (!controller.signal.aborted) {
            const { done, value } = await reader.read();
            if (done) {
              break;
            }

            buffer += decoder.decode(value, { stream: true });
            const bloques = buffer.split(/\r?\n\r?\n/);
            buffer = bloques.pop() ?? '';

            for (const bloque of bloques) {
              const evento = this.parsearBloqueSse(bloque);
              if (evento) {
                this.ngZone.run(() => observer.next(evento));
              }
            }
          }

          if (!controller.signal.aborted && buffer.trim().length > 0) {
            const eventoFinal = this.parsearBloqueSse(buffer);
            if (eventoFinal) {
              this.ngZone.run(() => observer.next(eventoFinal));
            }
          }

          if (!controller.signal.aborted) {
            this.ngZone.run(() => observer.complete());
          }
        } catch (err) {
          if (!controller.signal.aborted) {
            this.ngZone.run(() => observer.error(err));
          }
        }
      })();

      return () => {
        controller.abort();
      };
    });
  }

  private conectarEventSourceNativo(url: string): Observable<InformeSseEvento> {
    return new Observable<InformeSseEvento>((observer) => {
      const eventSource = new EventSource(url);

      const manejarEvento = (event: MessageEvent<string>, tipoPorDefecto: string) => {
        this.ngZone.run(() => {
          const estado = this.parsearEstadoJson(event.data);
          if (estado) {
            observer.next({
              tipo: tipoPorDefecto,
              id: event.lastEventId || estado.id,
              estado
            });
          }
        });
      };

      eventSource.addEventListener('informe-listo', (event) => {
        manejarEvento(event as MessageEvent<string>, 'informe-listo');
      });

      eventSource.onmessage = (event: MessageEvent<string>) => {
        manejarEvento(event, 'message');
      };

      eventSource.onerror = (err) => {
        this.ngZone.run(() => observer.error(err));
      };

      return () => {
        eventSource.close();
      };
    });
  }

  private parsearBloqueSse(bloque: string): InformeSseEvento | null {
    const lineas = bloque.split(/\r?\n/);
    let tipoEvento = 'informe-listo';
    let idEvento: string | undefined;
    const datos: string[] = [];

    for (const linea of lineas) {
      if (!linea || linea.startsWith(':')) {
        continue;
      }
      if (linea.startsWith('event:')) {
        tipoEvento = linea.slice(6).trim() || 'informe-listo';
      } else if (linea.startsWith('id:')) {
        idEvento = linea.slice(3).trim() || undefined;
      } else if (linea.startsWith('data:')) {
        datos.push(linea.slice(5).trimStart());
      }
    }

    if (datos.length === 0) {
      return null;
    }

    const estado = this.parsearEstadoJson(datos.join('\n'));
    if (!estado) {
      return null;
    }

    return {
      tipo: tipoEvento,
      id: idEvento ?? estado.id,
      estado
    };
  }

  private parsearEstadoJson(rawData: string): InformeEstadoDto | null {
    try {
      return JSON.parse(rawData) as InformeEstadoDto;
    } catch {
      return null;
    }
  }
}
