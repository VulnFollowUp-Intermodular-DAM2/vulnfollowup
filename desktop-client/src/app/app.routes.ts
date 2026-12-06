import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./pages/login/login.page').then((m) => m.LoginPage)
  },
  {
    path: 'activos',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/activos/activos.page').then((m) => m.ActivosPage)
  },
  {
    path: '',
    redirectTo: 'activos',
    pathMatch: 'full'
  },
  {
    path: '**',
    redirectTo: 'activos'
  }
];
