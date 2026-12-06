import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthService } from '../services/auth.service';

/**
 * Interceptor HTTP funcional que adjunta la cabecera Authorization a todas las llamadas
 * dirigidas al backend (excepto /auth/login y /health) y gestiona expiraciones 401.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);

  const esPeticionApi = req.url.startsWith(environment.apiUrl);
  const esEndpointPublico =
    req.url.includes('/auth/login') || req.url.endsWith('/health');

  let requestFinal = req;
  if (esPeticionApi && !esEndpointPublico) {
    const authHeader = authService.getAuthorizationHeader();
    if (authHeader) {
      requestFinal = req.clone({
        setHeaders: {
          Authorization: authHeader
        }
      });
    }
  }

  return next(requestFinal).pipe(
    catchError((error: unknown) => {
      if (
        error instanceof HttpErrorResponse &&
        error.status === 401 &&
        !esEndpointPublico
      ) {
        authService.logout(true);
      }
      return throwError(() => error);
    })
  );
};
