import {
  afterNextRender,
  Component,
  ElementRef,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { mensajeDeError } from './mensaje-de-error';

/** Pregunta antes de eliminar. El contenido explica qué se borra. Se abre al crearse. */
@Component({
  selector: 'app-confirmar-eliminacion',
  template: `
    <dialog
      #dialogo
      class="dialogo"
      aria-labelledby="titulo-eliminar"
      aria-describedby="detalle-eliminar"
      (close)="cerrada.emit()"
    >
      <h1 id="titulo-eliminar" class="text-xl font-semibold wrap-anywhere">
        ¿{{ verbo() }} «{{ nombre() }}»?
      </h1>
      <p id="detalle-eliminar" class="mt-2"><ng-content /></p>
      @if (error()) {
        <p role="alert" class="mensaje-error mt-4">{{ error() }}</p>
      }
      <div class="mt-6 flex justify-end gap-3">
        <button type="button" class="boton" autofocus (click)="dialogo.close()">Cancelar</button>
        <button
          type="button"
          class="boton boton-peligro"
          [disabled]="eliminando()"
          (click)="confirmar()"
        >
          {{ eliminando() ? 'Eliminando…' : boton() }}
        </button>
      </div>
    </dialog>
  `,
})
export class ConfirmarEliminacion {
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly nombre = input.required<string>();
  readonly boton = input.required<string>();
  readonly verbo = input('Eliminar');
  readonly eliminar = input.required<() => Promise<void>>();
  readonly eliminada = output<void>();
  readonly cerrada = output<void>();

  protected readonly eliminando = signal(false);
  protected readonly error = signal('');

  constructor() {
    afterNextRender(() => this.dialogo().nativeElement.showModal());
  }

  protected async confirmar(): Promise<void> {
    this.eliminando.set(true);
    this.error.set('');
    try {
      await this.eliminar()();
      this.eliminada.emit();
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    } finally {
      this.eliminando.set(false);
    }
  }
}
