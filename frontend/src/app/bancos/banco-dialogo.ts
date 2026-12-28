import {
  afterNextRender,
  Component,
  ElementRef,
  inject,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { form, FormField, FormRoot, required } from '@angular/forms/signals';
import { mensajeDeError } from '../mensaje-de-error';
import { Banco, BancosApi } from './bancos-api';

/** Alta o modificación de un banco. Se abre al crearse. */
@Component({
  selector: 'app-banco-dialogo',
  imports: [FormField, FormRoot],
  template: `
    <dialog #dialogo class="dialogo" aria-labelledby="titulo-banco" (close)="cerrado.emit()">
      <h1 id="titulo-banco" class="text-xl font-semibold">
        {{ banco() ? 'Modificar banco' : 'Agregar banco' }}
      </h1>
      <form [formRoot]="formulario" class="mt-4 grid gap-4">
        @let nombre = formulario.nombre();
        @let errorNombre = nombre.touched() ? nombre.errors()[0]?.message : undefined;
        <div>
          <label for="nombre" class="font-semibold">Nombre</label>
          <input
            id="nombre"
            class="campo mt-1"
            autocomplete="off"
            autofocus
            [formField]="formulario.nombre"
            [attr.aria-invalid]="!!errorNombre"
            [attr.aria-describedby]="errorNombre ? 'error-nombre' : null"
          />
          @if (errorNombre) {
            <p id="error-nombre" role="alert" class="mt-1 text-error">{{ errorNombre }}</p>
          }
        </div>
        @if (error()) {
          <p role="alert" class="mensaje-error">{{ error() }}</p>
        }
        <div class="flex justify-end gap-3">
          <button type="button" class="boton" (click)="dialogo.close()">Cancelar</button>
          <button type="submit" class="boton boton-primario" [disabled]="formulario().submitting()">
            {{ formulario().submitting() ? 'Guardando…' : 'Guardar' }}
          </button>
        </div>
      </form>
    </dialog>
  `,
})
export class BancoDialogo {
  private readonly api = inject(BancosApi);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  /** Sin banco, se agrega uno nuevo. */
  readonly banco = input<Banco>();
  /** Con el nombre. */
  readonly guardado = output<string>();
  readonly cerrado = output<void>();

  protected readonly error = signal('');
  private readonly datos = linkedSignal(() => ({ nombre: this.banco()?.nombre ?? '' }));
  protected readonly formulario = form(
    this.datos,
    (campos) => required(campos.nombre, { message: 'Ingresá el nombre del banco.' }),
    {
      submission: {
        action: () => this.guardar(),
        onInvalid: (campos) => campos().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  constructor() {
    afterNextRender(() => this.dialogo().nativeElement.showModal());
  }

  private async guardar(): Promise<undefined> {
    this.error.set('');
    const { nombre } = this.datos();
    try {
      await this.api.guardar(this.banco()?.id, nombre);
      this.guardado.emit(nombre.trim());
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }
}
