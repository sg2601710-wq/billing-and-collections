import { HttpClient, HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { EmpresasApi } from '../empresas/empresas-api';
import { hoy } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';

type Archivo = 'deudas.xlsx' | 'deudas.pdf' | 'comprobantes.xlsx';

/** Descarga la deuda de las empresas y el listado de comprobantes (RF-033 y RF-034). */
@Component({
  selector: 'app-reportes',
  templateUrl: './reportes.html',
})
export class Reportes {
  private readonly http = inject(HttpClient);

  protected readonly hoy = hoy();
  protected readonly empresas = inject(EmpresasApi).empresas;
  /** Vacío para todas las que deben. */
  protected readonly empresaId = signal('');
  protected readonly cierre = signal(this.hoy);

  protected readonly desde = signal(`${this.hoy.slice(0, 8)}01`);
  protected readonly hasta = signal(this.hoy);
  protected readonly cantidad = httpResource<{ completos: number; incompletos: number }>(() =>
    this.desde() && this.hasta()
      ? {
          url: '/api/reportes/comprobantes',
          params: { desde: this.desde(), hasta: this.hasta() },
        }
      : undefined,
  );
  protected readonly errorDeCantidad = computed(() =>
    this.cantidad.error() ? mensajeDeError(this.cantidad.error()) : '',
  );

  protected readonly descargando = signal<Archivo | null>(null);
  protected readonly error = signal<{ archivo: Archivo; mensaje: string } | null>(null);
  protected readonly errorDeDeudas = computed(() => {
    const error = this.error();
    return error && error.archivo !== 'comprobantes.xlsx' ? error.mensaje : '';
  });
  protected readonly errorDeComprobantes = computed(() => {
    const error = this.error();
    return error?.archivo === 'comprobantes.xlsx' ? error.mensaje : '';
  });

  protected descargarDeudas(formato: 'xlsx' | 'pdf'): void {
    const empresaId = this.empresaId();
    this.descargar(`deudas.${formato}`, `deudas al ${this.cierre()}.${formato}`, {
      cierre: this.cierre(),
      ...(empresaId && { empresaId }),
    });
  }

  protected descargarComprobantes(): void {
    const [desde, hasta] = [this.desde(), this.hasta()];
    this.descargar('comprobantes.xlsx', `comprobantes ${desde} a ${hasta}.xlsx`, { desde, hasta });
  }

  private async descargar(
    archivo: Archivo,
    nombre: string,
    params: Record<string, string>,
  ): Promise<void> {
    this.error.set(null);
    this.descargando.set(archivo);
    try {
      const contenido = await firstValueFrom(
        this.http.get(`/api/reportes/${archivo}`, { params, responseType: 'blob' }),
      );
      const enlace = document.createElement('a');
      enlace.href = URL.createObjectURL(contenido);
      enlace.download = nombre;
      enlace.click();
      // Con margen para que el navegador llegue a empezar la descarga.
      setTimeout(() => URL.revokeObjectURL(enlace.href), 60_000);
    } catch (error) {
      this.error.set({ archivo, mensaje: await this.explicar(error) });
    } finally {
      this.descargando.set(null);
    }
  }

  /** Al pedir un archivo, la explicación del error también llega como archivo. */
  private async explicar(error: unknown): Promise<string> {
    if (error instanceof HttpErrorResponse && error.error instanceof Blob) {
      try {
        return JSON.parse(await error.error.text()).detail ?? mensajeDeError(null);
      } catch {
        return mensajeDeError(null);
      }
    }
    return mensajeDeError(error);
  }
}
