import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type TipoComprobante = 'FACTURA' | 'RECIBO';

/** Los importes y porcentajes son texto para no perder decimales. */
export interface Honorario {
  fechaDesde: string;
  anterior: string | null;
  monto: string;
  porcentaje: string | null;
  fechaRegistro: string;
  vigente: boolean;
}

export interface HistorialDeHonorarios {
  servicio: string;
  esEventual: boolean;
  proximoAjuste: string | null;
  /** Uno por cada tipo de comprobante que lleva el servicio. */
  historiales: { tipoComprobante: TipoComprobante; honorarios: Honorario[] }[];
}

/** Lleva el monto o el porcentaje, no los dos. */
export interface DatosDeHonorario {
  fechaDesde: string;
  monto: string | null;
  porcentaje: string | null;
  fechaRegistro: string;
}

export interface CambioDeHonorario {
  anterior: string | null;
  nuevo: string;
  reemplazados: { fechaDesde: string; monto: string }[];
  recalculados: { fechaDesde: string; anterior: string; nuevo: string }[];
}

export function delTipo(tipo: TipoComprobante): string {
  return tipo === 'FACTURA' ? 'de la factura' : 'del recibo';
}

/** Dirección de los honorarios de un servicio. */
export function urlDeHonorarios(empresaId: string, servicioId: string): string {
  return `/api/empresas/${empresaId}/servicios/${servicioId}/honorarios`;
}

/** Cada honorario se identifica por su mes, por ejemplo 2026-05, dentro de su tipo de comprobante. */
function mes(honorario: Honorario): string {
  return honorario.fechaDesde.slice(0, 7);
}

@Service()
export class HonorariosApi {
  private readonly http = inject(HttpClient);

  /** Se llama al crear el componente, que es dueño del historial. */
  consultar(url: () => string): HttpResourceRef<HistorialDeHonorarios | undefined> {
    return httpResource<HistorialDeHonorarios>(() => url());
  }

  /** Informa qué cambiaría, sin guardar. La dirección incluye el tipo, igual que en guardar y eliminar. */
  calcular(
    url: string,
    corregido: Honorario | undefined,
    datos: DatosDeHonorario,
  ): Promise<CambioDeHonorario> {
    return firstValueFrom(
      this.http.post<CambioDeHonorario>(`${url}/calculo`, datos, {
        params: corregido ? { corregido: mes(corregido) } : {},
      }),
    );
  }

  /** Devuelve cuántos comprobantes ya generados quedaron con otro importe. Una corrección no avisa. */
  async guardar(
    url: string,
    corregido: Honorario | undefined,
    datos: DatosDeHonorario,
  ): Promise<number> {
    if (corregido) {
      await firstValueFrom(this.http.put(`${url}/${mes(corregido)}`, datos));
      return 0;
    }
    return firstValueFrom(this.http.post<number>(url, datos));
  }

  async eliminar(url: string, honorario: Honorario): Promise<void> {
    await firstValueFrom(this.http.delete(`${url}/${mes(honorario)}`));
  }

  async definirProximoAjuste(url: string, fecha: string | null): Promise<void> {
    await firstValueFrom(this.http.put(`${url}/proximo-ajuste`, { fecha }));
  }
}
