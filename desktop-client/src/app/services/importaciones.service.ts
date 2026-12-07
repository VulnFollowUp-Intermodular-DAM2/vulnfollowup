import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ImportacionLoteResponseDto } from '../models';

/**
 * Servicio HTTP para importación masiva asíncrona de lotes JSON (/api/v1/importaciones).
 */
@Injectable({ providedIn: 'root' })
export class ImportacionesService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/importaciones`;

  /**
   * Envía un archivo JSON multipart para su procesamiento en segundo plano (202 Accepted).
   */
  importarVulnerabilidades(file: File, ejecutadoPor?: number): Observable<ImportacionLoteResponseDto> {
    const formData = new FormData();
    formData.append('file', file);

    let params = new HttpParams();
    if (ejecutadoPor != null) {
      params = params.set('ejecutadoPor', String(ejecutadoPor));
    }

    return this.http.post<ImportacionLoteResponseDto>(
      `${this.baseUrl}/vulnerabilidades`,
      formData,
      { params }
    );
  }

  listarLotes(): Observable<ImportacionLoteResponseDto[]> {
    return this.http.get<ImportacionLoteResponseDto[]>(this.baseUrl);
  }

  obtenerLotePorId(id: number): Observable<ImportacionLoteResponseDto> {
    return this.http.get<ImportacionLoteResponseDto>(`${this.baseUrl}/${id}`);
  }
}
