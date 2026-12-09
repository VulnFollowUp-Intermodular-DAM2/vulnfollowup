import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { ProveedorDto } from '../models';

/**
 * Servicio HTTP para proveedores TIC (/api/v1/proveedores).
 */
@Injectable({ providedIn: 'root' })
export class ProveedoresService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/proveedores`;

  listar(): Observable<ProveedorDto[]> {
    return this.http.get<ProveedorDto[]>(this.baseUrl);
  }

  obtenerPorId(id: number): Observable<ProveedorDto> {
    return this.http.get<ProveedorDto>(`${this.baseUrl}/${id}`);
  }

  crear(dto: ProveedorDto): Observable<ProveedorDto> {
    return this.http.post<ProveedorDto>(this.baseUrl, dto);
  }

  actualizar(id: number, dto: ProveedorDto): Observable<ProveedorDto> {
    return this.http.put<ProveedorDto>(`${this.baseUrl}/${id}`, dto);
  }

  desactivar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
