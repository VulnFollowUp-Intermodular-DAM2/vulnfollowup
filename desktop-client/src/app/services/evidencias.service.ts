import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { EvidenciaRequestDto, EvidenciaResponseDto } from '../models';

/**
 * Servicio HTTP para evidencias técnicas con trazabilidad SHA-256 (/api/v1/evidencias).
 */
@Injectable({ providedIn: 'root' })
export class EvidenciasService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/evidencias`;

  listar(filtros?: { hallazgoId?: number; remediacionId?: number }): Observable<EvidenciaResponseDto[]> {
    let params = new HttpParams();
    if (filtros?.hallazgoId != null) {
      params = params.set('hallazgoId', String(filtros.hallazgoId));
    }
    if (filtros?.remediacionId != null) {
      params = params.set('remediacionId', String(filtros.remediacionId));
    }
    return this.http.get<EvidenciaResponseDto[]>(this.baseUrl, { params });
  }

  obtenerPorId(id: number): Observable<EvidenciaResponseDto> {
    return this.http.get<EvidenciaResponseDto>(`${this.baseUrl}/${id}`);
  }

  listarPorHallazgo(hallazgoId: number): Observable<EvidenciaResponseDto[]> {
    return this.http.get<EvidenciaResponseDto[]>(`${this.baseUrl}/hallazgo/${hallazgoId}`);
  }

  listarPorRemediacion(remediacionId: number): Observable<EvidenciaResponseDto[]> {
    return this.http.get<EvidenciaResponseDto[]>(`${this.baseUrl}/remediacion/${remediacionId}`);
  }

  registrarJson(dto: EvidenciaRequestDto): Observable<EvidenciaResponseDto> {
    return this.http.post<EvidenciaResponseDto>(this.baseUrl, dto);
  }

  /**
   * Sube un archivo binario real mediante multipart/form-data (POST /api/v1/evidencias/upload).
   */
  subirMultipart(
    archivo: File,
    hallazgoId: number,
    remediacionId?: number,
    subidoPor?: number
  ): Observable<EvidenciaResponseDto> {
    const formData = new FormData();
    formData.append('archivo', archivo);
    formData.append('hallazgoId', String(hallazgoId));
    if (remediacionId != null) {
      formData.append('remediacionId', String(remediacionId));
    }
    if (subidoPor != null) {
      formData.append('subidoPor', String(subidoPor));
    }
    return this.http.post<EvidenciaResponseDto>(`${this.baseUrl}/upload`, formData);
  }
}
