import { HttpClient, httpResource, HttpResourceRef } from '@angular/common/http';
import { inject, Service, Signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { TipoComprobante } from '../honorarios/honorarios-api';
import { Comprobante } from './comprobantes-api';

export interface Destinatario {
  correo: string;
  /** Sigue entre los correos de la empresa. */
  contacto: boolean;
  /** Motivo del envío que falta resolver. */
  fallo: string | null;
  propuesto: boolean;
}

/** Un envío que salió bien, o una marca de que se hizo por fuera. */
export interface Realizado {
  fecha: string;
  /** Falta si se marcó por fuera sin una dirección. */
  correo: string | null;
  /** Falta si se marcó sin tener un PDF. */
  pdf: string | null;
  actual: boolean;
  externo: boolean;
  quitable: boolean;
}

export interface Envios {
  /** Nombre del actual. Falta si no tiene. */
  pdf: string | null;
  cargado: string | null;
  enviado: boolean;
  constanciaRecibida: boolean;
  destinatarios: Destinatario[];
  /** Del más reciente al más viejo. */
  historial: Realizado[];
}

/** Un comprobante completo y con PDF que todavía no se envió. */
export interface PorEnviar {
  empresaId: number;
  id: number;
  tipo: TipoComprobante;
  nro: string;
  empresa: string;
  servicio: string;
  fechaEmision: string;
  pdf: string;
  /** Vacío si la empresa no tiene correos o si hay que corregir uno que falló. */
  correos: string[];
  /** Motivo del último intento. */
  fallo: string | null;
}

/** Dónde se abre el PDF actual de un comprobante. */
export function urlDelPdf(empresaId: number | string, id: number | string): string {
  return `${url(empresaId, id)}/pdf`;
}

function url(empresaId: number | string, id: number | string): string {
  return `/api/empresas/${empresaId}/comprobantes/${id}`;
}

const CUENTA = '/api/cuenta-de-correo';

@Service()
export class EnviosApi {
  private readonly http = inject(HttpClient);

  /** Se llama al crear el componente. */
  envios(empresaId: Signal<number>, id: Signal<number>): HttpResourceRef<Envios | undefined> {
    return httpResource<Envios>(() => `${url(empresaId(), id())}/envios`);
  }

  /** Se llama al crear el componente. */
  porEnviar(): HttpResourceRef<PorEnviar[] | undefined> {
    return httpResource<PorEnviar[]>(() => '/api/comprobantes/por-enviar');
  }

  /** Se llama al crear el componente. La cuenta falta si no se configuró. */
  cuenta(): HttpResourceRef<{ cuenta: string | null } | undefined> {
    return httpResource<{ cuenta: string | null }>(() => CUENTA);
  }

  async configurarCuenta(cuenta: string, clave: string): Promise<void> {
    await firstValueFrom(this.http.put(CUENTA, { cuenta, clave }));
  }

  async desvincularCuenta(): Promise<void> {
    await firstValueFrom(this.http.delete(CUENTA));
  }

  /** Reconoce de qué comprobante es y se lo adjunta. */
  asociar(archivo: File): Promise<Pick<Comprobante, 'tipo' | 'nro' | 'empresa'>> {
    return firstValueFrom(
      this.http.post<Pick<Comprobante, 'tipo' | 'nro' | 'empresa'>>('/api/pdf', archivo, {
        params: { nombre: archivo.name },
        headers: { 'Content-Type': 'application/pdf' },
      }),
    );
  }

  async adjuntar(empresaId: number, id: number, archivo: File): Promise<void> {
    await firstValueFrom(
      this.http.put(urlDelPdf(empresaId, id), archivo, {
        params: { nombre: archivo.name },
        headers: { 'Content-Type': 'application/pdf' },
      }),
    );
  }

  /** Devuelve el motivo de cada dirección que falló. */
  enviar(empresaId: number, id: number, correos: string[]): Promise<Record<string, string>> {
    return firstValueFrom(
      this.http.post<Record<string, string>>(`${url(empresaId, id)}/envios`, { correos }),
    );
  }

  /** El correo es el de un envío fallido. Va sin él si no había fallos. */
  async marcarExterno(
    empresaId: number,
    id: number,
    correo: string | null,
    enviado: boolean,
  ): Promise<void> {
    const direccion = `${url(empresaId, id)}/envio-externo`;
    const params: Record<string, string> = correo === null ? {} : { correo };
    await firstValueFrom(
      enviado
        ? this.http.put(direccion, null, { params })
        : this.http.delete(direccion, { params }),
    );
  }

  async corregirCorreo(empresaId: number, anterior: string, nuevo: string): Promise<void> {
    await firstValueFrom(this.http.put(`/api/empresas/${empresaId}/correos`, { anterior, nuevo }));
  }

  async marcarConstancia(empresaId: number, id: number, recibida: boolean): Promise<void> {
    const direccion = `${url(empresaId, id)}/constancia`;
    await firstValueFrom(recibida ? this.http.put(direccion, null) : this.http.delete(direccion));
  }
}
