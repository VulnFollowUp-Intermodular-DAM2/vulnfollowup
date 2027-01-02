import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/login/login.page').then((m) => m.LoginPage)
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./layout/main-layout.component').then((m) => m.MainLayoutComponent),
    children: [
      {
        path: 'inicio',
        loadComponent: () => import('./pages/inicio/inicio.page').then((m) => m.InicioPage)
      },
      {
        path: 'activos',
        loadComponent: () => import('./pages/activos/activos.page').then((m) => m.ActivosPage)
      },
      {
        path: 'importaciones',
        canActivate: [roleGuard(['ADMIN'])],
        loadComponent: () =>
          import('./pages/importaciones/importaciones.page').then((m) => m.ImportacionesPage)
      },
      {
        path: '',
        redirectTo: 'inicio',
        pathMatch: 'full'
      }
    ]
  },
  {
    path: '**',
    redirectTo: 'inicio'
  }
];
