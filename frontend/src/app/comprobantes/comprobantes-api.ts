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

@Service()
export class ComprobantesApi {
  private readonly http = inject(HttpClient);

  /** Se llama al crear el componente, que es dueño del listado. */
  pendientes(): HttpResourceRef<Pendiente[] | undefined> {
    return httpResource<Pendiente[]>(() => '/api/comprobantes/pendientes');
  }

  /** Genera todos o, si alguno no se puede, ninguno. */
  async generar(pedidos: Pedido[]): Promise<void> {
    await firstValueFrom(this.http.post('/api/comprobantes', pedidos));
  }
}
