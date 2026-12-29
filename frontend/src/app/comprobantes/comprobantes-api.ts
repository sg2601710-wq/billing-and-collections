import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service, Signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { hoy } from '../formato';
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
  /** Con IVA en las facturas y redondeado a centavos. */
  total: string | null;
  /** El primer mes facturable puede haber sido incompleto. */
  montoEditable: boolean;
  fechaPropuesta: string;
  plazoVencido: boolean;
  /** Hay que decidir si se mantiene el honorario. */
  ajustePendiente: boolean;
  /** Se quitó el recordatorio de ese mes del servicio. */
  sinRecordatorio: boolean;
}

/** Trabajo eventual registrado que todavía no tiene comprobante. */
export interface Trabajo {
  empresaId: number;
  empresa: string;
  cuit: string | null;
  servicioId: number;
  servicio: string;
  /** La empresa es eventual. */
  soloFactura: boolean;
}

export interface Pedido {
  servicioId: number;
  tipo: TipoComprobante;
  periodo: string;
  fechaEmision: string;
  monto: string | null;
  mantenerHonorario: boolean;
}

export type EstadoComprobante = 'PENDIENTE' | 'VENCIDO' | 'PAGADO';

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
  /** Nota interna. */
  observacion: string | null;
  /** Ya estuvo completo alguna vez, así que corregir su emisión cambia el vencimiento. */
  sumaDeuda: boolean;
  /** Vacío si está completo. */
  faltantes: string[];
  /** Falta si todavía no suma deuda, igual que el estado. */
  saldo: string | null;
  estado: EstadoComprobante | null;
  /** Falta si todavía no suma deuda. */
  vencimiento: string | null;
  /** Falta si no está vencido. */
  diasVencido: number | null;
  /** La del pago que lo canceló. */
  fechaDePago: string | null;
  /** Lo cobrado por encima del total. Falta si no hay. */
  excedente: string | null;
  /** Lo que se le aplicó de cada pago y sus retenciones. */
  pagos: { medio: string; fecha: string; importe: string }[];
  /** Nombre del actual. Falta si no tiene. */
  pdf: string | null;
  /** El PDF ya se envió por correo, o se marcó como enviado por fuera. */
  enviado: boolean;
}

/** Lo que debe una empresa al cierre de un día. El anticipo no se descuenta del saldo. */
export interface Deuda {
  empresaId: number;
  empresa: string;
  cuit: string | null;
  saldo: string;
  vencido: string;
  anticipo: string;
  comprobantes: Comprobante[];
}

/** El que se propone para un trabajo eventual, todavía sin generar. */
export function comprobanteDelTrabajo({
  empresaId,
  empresa,
  cuit,
  servicioId,
  servicio,
}: Omit<Trabajo, 'soloFactura'>): Comprobante {
  return {
    empresaId,
    empresa,
    cuit,
    servicioId,
    servicio,
    id: null,
    tipo: 'FACTURA',
    periodo: null,
    nro: null,
    fechaEmision: hoy(),
    descripcion: servicio,
    montoSinIva: null,
    montoTotal: null,
    observacion: null,
    sumaDeuda: false,
    faltantes: [],
    saldo: null,
    estado: null,
    vencimiento: null,
    diasVencido: null,
    fechaDePago: null,
    excedente: null,
    pagos: [],
    pdf: null,
    enviado: false,
  };
}

/** Comprobante generado a un honorario que después cambió. */
export interface Diferencia {
  comprobante: Comprobante;
  /** El que rige en su mes, sin IVA en las facturas. */
  honorario: string;
  totalPropuesto: string;
  /** Lo que falta para llegar al honorario, sin IVA en las facturas. Es negativo si bajó. */
  importe: string;
  /** Falta en los recibos. */
  conIva: string | null;
  quitada: boolean;
}

export function sePuedeCobrar({ estado, faltantes }: Comprobante): boolean {
  return (estado === 'PENDIENTE' || estado === 'VENCIDO') && faltantes.length === 0;
}

