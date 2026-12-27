import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { TipoComprobante } from '../honorarios/honorarios-api';

/** Comprobante mensual que falta generar. Los importes son texto para no perder decimales. */
export interface Pendiente {
  empresaId: number;
  empresa: string;
  servicioId: number;
  servicio: string;
  proximoAjuste: string | null;
  tipo: TipoComprobante;
  periodo: string;
  /** Neto de la factura o total del recibo. Falta si no hay honorario para ese mes. */
  monto: string | null;
  totalConIva: string | null;
  /** El primer mes facturable puede haber sido incompleto. */
  montoEditable: boolean;
  fechaPropuesta: string;
  plazoVencido: boolean;
  /** Hay que decidir si se mantiene el honorario. */
  ajustePendiente: boolean;
}

export interface Pedido {
  servicioId: number;
  tipo: TipoComprobante;
  periodo: string;
  fechaEmision: string;
  monto: string | null;
  mantenerHonorario: boolean;
}

/** Factura o recibo ya generado. Los importes son texto para no perder decimales. */
export interface Comprobante {
  /** Falta en el de un trabajo eventual que todavía no se generó. */
  id: number | null;
  empresaId: number;
  empresa: string;
  cuit: string | null;
  servicioId: number;
  servicio: string;
  tipo: TipoComprobante;
  /** Falta en los trabajos eventuales. */
  periodo: string | null;
  nro: string | null;
  fechaEmision: string;
  descripcion: string | null;
  montoSinIva: string | null;
  montoTotal: string | null;
  /** Ya estuvo completo alguna vez, así que corregir su emisión cambia el vencimiento. */
  sumaDeuda: boolean;
  /** Vacío si está completo. */
  faltantes: string[];
}

/** Sin total, el de una factura se calcula con el IVA. */
export type DatosDeComprobante = Pick<
  Comprobante,
  'nro' | 'fechaEmision' | 'descripcion' | 'montoSinIva' | 'montoTotal'
>;

function url({ empresaId, servicioId, id }: Comprobante): string {
  const delServicio = `/api/empresas/${empresaId}/servicios/${servicioId}/comprobantes`;
  return id === null ? delServicio : `${delServicio}/${id}`;
}

@Service()
export class ComprobantesApi {
  private readonly http = inject(HttpClient);

  /** Se llama al crear el componente, que es dueño del listado. */
  pendientes(): HttpResourceRef<Pendiente[] | undefined> {
    return httpResource<Pendiente[]>(() => '/api/comprobantes/pendientes');
  }

  /** Se llama al crear el componente, que es dueño del listado. */
  comprobantes(): HttpResourceRef<Comprobante[] | undefined> {
    return httpResource<Comprobante[]>(() => '/api/comprobantes');
  }

  /** Completa o corrige el comprobante o, si no tiene id, lo genera con el tipo indicado. */
  guardar(
    comprobante: Comprobante,
    tipo: TipoComprobante,
    datos: DatosDeComprobante,
  ): Promise<Comprobante> {
    return firstValueFrom(
      comprobante.id === null
        ? this.http.post<Comprobante>(url(comprobante), datos, { params: { tipo } })
        : this.http.put<Comprobante>(url(comprobante), datos),
    );
  }

  async eliminar(comprobante: Comprobante): Promise<void> {
    await firstValueFrom(this.http.delete(url(comprobante)));
  }

  /** Genera todos o, si alguno no se puede, ninguno. */
  async generar(pedidos: Pedido[]): Promise<void> {
    await firstValueFrom(this.http.post('/api/comprobantes', pedidos));
  }
}
