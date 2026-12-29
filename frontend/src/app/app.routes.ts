import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Inicio · Sistema de Facturación',
    loadComponent: () => import('./inicio/inicio').then((m) => m.Inicio),
  },
  {
    path: 'deuda',
    title: 'Deuda · Sistema de Facturación',
    loadComponent: () => import('./deuda/consulta-de-deuda').then((m) => m.ConsultaDeDeuda),
  },
  {
    path: 'comprobantes/generar',
    title: 'Generar comprobantes · Sistema de Facturación',
    loadComponent: () =>
      import('./comprobantes/generar-comprobantes').then((m) => m.GenerarComprobantes),
  },
  {
    path: 'comprobantes/enviar',
    title: 'Enviar varios PDF · Sistema de Facturación',
    loadComponent: () => import('./comprobantes/enviar-pdf').then((m) => m.EnviarPdf),
  },
  {
    path: 'comprobantes/cargar-pdf',
    title: 'Cargar varios PDF · Sistema de Facturación',
    loadComponent: () => import('./comprobantes/cargar-pdf').then((m) => m.CargarPdf),
  },
  {
    path: 'comprobantes',
    title: 'Comprobantes · Sistema de Facturación',
    loadComponent: () => import('./comprobantes/comprobantes').then((m) => m.Comprobantes),
  },
  {
    path: 'empresas',
    title: 'Empresas · Sistema de Facturación',
    loadComponent: () => import('./empresas/empresas').then((m) => m.Empresas),
  },
  {
    path: 'empresas/:empresaId/comprobantes/:comprobanteId',
    title: 'Detalle del comprobante · Sistema de Facturación',
    loadComponent: () => import('./cobros/detalle').then((m) => m.DetalleDeComprobante),
  },
  {
    path: 'pagos',
    title: 'Pagos · Sistema de Facturación',
    loadComponent: () => import('./cobros/pagos').then((m) => m.Pagos),
  },
  {
    path: 'diferencias',
    title: 'Diferencias de honorarios · Sistema de Facturación',
    loadComponent: () => import('./comprobantes/diferencias').then((m) => m.Diferencias),
  },
  {
    path: 'pagos/:pagoId',
    title: 'Pago · Sistema de Facturación',
    loadComponent: () => import('./cobros/pago').then((m) => m.DetalleDePago),
  },
  {
    path: 'cheques',
    title: 'Cheques · Sistema de Facturación',
    loadComponent: () => import('./cobros/cheques').then((m) => m.Cheques),
  },
  {
    path: 'bancos',
    title: 'Bancos · Sistema de Facturación',
    loadComponent: () => import('./bancos/bancos').then((m) => m.Bancos),
  },
  {
    path: 'reportes',
    title: 'Reportes · Sistema de Facturación',
    loadComponent: () => import('./reportes/reportes').then((m) => m.Reportes),
  },
  {
    path: 'cuenta-de-correo',
    title: 'Cuenta de correo · Sistema de Facturación',
    loadComponent: () => import('./correo/cuenta-de-correo').then((m) => m.CuentaDeCorreo),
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