/** Por ejemplo, «Factura 6261». */
export function titulo({ tipo, nro }: Pick<Comprobante, 'tipo' | 'nro'>): string {
  return `${tipo === 'FACTURA' ? 'Factura' : 'Recibo'} ${nro ?? 'sin número'}`;
}

/** Sin total, el de una factura se calcula con el IVA. */
export type DatosDeComprobante = Pick<
  Comprobante,
  'nro' | 'fechaEmision' | 'descripcion' | 'montoSinIva' | 'montoTotal' | 'observacion'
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
  trabajosSinComprobante(): HttpResourceRef<Trabajo[] | undefined> {
    return httpResource<Trabajo[]>(() => '/api/comprobantes/trabajos-sin-comprobante');
  }

  /** Se llama al crear el componente, que es dueño del listado. */
  comprobantes(): HttpResourceRef<Comprobante[] | undefined> {
    return httpResource<Comprobante[]>(() => '/api/comprobantes');
  }

  /** Se llama al crear el componente, que es dueño de la cuenta. */
  cantidadDeIncompletos(): HttpResourceRef<number | undefined> {
    return httpResource<number>(() => '/api/comprobantes/incompletos');
  }

  /** Se llama al crear el componente. Sin empresa o sin fecha no consulta. */
  deuda(empresaId: Signal<string>, cierre: Signal<string>): HttpResourceRef<Deuda | undefined> {
    return httpResource<Deuda>(() =>
      empresaId() && cierre()
        ? { url: `/api/empresas/${empresaId()}/deuda`, params: { cierre: cierre() } }
        : undefined,
    );
  }

  /** Las empresas con deuda vencida hoy, solo con los comprobantes vencidos. */
  vencidas(): HttpResourceRef<Deuda[] | undefined> {
    return httpResource<Deuda[]>(() => '/api/deudas-vencidas');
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

  /** Lo calcula el backend para no perder decimales. */
  totalConIva(neto: string): Promise<string> {
    return firstValueFrom(
      this.http.get('/api/comprobantes/total-con-iva', { params: { neto }, responseType: 'text' }),
    );
  }

  /** Un trabajo eventual pasa entero, así que no lleva servicio de destino. */
  async reasignar(
    { empresaId, id }: Comprobante,
    destino: { empresaId: number; servicioId: number | null; confirmada: boolean },
  ): Promise<void> {
    await firstValueFrom(
      this.http.put(`/api/empresas/${empresaId}/comprobantes/${id}/destino`, destino),
    );
  }

  /** Se llama al crear el componente, que es dueño del listado. */
  diferencias(): HttpResourceRef<Diferencia[] | undefined> {
    return httpResource<Diferencia[]>(() => '/api/diferencias-de-honorarios');
  }

  /** Lo quita del aviso de diferencias, o lo vuelve a incluir. */
  async avisarDiferencia({ empresaId, id }: Comprobante, avisar: boolean): Promise<void> {
    const url = `/api/empresas/${empresaId}/comprobantes/${id}/aviso-de-diferencia`;
    await firstValueFrom(avisar ? this.http.put(url, null) : this.http.delete(url));
  }

  async eliminar(comprobante: Comprobante): Promise<void> {
    await firstValueFrom(this.http.delete(url(comprobante)));
  }

  /** Genera los que se puedan y devuelve los demás, con el motivo. */
  generar(pedidos: Pedido[]): Promise<{ pedido: Pedido; motivo: string }[]> {
    return firstValueFrom(
      this.http.post<{ pedido: Pedido; motivo: string }[]>('/api/comprobantes', pedidos),
    );
  }

  /** Quita o restaura el recordatorio de todo el mes del servicio, tanto de la factura como del recibo. */
  async recordar({ servicioId, periodo }: Pendiente, recordar: boolean): Promise<void> {
    const url = `/api/comprobantes/pendientes/${servicioId}/${periodo}/recordatorio`;
    await firstValueFrom(recordar ? this.http.put(url, null) : this.http.delete(url));
  }
}
