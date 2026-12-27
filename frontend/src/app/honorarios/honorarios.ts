import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { fecha, fechaCorta, importe, numero } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { HonorarioDialogo } from './honorario-dialogo';
import { Honorario, HonorariosApi, urlDeHonorarios } from './honorarios-api';

@Component({
  selector: 'app-honorarios',
  imports: [ConfirmarEliminacion, HonorarioDialogo, RouterLink],
  templateUrl: './honorarios.html',
})
export class Honorarios {
  private readonly api = inject(HonorariosApi);

  /** Vienen de la dirección de la página. */
  readonly empresaId = input.required<string>();
  readonly servicioId = input.required<string>();
  protected readonly url = computed(() => urlDeHonorarios(this.empresaId(), this.servicioId()));

  protected readonly historial = this.api.consultar(this.url);
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.historial.error()));

  protected readonly fecha = fecha;
  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly numero = numero;

  protected readonly aviso = signal('');
  /** Honorario del formulario abierto, «nuevo» para una carga o null si está cerrado. */
  protected readonly enEdicion = signal<Honorario | 'nuevo' | null>(null);
  protected readonly aEliminar = signal<Honorario | null>(null);
  protected readonly eliminar = () => this.api.eliminar(this.url(), this.aEliminar()!);

  protected readonly proximoAjuste = linkedSignal(() =>
    this.historial.hasValue() ? (this.historial.value().proximoAjuste ?? '') : '',
  );
  protected readonly guardandoAjuste = signal(false);
  protected readonly errorDeAjuste = signal('');

  protected abrirFormulario(honorario: Honorario | 'nuevo'): void {
    this.aviso.set('');
    this.enEdicion.set(honorario);
  }

  protected pedirConfirmacion(honorario: Honorario): void {
    this.aviso.set('');
    this.aEliminar.set(honorario);
  }

  protected actualizar(aviso: string): void {
    this.aviso.set(aviso);
    this.historial.reload();
  }

  protected async guardarProximoAjuste(evento: Event): Promise<void> {
    evento.preventDefault();
    this.aviso.set('');
    this.errorDeAjuste.set('');
    this.guardandoAjuste.set(true);
    try {
      const proximo = this.proximoAjuste() || null;
      await this.api.definirProximoAjuste(this.url(), proximo);
      this.actualizar(
        proximo
          ? `El próximo ajuste quedó previsto para el ${fecha(proximo)}.`
          : 'El servicio quedó sin próximo ajuste previsto.',
      );
    } catch (error) {
      this.errorDeAjuste.set(mensajeDeError(error));
    } finally {
      this.guardandoAjuste.set(false);
    }
  }
}
