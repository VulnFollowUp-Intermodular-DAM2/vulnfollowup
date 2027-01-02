import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { LoginRequestDto, RolUsuario, UsuarioResponseDto } from '../../models/usuario.model';

const STORAGE_USER_KEY = 'vfu_auth_user';
const STORAGE_AUTH_KEY = 'vfu_auth_header';

/**
 * Servicio central de autenticación y estado de sesión en Angular.
 * Se comunica con POST /api/v1/auth/login, almacena la sesión en sessionStorage
 * (efímera por pestaña) y expone signals reactivos para aplicar RBAC en la UI.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly _currentUser = signal<UsuarioResponseDto | null>(this.leerUsuarioGuardado());
  private readonly _authHeader = signal<string | null>(this.leerCabeceraGuardada());

  // Señales de solo lectura para componentes y guardas
  readonly currentUser = this._currentUser.asReadonly();
  readonly isAuthenticated = computed(() => this._currentUser() !== null && this._authHeader() !== null);
  readonly userRole = computed<string>(() => (this._currentUser()?.rol ?? '').toUpperCase());
  readonly isViewer = computed(() => this.userRole() === 'VIEWER');
  readonly isAnalyst = computed(() => this.userRole() === 'ANALYST');
  readonly isAdmin = computed(() => this.userRole() === 'ADMIN');
  readonly canWrite = computed(() => {
    const rol = this.userRole();
    return rol === 'ADMIN' || rol === 'ANALYST';
  });
  // Permisos granulares alineados con SecurityConfig (PR #12):
  // POST/DELETE de activos y POST de importaciones son exclusivos de ADMIN; PUT de activos permite ADMIN y ANALYST.
  readonly canManageActivos = computed(() => this.isAdmin());
  readonly canEditActivos = computed(() => this.canWrite());
  readonly canImportarLotes = computed(() => this.isAdmin());
  readonly canCrearVulnerabilidades = computed(() => this.isAdmin());
  readonly canManageSge = computed(() => this.isAdmin());
  readonly canSolicitarInformes = computed(() => this.canWrite());
  readonly canGestionarUsuarios = computed(() => this.isAdmin());

  /**
   * Envía credenciales al endpoint de login del backend y persiste la sesión al autenticar.
   */
  login(credenciales: LoginRequestDto): Observable<UsuarioResponseDto> {
    const emailLimpio = credenciales.email.trim();
    const authBasic = this.construirCabeceraBasic(emailLimpio, credenciales.password);

    return this.http
      .post<UsuarioResponseDto>(`${environment.apiUrl}/auth/login`, {
        email: emailLimpio,
        password: credenciales.password
      })
      .pipe(
        tap((usuario) => {
          this.guardarSesion(usuario, authBasic);
        })
      );
  }

  /**
   * Comprueba si el usuario autenticado posee alguno de los roles indicados.
   */
  hasRole(...rolesPermitidos: RolUsuario[]): boolean {
    const rolActual = this.userRole();
    return rolesPermitidos.some((rol) => rol.toUpperCase() === rolActual);
  }

  /**
   * Devuelve la cabecera Authorization (HTTP Basic) lista para el interceptor HTTP.
   */
  getAuthorizationHeader(): string | null {
    return this._authHeader();
  }

  /**
   * Cierra sesión limpiando señales y sessionStorage, redirigiendo opcionalmente a /login.
   */
  logout(redirigir = true): void {
    this._currentUser.set(null);
    this._authHeader.set(null);
    sessionStorage.removeItem(STORAGE_USER_KEY);
    sessionStorage.removeItem(STORAGE_AUTH_KEY);

    if (redirigir) {
      void this.router.navigate(['/login']);
    }
  }

  private guardarSesion(usuario: UsuarioResponseDto, authHeader: string): void {
    this._currentUser.set(usuario);
    this._authHeader.set(authHeader);
    sessionStorage.setItem(STORAGE_USER_KEY, JSON.stringify(usuario));
    sessionStorage.setItem(STORAGE_AUTH_KEY, authHeader);
  }

  private leerUsuarioGuardado(): UsuarioResponseDto | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_USER_KEY);
      return raw ? (JSON.parse(raw) as UsuarioResponseDto) : null;
    } catch {
      sessionStorage.removeItem(STORAGE_USER_KEY);
      return null;
    }
  }

  private leerCabeceraGuardada(): string | null {
    try {
      return sessionStorage.getItem(STORAGE_AUTH_KEY);
    } catch {
      return null;
    }
  }

  /**
   * Codifica email:password en Base64 soportando caracteres UTF-8 sin errores de btoa.
   */
  private construirCabeceraBasic(email: string, password: string): string {
    const bytes = new TextEncoder().encode(`${email}:${password}`);
    let binario = '';
    for (const byte of bytes) {
      binario += String.fromCharCode(byte);
    }
    return `Basic ${btoa(binario)}`;
  }
}
