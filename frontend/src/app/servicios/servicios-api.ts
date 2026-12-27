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

export interface Servicio extends DatosDeServicio {
  id: number;
}

function url(empresaId: string): string {
  return `/api/empresas/${empresaId}/servicios`;
}

@Service()
export class ServiciosApi {
  private readonly http = inject(HttpClient);

  /** Se llama al crear el componente, que es dueño del listado. */
  listar(empresaId: () => string): HttpResourceRef<Servicio[] | undefined> {
    return httpResource<Servicio[]>(() => url(empresaId()));
  }

  /** Registra el servicio, o lo modifica si se indica su id. */
  guardar(empresaId: string, id: number | undefined, datos: DatosDeServicio): Promise<Servicio> {
    return firstValueFrom(
      id === undefined
        ? this.http.post<Servicio>(url(empresaId), datos)
        : this.http.put<Servicio>(`${url(empresaId)}/${id}`, datos),
    );
  }

  async eliminar(empresaId: string, id: number): Promise<void> {
    await firstValueFrom(this.http.delete(`${url(empresaId)}/${id}`));
  }
}
