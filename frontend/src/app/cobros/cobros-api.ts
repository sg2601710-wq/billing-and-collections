import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service, Signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Comprobante } from '../comprobantes/comprobantes-api';

export type Medio = 'efectivo' | 'transferencia' | 'cheque';

export interface DatosDeRetencion {
  nroCertificado: string;
  importe: string;
  /** Registrarla aunque parezca repetida o supere el saldo. */
  confirmada: boolean;
}

/** Los comprobantes se indican por su id. */
export interface Reparto {
  aplicaciones: Record<number, string>;
  retenciones: Record<number, DatosDeRetencion>;
  /** Descartar lo que sobra, en lugar de dejarlo como anticipo. */
  descartar: boolean;
}

/** Los importes son texto para no perder decimales. */
export interface DatosDeCobro {
  fecha: string;
  monto: string;
  reparto: Reparto;
}

export interface DatosDeTransferencia extends DatosDeCobro {
  nroOperacion: string;
  bancoOrigenId: string;
  bancoDestinoId: string;
  tipoCuenta: string;
}

/** La fecha es la de cobro del cheque. */
export interface DatosDeCheque extends DatosDeCobro {
  nroCheque: string;
  cuitEmisor: string;
  bancoOrigenId: string;
}

export type EstadoCheque = 'PENDIENTE_DE_LIQUIDACION' | 'DEPOSITADO' | 'ENTREGADO' | 'RECHAZADO';

export const ESTADOS_DE_CHEQUE: Record<EstadoCheque, string> = {
  PENDIENTE_DE_LIQUIDACION: 'Pendiente de liquidación',
  DEPOSITADO: 'Depositado',
  ENTREGADO: 'Entregado',
  RECHAZADO: 'Rechazado',
};

export interface Cheque {
  id: number;
  empresa: string;
  nroCheque: string;
  banco: string;
  cuitEmisor: string;
  monto: string;
  fechaDeCobro: string;
  estado: EstadoCheque;
  bancoDestino: string | null;
  destinatario: string | null;
  motivoEntrega: string | null;
  fechaRechazo: string | null;
  /** Sigue pendiente a los 20 días de su fecha de cobro. */
  demorado: boolean;
  /** El comprobante, por ejemplo, es «la factura 6261». */
  aplicaciones: { comprobante: string; importe: string }[];
}

/** Una transferencia, un cheque o, sin pago, el saldo en efectivo de una empresa. */
export interface Origen {
  pagoId: number | null;
  empresaId: number;
}

export interface Anticipo {
  origen: Origen;
  empresa: string;
  medio: string;
  /** Falta en el saldo en efectivo, que junta varios cobros. */
  fecha: string | null;
  disponible: string;
}

/** Lo que un pago cubre de un comprobante. */
export interface Aplicacion {
  origen: Origen;
  empresa: string;
  medio: string;
  fechaDelPago: string | null;
  recibido: string | null;
  fecha: string;
  /** Desde cuándo reduce la deuda. */
  desde: string;
  importe: string;
  esAnticipo: boolean;
  vigente: boolean;
  /** Los cobros que formaban el saldo en efectivo. */
  aportes: { pagoId: number; fecha: string; recibido: string; aporte: string; aplicado: string }[];
}

export interface Retencion {
  nroCertificado: string | null;
  importe: string;
  fecha: string;
}

export interface Detalle {
  comprobante: Comprobante;
  cobrado: string;
  retenido: string;
  excedenteDeRetenciones: string | null;
  diferenciaAceptada: string;
  admiteAceptarDiferencia: boolean;
  aplicaciones: Aplicacion[];
  retenciones: Retencion[];
}

/** Los datos de cada medio de pago faltan en los demás. */
export interface Pago {
  id: number;
  empresaId: number;
  empresa: string;
  /** Por ejemplo, «Transferencia 9001». */
  medio: string;
  tipo: Medio;
  fecha: string;
  monto: string;
  disponible: string;
  descartado: string;
  /** Falso si está rechazado o cancelado. */
  vigente: boolean;
  nroOperacion: string | null;
  bancoOrigen: string | null;
  bancoDestino: string | null;
  tipoCuenta: string | null;
  fechaCancelacion: string | null;
  nroCheque: string | null;
  cuitEmisor: string | null;
  estadoCheque: EstadoCheque | null;
  /** Si se corrigió la fecha del pago, es la corregida. */
  fechaRegistro: string;
  /** El comprobante, por ejemplo, es «la factura 6261». */
  aplicaciones: {
    comprobante: string;
    empresa: string;
    fecha: string;
    importe: string;
    esAnticipo: boolean;
  }[];
}

