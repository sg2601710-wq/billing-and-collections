import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { EmpresasApi } from '../empresas/empresas-api';
import { mensajeDeError } from '../mensaje-de-error';
import { ServicioDialogo } from './servicio-dialogo';
import { Servicio, ServiciosApi, Vigencia } from './servicios-api';

function mes(periodo: string): string {
  return new Date(`${periodo}-01T00:00`).toLocaleDateString('es-AR', {
    month: 'long',
    year: 'numeric',
  });
}

@Component({
  selector: 'app-servicios',
  imports: [ConfirmarEliminacion, RouterLink, ServicioDialogo],
  templateUrl: './servicios.html',
})
export class Servicios {
  private readonly api = inject(ServiciosApi);
  private readonly empresas = inject(EmpresasApi).empresas;

  /** Viene de la dirección de la página. */
  readonly empresaId = input.required<string>();
  protected readonly empresa = computed(() =>
    this.empresas.hasValue()
      ? this.empresas.value().find((empresa) => empresa.id === Number(this.empresaId()))
      : undefined,
  );

  protected readonly listado = this.api.listar(this.empresaId);
  protected readonly error = computed(() => this.listado.error() ?? this.empresas.error());
  protected readonly mensaje = computed(() => mensajeDeError(this.error()));
  protected readonly todos = computed(() =>
    this.listado.hasValue()
      ? [...this.listado.value()].sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
      : [],
  );

  protected readonly aviso = signal('');
  /** Servicio del formulario abierto, «nuevo» para un alta o null si está cerrado. */
  protected readonly enEdicion = signal<Servicio | 'nuevo' | null>(null);
  protected readonly aEliminar = signal<Servicio | null>(null);
  protected readonly eliminar = () => this.api.eliminar(this.empresaId(), this.aEliminar()!.id);

  protected abrirFormulario(servicio: Servicio | 'nuevo'): void {
    this.aviso.set('');
    this.enEdicion.set(servicio);
  }

  protected pedirConfirmacion(servicio: Servicio): void {
    this.aviso.set('');
    this.aEliminar.set(servicio);
  }

  protected actualizar(aviso: string): void {
    this.aviso.set(aviso);
    this.listado.reload();
  }

  protected volverAIntentar(): void {
    this.empresas.reload();
    this.listado.reload();
  }

  protected meses({ periodoDesde, periodoHasta }: Vigencia): string {
    if (!periodoDesde) {
      return '';
    }
    return periodoHasta
      ? `De ${mes(periodoDesde)} a ${mes(periodoHasta)}`
      : `Desde ${mes(periodoDesde)}`;
  }
}
