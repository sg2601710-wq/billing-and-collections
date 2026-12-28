import { HttpErrorResponse } from '@angular/common/http';

/** El backend explica los errores en «detail». Si no hay respuesta suya, es que no está disponible. */
export function mensajeDeError(error: unknown): string {
  const detalle = error instanceof HttpErrorResponse ? error.error?.detail : undefined;
  return (
    detalle ?? 'No se pudo conectar con el sistema. Comprobá que esté abierto y volvé a intentar.'
  );
}

/** El backend avisa de algo raro, pero la operación se puede confirmar igual. */
export function esConfirmable(error: unknown): boolean {
  return error instanceof HttpErrorResponse && error.status === 409;
}
