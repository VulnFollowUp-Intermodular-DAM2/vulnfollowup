import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ContratoRequestDto, ContratoResponseDto } from '../models';

/**
 * Servicio HTTP para contratos SLA y alertas de vigencia DORA (/api/v1/contratos).
 */
@Injectable({ providedIn: 'root' })
export class ContratosService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/contratos`;

  listar(proveedorId?: number): Observable<ContratoResponseDto[]> {
    let params = new HttpParams();
    if (proveedorId != null) {
      params = params.set('proveedorId', String(proveedorId));
    }
    return this.http.get<ContratoResponseDto[]>(this.baseUrl, { params });
  }

  obtenerPorId(id: number): Observable<ContratoResponseDto> {
    return this.http.get<ContratoResponseDto>(`${this.baseUrl}/${id}`);
  }

  listarPorProveedor(proveedorId: number): Observable<ContratoResponseDto[]> {
    return this.http.get<ContratoResponseDto[]>(`${this.baseUrl}/proveedor/${proveedorId}`);
  }

  obtenerAlertasDora(dias = 30, fechaCorte?: string): Observable<ContratoResponseDto[]> {
    let params = new HttpParams().set('dias', String(dias));
    if (fechaCorte) {
      params = params.set('fechaCorte', fechaCorte);
    }
    return this.http.get<ContratoResponseDto[]>(`${this.baseUrl}/alertas-dora`, { params });
  }

  crear(dto: ContratoRequestDto): Observable<ContratoResponseDto> {
    return this.http.post<ContratoResponseDto>(this.baseUrl, dto);
  }

  actualizar(id: number, dto: ContratoRequestDto): Observable<ContratoResponseDto> {
    return this.http.put<ContratoResponseDto>(`${this.baseUrl}/${id}`, dto);
  }

  desactivar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
