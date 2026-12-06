import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, NgZone, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from '../core/services/auth.service';
import { FiltroInformeParams, NotificacionSseEvento } from '../models';

/**
 * Servicio para notificaciones en tiempo real vía SSE
 * y descarga binaria de informes en PDF/CSV mediante Blob.
 */
@Injectable({ providedIn: 'root' })
export class InformesService {
  private readonly http = inject(HttpClient);
  private readonly ngZone = inject(NgZone);
  private readonly authService = inject(AuthService);
  private readonly baseUrl = `${environment.apiUrl}/informes`;

  /**
   * Abre un canal Server-Sent Events compatible con autenticación HTTP:
   * - Si existe cabecera Authorization activa, utiliza fetch streaming con AbortController
   *   para enviar el header y reaccionar ante 401 (EventSource nativo no admite headers).
   * - Sin cabecera, usa EventSource nativo con credenciales y cierre limpio al desuscribirse.
   */
  conectarNotificacionesSse(rutaRelativa = '/informes/notificaciones'): Observable<NotificacionSseEvento> {
    const url = rutaRelativa.startsWith('http')
      ? rutaRelativa
      : `${environment.apiUrl}${rutaRelativa.startsWith('/') ? rutaRelativa : `/${rutaRelativa}`}`;

    const authHeader = this.authService.getAuthorizationHeader();
    if (authHeader) {
      return this.conectarStreamAutenticado(url, authHeader);
    }

    return this.conectarEventSourceNativo(url);
  }

  /**
   * Descarga un informe ejecutivo en formato PDF como Blob binario.
   */
  descargarInformePdf(filtros?: FiltroInformeParams): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/export/pdf`, {
      params: this.construirParams(filtros),
      responseType: 'blob'
    });
  }

  /**
   * Descarga un informe tabular en formato CSV como Blob binario.
   */
  descargarInformeCsv(filtros?: FiltroInformeParams): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/export/csv`, {
      params: this.construirParams(filtros),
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

  private conectarStreamAutenticado(url: string, authHeader: string): Observable<NotificacionSseEvento> {
    return new Observable<NotificacionSseEvento>((observer) => {
      const controller = new AbortController();

      void (async () => {
        try {
          const response = await fetch(url, {
            method: 'GET',
            headers: {
              Accept: 'text/event-stream',
              Authorization: authHeader
            },
            credentials: 'include',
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

  private conectarEventSourceNativo(url: string): Observable<NotificacionSseEvento> {
    return new Observable<NotificacionSseEvento>((observer) => {
      const eventSource = new EventSource(url, { withCredentials: true });

      eventSource.onmessage = (event: MessageEvent<string>) => {
        this.ngZone.run(() => observer.next(this.parsearPayloadSse('MENSAJE', event.data)));
      };

      eventSource.onerror = (err) => {
        this.ngZone.run(() => observer.error(err));
      };

      return () => {
        eventSource.close();
      };
    });
  }

  private parsearBloqueSse(bloque: string): NotificacionSseEvento | null {
    const lineas = bloque.split(/\r?\n/);
    let tipoEvento = 'MENSAJE';
    const datos: string[] = [];

    for (const linea of lineas) {
      if (!linea || linea.startsWith(':')) {
        continue;
      }
      if (linea.startsWith('event:')) {
        tipoEvento = linea.slice(6).trim() || 'MENSAJE';
      } else if (linea.startsWith('data:')) {
        datos.push(linea.slice(5).trimStart());
      }
    }

    if (datos.length === 0) {
      return null;
    }

    return this.parsearPayloadSse(tipoEvento, datos.join('\n'));
  }

  private parsearPayloadSse(tipoPorDefecto: string, rawData: string): NotificacionSseEvento {
    try {
      const parsed = JSON.parse(rawData) as Partial<NotificacionSseEvento>;
      return {
        tipo: parsed.tipo ?? tipoPorDefecto,
        mensaje: parsed.mensaje ?? rawData,
        timestamp: parsed.timestamp,
        payload: parsed.payload
      };
    } catch {
      return { tipo: tipoPorDefecto, mensaje: rawData };
    }
  }

  private construirParams(filtros?: FiltroInformeParams): HttpParams {
    let params = new HttpParams();
    if (!filtros) {
      return params;
    }
    if (filtros.criticidad) {
      params = params.set('criticidad', filtros.criticidad);
    }
    if (filtros.estado) {
      params = params.set('estado', filtros.estado);
    }
    if (filtros.desde) {
      params = params.set('desde', filtros.desde);
    }
    if (filtros.hasta) {
      params = params.set('hasta', filtros.hasta);
    }
    return params;
  }
}
