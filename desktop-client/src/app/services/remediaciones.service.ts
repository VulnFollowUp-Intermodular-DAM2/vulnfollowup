import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { RemediacionRequestDto, RemediacionResponseDto } from '../models';

/**
 * Servicio HTTP para planes de remediación y doble verificación (/api/v1/remediaciones).
 */
@Injectable({ providedIn: 'root' })
export class RemediacionesService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/remediaciones`;

  listar(hallazgoId?: number): Observable<RemediacionResponseDto[]> {
    let params = new HttpParams();
    if (hallazgoId != null) {
      params = params.set('hallazgoId', String(hallazgoId));
    }
    return this.http.get<RemediacionResponseDto[]>(this.baseUrl, { params });
  }

  obtenerPorId(id: number): Observable<RemediacionResponseDto> {
    return this.http.get<RemediacionResponseDto>(`${this.baseUrl}/${id}`);
  }

  listarPorHallazgo(hallazgoId: number): Observable<RemediacionResponseDto[]> {
    return this.http.get<RemediacionResponseDto[]>(`${this.baseUrl}/hallazgo/${hallazgoId}`);
  }

  crear(dto: RemediacionRequestDto): Observable<RemediacionResponseDto> {
    return this.http.post<RemediacionResponseDto>(this.baseUrl, dto);
  }

  verificar(id: number, verificadoPor?: number): Observable<RemediacionResponseDto> {
    let params = new HttpParams();
    if (verificadoPor != null) {
      params = params.set('verificadoPor', String(verificadoPor));
    }
    return this.http.patch<RemediacionResponseDto>(
      `${this.baseUrl}/${id}/verificar`,
      verificadoPor != null ? { verificadoPor } : null,
      { params }
    );
  }
}
