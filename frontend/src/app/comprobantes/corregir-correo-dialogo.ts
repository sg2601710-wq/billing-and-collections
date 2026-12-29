import {
  afterNextRender,
  Component,
  ElementRef,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { form, FormField, FormRoot, required } from '@angular/forms/signals';
import { mensajeDeError } from '../mensaje-de-error';

/** Corrige una dirección que falló, sin salir del comprobante. Se abre al crearse. */
@Component({
  selector: 'app-corregir-correo-dialogo',
  imports: [FormField, FormRoot],
  template: `
    <dialog #dialogo class="dialogo" aria-labelledby="titulo-correo" (close)="cerrado.emit()">
      <h1 id="titulo-correo" class="text-xl font-semibold">Corregir correo</h1>
      <p class="mt-1">
        Cambia también en los datos de la empresa y en sus otros comprobantes pendientes de envío a
        esa dirección.
      </p>
      <form [formRoot]="formulario" class="mt-4 grid gap-4">
        @let correo = formulario.correo();
        @let errorCorreo = correo.touched() ? correo.errors()[0]?.message : undefined;
        <div>
          <label for="correo" class="font-semibold">Correo</label>
          <input
            id="correo"
            inputmode="email"
            class="campo mt-1"
            autocomplete="off"
            autofocus
            [formField]="formulario.correo"
            [attr.aria-invalid]="!!errorCorreo"
            [attr.aria-describedby]="errorCorreo ? 'error-correo' : null"
          />
          @if (errorCorreo) {
            <p id="error-correo" role="alert" class="mt-1 text-error">{{ errorCorreo }}</p>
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
export class CorregirCorreoDialogo {
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly correo = input.required<string>();
  readonly corregir = input.required<(anterior: string, nuevo: string) => Promise<void>>();
  readonly guardado = output<void>();
  readonly cerrado = output<void>();

  protected readonly error = signal('');
  private readonly datos = linkedSignal(() => ({ correo: this.correo() }));
  protected readonly formulario = form(
    this.datos,
    (campos) => required(campos.correo, { message: 'Ingresá el correo.' }),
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
    try {
      await this.corregir()(this.correo(), this.datos().correo.trim());
      this.guardado.emit();
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }
}
