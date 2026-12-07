import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ComentarioDto } from '../models';

/**
 * Servicio HTTP para comentarios técnicos asociados a hallazgos (/api/v1/comentarios).
 */
@Injectable({ providedIn: 'root' })
export class ComentariosService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/comentarios`;

  listar(hallazgoId?: number): Observable<ComentarioDto[]> {
    let params = new HttpParams();
    if (hallazgoId != null) {
      params = params.set('hallazgoId', String(hallazgoId));
    }
    return this.http.get<ComentarioDto[]>(this.baseUrl, { params });
  }

  obtenerPorId(id: number): Observable<ComentarioDto> {
    return this.http.get<ComentarioDto>(`${this.baseUrl}/${id}`);
  }

  listarPorHallazgo(hallazgoId: number): Observable<ComentarioDto[]> {
    return this.http.get<ComentarioDto[]>(`${this.baseUrl}/hallazgo/${hallazgoId}`);
  }

  crear(dto: ComentarioDto): Observable<ComentarioDto> {
    return this.http.post<ComentarioDto>(this.baseUrl, dto);
  }
}
