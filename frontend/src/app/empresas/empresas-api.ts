import { HttpClient, httpResource } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export interface DatosDeEmpresa {
  nombre: string;
  cuit: string | null;
  esEventual: boolean;
  emails: string[];
}

export interface Empresa extends DatosDeEmpresa {
  id: number;
}

const URL = '/api/empresas';

@Service()
export class EmpresasApi {
  private readonly http = inject(HttpClient);

  readonly empresas = httpResource<Empresa[]>(() => URL);

  /** Registra la empresa, o la modifica si se indica su id. */
  async guardar(id: number | undefined, datos: DatosDeEmpresa): Promise<Empresa> {
    const guardada = await firstValueFrom(
      id === undefined
        ? this.http.post<Empresa>(URL, datos)
        : this.http.put<Empresa>(`${URL}/${id}`, datos),
    );
    this.empresas.reload();
    return guardada;
  }

  async eliminar(id: number): Promise<void> {
    await firstValueFrom(this.http.delete(`${URL}/${id}`));
    this.empresas.reload();
  }
}
