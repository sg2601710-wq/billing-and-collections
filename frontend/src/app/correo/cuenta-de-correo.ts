import { Component, computed, effect, inject, signal } from '@angular/core';
import { form, FormField, FormRoot, required } from '@angular/forms/signals';
import { EnviosApi } from '../comprobantes/envios-api';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { mensajeDeError } from '../mensaje-de-error';

/** La cuenta de Google desde la que salen los correos. La configura el responsable técnico (RNF-11). */
@Component({
  selector: 'app-cuenta-de-correo',
  imports: [ConfirmarEliminacion, FormField, FormRoot],
  templateUrl: './cuenta-de-correo.html',
})
export class CuentaDeCorreo {
  private readonly api = inject(EnviosApi);

  protected readonly actual = this.api.cuenta();
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.actual.error()));
  protected readonly aviso = signal('');
  protected readonly error = signal('');
  protected readonly aDesvincular = signal<string | null>(null);
  protected readonly desvincular = () => this.api.desvincularCuenta();
  private readonly datos = signal({ cuenta: '', clave: '' });
  protected readonly formulario = form(
    this.datos,
    (campos) => {
      required(campos.cuenta, { message: 'Ingresá la cuenta de Gmail.' });
      required(campos.clave, { message: 'Ingresá la contraseña de aplicación.' });
    },
    {
      submission: {
        action: () => this.guardar(),
        onInvalid: (campos) => campos().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  constructor() {
    effect(() => {
      const cuenta = this.actual.hasValue() ? this.actual.value().cuenta : null;
      if (cuenta) {
        this.datos.update((datos) => ({ ...datos, cuenta }));
      }
    });
  }

  protected confirmarDesvinculacion(cuenta: string): void {
    this.aviso.set('');
    this.error.set('');
    this.aDesvincular.set(cuenta);
  }

  protected desvinculada(): void {
    this.formulario().reset({ cuenta: '', clave: '' });
    this.aviso.set(
      'Se desvinculó la cuenta. Para cortar del todo el acceso, borrá también la contraseña de aplicación en Google.',
    );
    this.actual.reload();
  }

  private async guardar(): Promise<undefined> {
    this.aviso.set('');
    this.error.set('');
    const { cuenta, clave } = this.datos();
    try {
      await this.api.configurarCuenta(cuenta, clave);
      // La clave no queda en la pantalla.
      this.formulario().reset({ cuenta: cuenta.trim(), clave: '' });
      this.aviso.set('Google aceptó la cuenta y se guardó. Ya se pueden enviar comprobantes.');
      this.actual.reload();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }
}
