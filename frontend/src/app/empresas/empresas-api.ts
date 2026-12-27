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

/** Resultado de guardar. Cargar el CUIT puede completar comprobantes que lo esperaban. */
export interface EmpresaGuardada {
  empresa: Empresa;
  comprobantesCompletados: string[];
}

const URL = '/api/empresas';

@Service()
export class EmpresasApi {
  private readonly http = inject(HttpClient);

  readonly empresas = httpResource<Empresa[]>(() => URL);

  /** Registra la empresa, o la modifica si se indica su id. */
  async guardar(id: number | undefined, datos: DatosDeEmpresa): Promise<EmpresaGuardada> {
    const guardada =
      id === undefined
        ? {
            empresa: await firstValueFrom(this.http.post<Empresa>(URL, datos)),
            comprobantesCompletados: [],
          }
        : await firstValueFrom(this.http.put<EmpresaGuardada>(`${URL}/${id}`, datos));
    this.empresas.reload();
    return guardada;
  }

  async eliminar(id: number): Promise<void> {
    await firstValueFrom(this.http.delete(`${URL}/${id}`));
    this.empresas.reload();
  }
}
