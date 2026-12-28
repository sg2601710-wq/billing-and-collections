import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface Vigencia {
  tipoComprobante: 'FACTURA' | 'RECIBO' | null;
  /** Mes con formato 2026-05. */
  periodoDesde: string | null;
  periodoHasta: string | null;
}

export interface DatosDeServicio {
  nombre: string;
  esEventual: boolean;
  vigencias: Vigencia[];
}

export interface Descripcion {
  texto: string;
  periodoDesde: string;
  vigente: boolean;
}

export interface OrdenDeCompra {
  numero: string;
  periodoDesde: string;
  periodoHasta: string | null;
  vigente: boolean;
}

export interface Servicio extends DatosDeServicio {
  id: number;
  descripciones: Descripcion[];
  ordenesDeCompra: OrdenDeCompra[];
  /** Descripción completa con que saldría cada comprobante de este mes. */
  ejemplos: { tipoComprobante: 'FACTURA' | 'RECIBO'; descripcion: string }[];
  /** Cada trabajo eventual lleva un solo comprobante. */
  tieneComprobanteEventual: boolean;
  /** Generados para un mes posterior al último que se factura. */
  comprobantesPosteriores: {
    tipo: 'FACTURA' | 'RECIBO';
    nro: string | null;
    periodo: string;
  }[];
}

export function urlDeServicios(empresaId: string): string {
  return `/api/empresas/${empresaId}/servicios`;
}

@Service()
export class ServiciosApi {
  private readonly http = inject(HttpClient);

  /** Se llama al crear el componente, que es dueño del listado. */
  listar(empresaId: () => string): HttpResourceRef<Servicio[] | undefined> {
    return httpResource<Servicio[]>(() => urlDeServicios(empresaId()));
  }

  /** Se llama al crear el componente, que es dueño del servicio. */
  consultar(url: () => string): HttpResourceRef<Servicio | undefined> {
    return httpResource<Servicio>(() => url());
  }

  /** Registra el servicio, o lo modifica si se indica su id. */
  guardar(empresaId: string, id: number | undefined, datos: DatosDeServicio): Promise<Servicio> {
    return firstValueFrom(
      id === undefined
        ? this.http.post<Servicio>(urlDeServicios(empresaId), datos)
        : this.http.put<Servicio>(`${urlDeServicios(empresaId)}/${id}`, datos),
    );
  }

  async eliminar(empresaId: string, id: number): Promise<void> {
    await firstValueFrom(this.http.delete(`${urlDeServicios(empresaId)}/${id}`));
  }
}
