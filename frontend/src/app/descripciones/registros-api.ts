import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type Tipo = 'descripciones' | 'ordenes-de-compra';

/** Una descripción o una orden de compra: un texto que rige desde un mes. */
export interface Registro {
  tipo: Tipo;
  /** La descripción o el número de la orden. */
  texto: string;
  periodoDesde: string;
  /** Solo lo tienen las órdenes. */
  periodoHasta: string | null;
  vigente: boolean;
}

@Service()
export class RegistrosApi {
  private readonly http = inject(HttpClient);

  /** Agrega el registro, o corrige el que empieza en el mes indicado. */
  async guardar(
    urlDelServicio: string,
    corregido: string | undefined,
    registro: Omit<Registro, 'vigente'>,
  ): Promise<void> {
    const { tipo, texto, periodoDesde, periodoHasta } = registro;
    const datos =
      tipo === 'descripciones'
        ? { texto, periodoDesde }
        : { numero: texto, periodoDesde, periodoHasta };
    const url = `${urlDelServicio}/${tipo}`;
    await firstValueFrom(
      corregido ? this.http.put(`${url}/${corregido}`, datos) : this.http.post(url, datos),
    );
  }

  async eliminar(urlDelServicio: string, { tipo, periodoDesde }: Registro): Promise<void> {
    await firstValueFrom(this.http.delete(`${urlDelServicio}/${tipo}/${periodoDesde}`));
  }
}
