import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { VulnerabilidadDto } from '../models';

/**
 * Servicio HTTP para el catálogo de vulnerabilidades CVSS (/api/v1/vulnerabilidades).
 */
@Injectable({ providedIn: 'root' })
export class VulnerabilidadesService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/vulnerabilidades`;

  listar(): Observable<VulnerabilidadDto[]> {
    return this.http.get<VulnerabilidadDto[]>(this.baseUrl);
  }

  obtenerPorId(id: number): Observable<VulnerabilidadDto> {
    return this.http.get<VulnerabilidadDto>(`${this.baseUrl}/${id}`);
  }

  crear(dto: VulnerabilidadDto): Observable<VulnerabilidadDto> {
    return this.http.post<VulnerabilidadDto>(this.baseUrl, dto);
  }
}
