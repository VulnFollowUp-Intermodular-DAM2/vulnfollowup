import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ActivoDto, Criticidad } from '../models';

/**
 * Servicio HTTP para el inventario de activos (/api/v1/activos).
 */
@Injectable({ providedIn: 'root' })
export class ActivosService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/activos`;

  listar(criticidad?: Criticidad | string): Observable<ActivoDto[]> {
    let params = new HttpParams();
    if (criticidad && criticidad !== 'TODAS') {
      params = params.set('criticidad', criticidad);
    }
    return this.http.get<ActivoDto[]>(this.baseUrl, { params });
  }

  obtenerPorId(id: number): Observable<ActivoDto> {
    return this.http.get<ActivoDto>(`${this.baseUrl}/${id}`);
  }

  crear(dto: ActivoDto): Observable<ActivoDto> {
    return this.http.post<ActivoDto>(this.baseUrl, dto);
  }

  actualizar(id: number, dto: ActivoDto): Observable<ActivoDto> {
    return this.http.put<ActivoDto>(`${this.baseUrl}/${id}`, dto);
  }

  desactivar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
