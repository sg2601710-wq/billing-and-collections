import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'empresas' },
  {
    path: 'empresas',
    title: 'Empresas · Sistema de Facturación',
    loadComponent: () => import('./empresas/empresas').then((m) => m.Empresas),
  },
  {
    path: 'empresas/:empresaId/servicios',
    title: 'Servicios · Sistema de Facturación',
    loadComponent: () => import('./servicios/servicios').then((m) => m.Servicios),
  },
  {
    path: 'empresas/:empresaId/servicios/:servicioId/honorarios',
    title: 'Honorarios · Sistema de Facturación',
    loadComponent: () => import('./honorarios/honorarios').then((m) => m.Honorarios),
  },
  {
    path: 'empresas/:empresaId/servicios/:servicioId/descripciones-y-ordenes',
    title: 'Descripciones y órdenes · Sistema de Facturación',
    loadComponent: () =>
      import('./descripciones/descripciones-y-ordenes').then((m) => m.DescripcionesYOrdenes),
  },
];