/** Según el medio de pago, algunos datos no se usan. */
export interface DatosDePago {
  fecha: string;
  monto: string;
  /** Lo que sigue cubriendo de cada comprobante, en el orden en que vinieron. */
  aplicaciones: string[];
  nroOperacion: string;
  bancoOrigenId: string;
  bancoDestinoId: string;
  tipoCuenta: string | null;
  nroCheque: string;
  cuitEmisor: string;
  /** Guardar aunque la fecha sea anterior a la emisión de un comprobante. */
  confirmada: boolean;
}

/** Pago con algo sin aplicar o descartado. */
export interface Excedente {
  pagoId: number;
  medio: string;
  fecha: string;
  recibido: string;
  disponible: string;
  descartado: string;
}

/** Comprobante que se puede cobrar, con lo que se propone aplicarle. */
export interface Propuesta {
  comprobante: Comprobante;
  importe: string;
}

function urlDe(empresaId: number | string, id: number | string): string {
  return `/api/empresas/${empresaId}/comprobantes/${id}`;
}

function url({ empresaId, id }: Comprobante): string {
  return urlDe(empresaId, id!);
}

@Service()
export class CobrosApi {
  private readonly http = inject(HttpClient);

  /** Devuelve todos los que se pueden cobrar. El elegido se cubre antes que los demás. */
  proponer(empresaId: number, monto: string, elegido: number | null): Promise<Propuesta[]> {
    return firstValueFrom(
      this.http.get<Propuesta[]>(`/api/empresas/${empresaId}/cobros/propuesta`, {
        params: { monto, ...(elegido !== null && { elegido }) },
      }),
    );
  }

  async registrar(
    empresaId: number,
    medio: Medio,
    datos: DatosDeCobro | DatosDeTransferencia | DatosDeCheque,
  ): Promise<void> {
    await firstValueFrom(this.http.post(`/api/empresas/${empresaId}/cobros/${medio}`, datos));
  }

  /** Se llama al crear el componente, que es dueño del listado. */
  cheques(): HttpResourceRef<Cheque[] | undefined> {
    return httpResource<Cheque[]>(() => '/api/cheques');
  }

  async depositar(id: number, bancoId: string): Promise<void> {
    await firstValueFrom(
      this.http.put(`/api/cheques/${id}/deposito`, null, { params: { bancoId } }),
    );
  }

  async entregar(id: number, destinatario: string, motivo: string): Promise<void> {
    await firstValueFrom(this.http.put(`/api/cheques/${id}/entrega`, { destinatario, motivo }));
  }

  /** Deshace la entrega o el depósito. */
  async volverAPendiente(id: number): Promise<void> {
    await firstValueFrom(this.http.delete(`/api/cheques/${id}/destino`));
  }

  async rechazar(id: number): Promise<void> {
    await firstValueFrom(this.http.put(`/api/cheques/${id}/rechazo`, null));
  }

  async devolver(id: number, destinatario: string): Promise<void> {
    await firstValueFrom(this.http.put(`/api/cheques/${id}/devolucion`, { destinatario }));
  }

  /** Cómo quedaría el cheque sin el rechazo. */
  proponerSinRechazo(id: number): Promise<Cheque> {
    return firstValueFrom(this.http.get<Cheque>(`/api/cheques/${id}/sin-rechazo`));
  }

  async quitarRechazo(id: number): Promise<void> {
    await firstValueFrom(this.http.delete(`/api/cheques/${id}/rechazo`));
  }

  /** Se llama al crear el componente. */
  detalle(empresaId: Signal<string>, id: Signal<string>): HttpResourceRef<Detalle | undefined> {
    return httpResource<Detalle>(() => urlDe(empresaId(), id()));
  }

  /** Se llama al crear el componente. Sin empresa no consulta. */
  excedentes(empresaId: Signal<string>): HttpResourceRef<Excedente[] | undefined> {
    return httpResource<Excedente[]>(() =>
      empresaId() ? `/api/empresas/${empresaId()}/excedentes` : undefined,
    );
  }

  /** Reemplaza lo descartado del pago. Con cero vuelve a quedar como anticipo. */
  async descartar(pagoId: number, importe: string): Promise<void> {
    await firstValueFrom(
      this.http.put(`/api/pagos/${pagoId}/descarte`, null, { params: { importe } }),
    );
  }

