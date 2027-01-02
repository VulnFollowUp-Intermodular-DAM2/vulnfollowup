import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { RolUsuario } from '../../models/usuario.model';
import { AuthService } from '../services/auth.service';
import { NotificacionService } from '../utils/notificacion.service';

/**
 * Guarda de ruta que impide el acceso a vistas privadas si no existe sesión activa.
 */
export const authGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (authService.isAuthenticated()) {
    return true;
  }

  return router.createUrlTree(['/login']);
};

/**
 * Guarda para rutas públicas de acceso (/login): evita mostrar el login si la sesión ya está activa.
 */
export const guestGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (!authService.isAuthenticated()) {
    return true;
  }

  return router.createUrlTree(['/inicio']);
};

/**
 * Fábrica de guarda por rol RBAC (ADR-002) para restringir rutas según perfil (ADMIN, ANALYST, VIEWER).
 * Nota: la validación definitiva de seguridad reside siempre en el backend Java.
 */
export function roleGuard(rolesPermitidos: RolUsuario[]): CanActivateFn {
  return () => {
    const authService = inject(AuthService);
    const router = inject(Router);
    const notificacion = inject(NotificacionService);

    if (!authService.isAuthenticated()) {
      return router.createUrlTree(['/login']);
    }

    if (authService.hasRole(...rolesPermitidos)) {
      return true;
    }

    void notificacion.aviso('Acceso restringido');
    return router.createUrlTree(['/inicio']);
  };
}
