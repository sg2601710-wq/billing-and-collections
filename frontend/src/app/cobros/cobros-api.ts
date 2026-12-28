import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Comprobante } from '../comprobantes/comprobantes-api';

export type Medio = 'efectivo' | 'transferencia' | 'cheque';

/** Los importes son texto para no perder decimales. */
export interface DatosDeCobro {
  fecha: string;
  monto: string;
  /** Cuánto se aplica a cada comprobante, según su id. */
  aplicaciones: Record<number, string>;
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

/** Comprobante que se puede cobrar, con lo que se propone aplicarle. */
export interface Propuesta {
  comprobante: Comprobante;
  importe: string;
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
}
