import { HttpClient, httpResource } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface Banco {
  id: number;
  nombre: string;
}

const URL = '/api/bancos';

@Service()
export class BancosApi {
  private readonly http = inject(HttpClient);

  readonly bancos = httpResource<Banco[]>(() => URL);

  /** Registra el banco, o lo modifica si se indica su id. */
  async guardar(id: number | undefined, nombre: string): Promise<void> {
    await firstValueFrom(
      id === undefined
        ? this.http.post(URL, { nombre })
        : this.http.put(`${URL}/${id}`, { nombre }),
    );
    this.bancos.reload();
  }

  async eliminar(id: number): Promise<void> {
    await firstValueFrom(this.http.delete(`${URL}/${id}`));
    this.bancos.reload();
  }
}
