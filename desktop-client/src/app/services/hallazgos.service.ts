import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { EstadoHallazgo, HallazgoRequestDto, HallazgoResponseDto } from '../models';

/**
 * Servicio HTTP para la gestión del ciclo de vida de hallazgos (/api/v1/hallazgos).
 */
@Injectable({ providedIn: 'root' })
export class HallazgosService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/hallazgos`;

  listar(estado?: EstadoHallazgo | string): Observable<HallazgoResponseDto[]> {
    let params = new HttpParams();
    if (estado) {
      params = params.set('estado', estado);
    }
    return this.http.get<HallazgoResponseDto[]>(this.baseUrl, { params });
  }

  obtenerPorId(id: number): Observable<HallazgoResponseDto> {
    return this.http.get<HallazgoResponseDto>(`${this.baseUrl}/${id}`);
  }

  listarPorActivo(activoId: number): Observable<HallazgoResponseDto[]> {
    return this.http.get<HallazgoResponseDto[]>(`${this.baseUrl}/activo/${activoId}`);
  }

  crear(dto: HallazgoRequestDto): Observable<HallazgoResponseDto> {
    return this.http.post<HallazgoResponseDto>(this.baseUrl, dto);
  }

  actualizarEstado(id: number, estado: EstadoHallazgo | string): Observable<HallazgoResponseDto> {
    return this.http.patch<HallazgoResponseDto>(`${this.baseUrl}/${id}/estado`, { estado });
  }

  asignarResponsable(id: number, asignadoA: number | null): Observable<HallazgoResponseDto> {
    return this.http.patch<HallazgoResponseDto>(`${this.baseUrl}/${id}/asignacion`, { asignadoA });
  }
}