  anticipos(comprobante: Comprobante): Promise<Anticipo[]> {
    return firstValueFrom(this.http.get<Anticipo[]>(`${url(comprobante)}/anticipos`));
  }

  /** Si juntos superan la deuda no aplica nada y devuelve los importes reducidos. */
  async aplicarAnticipos(
    comprobante: Comprobante,
    usos: { origen: Origen; importe: string }[],
  ): Promise<string[] | null> {
    const { reducidos } = await firstValueFrom(
      this.http.post<{ reducidos: string[] | null }>(`${url(comprobante)}/anticipos`, usos),
    );
    return reducidos;
  }

  /** Con importe cero la deshace. */
  async corregirAplicacion(
    comprobante: Comprobante,
    { origen, desde, esAnticipo }: Aplicacion,
    importe: string,
  ): Promise<void> {
    await firstValueFrom(
      this.http.put(`${url(comprobante)}/aplicaciones`, { origen, desde, esAnticipo, importe }),
    );
  }

  async registrarRetencion(comprobante: Comprobante, datos: DatosDeRetencion): Promise<void> {
    await firstValueFrom(this.http.post(`${url(comprobante)}/retenciones`, datos));
  }

  /** El índice es su lugar en la lista. */
  async corregirRetencion(
    comprobante: Comprobante,
    indice: number,
    { importe: original }: Retencion,
    datos: DatosDeRetencion,
  ): Promise<void> {
    await firstValueFrom(
      this.http.put(`${url(comprobante)}/retenciones/${indice}`, datos, { params: { original } }),
    );
  }

  async eliminarRetencion(
    comprobante: Comprobante,
    indice: number,
    { importe: original }: Retencion,
  ): Promise<void> {
    await firstValueFrom(
      this.http.delete(`${url(comprobante)}/retenciones/${indice}`, { params: { original } }),
    );
  }

  /** Pasa toda la retención o una parte a otro comprobante. */
  async trasladarRetencion(
    comprobante: Comprobante,
    indice: number,
    { importe: original }: Retencion,
    destino: { tipo: string; nro: string; importe: string; confirmada: boolean },
  ): Promise<void> {
    await firstValueFrom(
      this.http.post(`${url(comprobante)}/retenciones/${indice}/traslado`, destino, {
        params: { original },
      }),
    );
  }

  /** Da por pagado el faltante, o lo vuelve a dejar pendiente. */
  async aceptarDiferencia(comprobante: Comprobante, aceptar: boolean): Promise<void> {
    const direccion = `${url(comprobante)}/diferencia-aceptada`;
    await firstValueFrom(aceptar ? this.http.put(direccion, null) : this.http.delete(direccion));
  }

  /** Pasa lo aplicado, o una parte, a otro comprobante de la empresa o de otra con el mismo CUIT. */
  async trasladarAplicacion(
    comprobante: Comprobante,
    { origen, desde, esAnticipo }: Aplicacion,
    destino: { tipo: string; nro: string; importe: string },
  ): Promise<void> {
    const { tipo, nro, importe } = destino;
    await firstValueFrom(
      this.http.post(`${url(comprobante)}/aplicaciones/traslado`, {
        origen,
        desde,
        esAnticipo,
        tipo,
        nro,
        importe,
      }),
    );
  }

  /** Se llama al crear el componente. */
  pago(id: Signal<string>): HttpResourceRef<Pago | undefined> {
    return httpResource<Pago>(() => `/api/pagos/${id()}`);
  }

  /** Se llama al crear el componente, que es dueño del listado. */
  pagos(): HttpResourceRef<Pago[] | undefined> {
    return httpResource<Pago[]>(() => '/api/pagos');
  }

  async corregirPago(id: number, datos: DatosDePago): Promise<void> {
    await firstValueFrom(this.http.put(`/api/pagos/${id}`, datos));
  }

  async eliminarPago(id: number): Promise<void> {
    await firstValueFrom(this.http.delete(`/api/pagos/${id}`));
  }

  /** Marca que el banco revirtió la transferencia, o quita esa marca. */
  async cancelarTransferencia(id: number, cancelar: boolean): Promise<void> {
    const direccion = `/api/pagos/${id}/cancelacion`;
    await firstValueFrom(cancelar ? this.http.put(direccion, null) : this.http.delete(direccion));
  }
}
