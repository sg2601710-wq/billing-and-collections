/** Los importes se manejan como texto, porque un number de JavaScript perdería decimales. */

/** «107501.075» → «107.501,075», con dos decimales como mínimo si se piden. */
export function numero(valor: string, decimalesMinimos = 0): string {
  const [entero, decimales = ''] = valor.split('.');
  const conPuntos = entero.replace(/\B(?=(\d{3})+$)/g, '.');
  const completos = decimales.padEnd(decimalesMinimos, '0');
  return completos ? `${conPuntos},${completos}` : conPuntos;
}

/** Con espacio duro, para que el signo no quede en otro renglón. */
export function importe(valor: string): string {
  return valor.startsWith('-')
    ? `-$\u00a0${numero(valor.slice(1), 2)}`
    : `$\u00a0${numero(valor, 2)}`;
}

/** «107.501,075» → «107501.075». Null si no se entiende: «100.5» podría ser cien o mil. */
export function leerNumero(texto: string): string | null {
  const limpio = texto.trim();
  return /^(\d+|\d{1,3}(\.\d{3})+)(,\d+)?$/.test(limpio)
    ? limpio.replaceAll('.', '').replace(',', '.')
    : null;
}

/** Un importe de dinero escrito a mano, con hasta dos decimales. */
export function esImporteValido(texto: string): boolean {
  return /^\d+(\.\d{1,2})?$/.test(leerNumero(texto) ?? '');
}

/** «150.5» → 15050. Permite sumar sin perder decimales. Espera hasta dos decimales. */
export function aCentavos(valor: string): number {
  return Math.round(Number(valor) * 100);
}

/** 15050 → «150.50». */
export function deCentavos(centavos: number): string {
  return (centavos / 100).toFixed(2);
}

/** «2026-05-01» → «1 de mayo de 2026». */
export function fecha(iso: string): string {
  return new Date(`${iso}T00:00`).toLocaleDateString('es-AR', { dateStyle: 'long' });
}

/** «2026-05-01» → «01/05/2026». */
export function fechaCorta(iso: string): string {
  return iso.split('-').reverse().join('/');
}

/** «2026-05-01T09:30:15» → «01/05/2026 09:30». */
export function fechaYHora(iso: string): string {
  const [fecha, hora] = iso.split('T');
  return `${fechaCorta(fecha)} ${hora.slice(0, 5)}`;
}

/** «2026-05» → «mayo de 2026». */
export function mes(periodo: string): string {
  return new Date(`${periodo}-01T00:00`).toLocaleDateString('es-AR', {
    month: 'long',
    year: 'numeric',
  });
}

/** «De mayo de 2026 a julio de 2026», o «Desde mayo de 2026» si no tiene último mes. */
export function meses(desde: string, hasta: string | null): string {
  return hasta ? `De ${mes(desde)} a ${mes(hasta)}` : `Desde ${mes(desde)}`;
}

/** Fecha local de hoy, con formato 2026-05-01. */
export function hoy(): string {
  const ahora = new Date();
  const mes = String(ahora.getMonth() + 1).padStart(2, '0');
  return `${ahora.getFullYear()}-${mes}-${String(ahora.getDate()).padStart(2, '0')}`;
}

/** Para buscar sin distinguir tildes ni mayúsculas. */
export function sinTildes(texto: string): string {
  return texto.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
}
