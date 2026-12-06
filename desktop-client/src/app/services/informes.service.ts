import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, NgZone, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { FiltroInformeParams, NotificacionSseEvento } from '../models';

/**
 * Servicio para notificaciones en tiempo real vía SSE (EventSource)
 * y descarga binaria de informes en PDF/CSV mediante Blob.
 */
@Injectable({ providedIn: 'root' })
export class InformesService {
  private readonly http = inject(HttpClient);
  private readonly ngZone = inject(NgZone);
  private readonly baseUrl = `${environment.apiUrl}/informes`;

  /**
   * Abre un canal Server-Sent Events (EventSource) ejecutando emisiones dentro de NgZone
   * para asegurar la detección de cambios de Angular y cerrando la conexión al desuscribirse.
   */
  conectarNotificacionesSse(rutaRelativa = '/informes/notificaciones'): Observable<NotificacionSseEvento> {
    const url = rutaRelativa.startsWith('http')
      ? rutaRelativa
      : `${environment.apiUrl}${rutaRelativa.startsWith('/') ? rutaRelativa : `/${rutaRelativa}`}`;

    return new Observable<NotificacionSseEvento>((observer) => {
      const eventSource = new EventSource(url, { withCredentials: true });

      eventSource.onmessage = (event: MessageEvent<string>) => {
        this.ngZone.run(() => {
          try {
            const parsed = JSON.parse(event.data) as NotificacionSseEvento;
            observer.next(parsed);
          } catch {
            observer.next({ tipo: 'MENSAJE', mensaje: event.data });
          }
        });
      };

      eventSource.onerror = (err) => {
        this.ngZone.run(() => {
          observer.error(err);
        });
      };

      return () => {
        eventSource.close();
      };
    });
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
