import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'empresas' },
  {
    path: 'empresas',
    title: 'Empresas · Sistema de Facturación',
    loadComponent: () => import('./empresas/empresas').then((m) => m.Empresas),
  },
];
