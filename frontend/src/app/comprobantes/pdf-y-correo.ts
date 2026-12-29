import { Component, computed, inject, input, linkedSignal, output, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { fechaYHora } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { CorregirCorreoDialogo } from './corregir-correo-dialogo';
import { EnviosApi, urlDelPdf } from './envios-api';

/** El PDF de un comprobante, a quién se le envió y si contestó con la constancia de pago (RF-013 y RF-014). */
@Component({
  selector: 'app-pdf-y-correo',
  imports: [CorregirCorreoDialogo, RouterLink],
  templateUrl: './pdf-y-correo.html',
})
export class PdfYCorreo {
  private readonly api = inject(EnviosApi);

  readonly empresaId = input.required<number>();
  readonly comprobanteId = input.required<number>();
  /** Para poder enviarlo tiene que estar completo. */
  readonly completo = input.required<boolean>();
  /** Se muestra arriba de la página, con los demás avisos. */
  readonly avisado = output<string>();

  protected readonly envios = this.api.envios(this.empresaId, this.comprobanteId);
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.envios.error()));
  protected readonly cuenta = this.api.cuenta();
  protected readonly faltaCuenta = computed(
    () => this.cuenta.hasValue() && this.cuenta.value().cuenta === null,
  );
  protected readonly urlDelPdf = computed(() => urlDelPdf(this.empresaId(), this.comprobanteId()));
  protected readonly fallidos = computed(() =>
    this.envios.hasValue() ? this.envios.value().destinatarios.filter(({ fallo }) => fallo) : [],
  );
  protected readonly elegidos = linkedSignal<string[]>(() =>
    this.envios.hasValue()
      ? this.envios
          .value()
          .destinatarios.filter(({ propuesto }) => propuesto)
          .map(({ correo }) => correo)
      : [],
  );
  protected readonly enCurso = signal<'adjuntar' | 'enviar' | 'otro' | null>(null);
  protected readonly error = signal('');
  protected readonly aCorregir = signal<string | null>(null);
  protected readonly corregirCorreo = (anterior: string, nuevo: string) =>
    this.api.corregirCorreo(this.empresaId(), anterior, nuevo);

  protected readonly fechaYHora = fechaYHora;

  protected elegir(correo: string, elegido: boolean): void {
    this.elegidos.update((correos) =>
      elegido ? [...correos, correo] : correos.filter((otro) => otro !== correo),
    );
  }

  protected adjuntar(campo: HTMLInputElement): void {
    const archivo = campo.files?.[0];
    // Si no se vacía, volver a elegir el mismo archivo no avisa.
    campo.value = '';
    if (archivo) {
      const reemplaza = this.envios.value()?.pdf;
      this.hacer('adjuntar', async () => {
        await this.api.adjuntar(this.empresaId(), this.comprobanteId(), archivo);
        return reemplaza ? 'Se reemplazó el PDF.' : 'Se adjuntó el PDF.';
      });
    }
  }

  protected enviar(): void {
    this.hacer('enviar', async () => {
      const correos = this.elegidos();
      const fallos = await this.api.enviar(this.empresaId(), this.comprobanteId(), correos);
      const cantidad = Object.keys(fallos).length;
      if (cantidad) {
        this.error.set(
          cantidad === correos.length
            ? 'No se pudo enviar. El motivo está junto a cada dirección.'
            : 'No se pudo enviar a todos. El motivo está junto a cada dirección que falló.',
        );
        return '';
      }
      return correos.length === 1 ? `Se envió a ${correos[0]}.` : 'Se envió a todos los elegidos.';
    });
  }

  protected marcarExterno(correo: string | null, enviado: boolean): void {
    this.hacer('otro', async () => {
      await this.api.marcarExterno(this.empresaId(), this.comprobanteId(), correo, enviado);
      return enviado
        ? 'Se marcó como enviado por fuera del sistema.'
        : 'Se quitó la marca de envío.';
    });
  }

  protected marcarConstancia(recibida: boolean): void {
    this.hacer('otro', async () => {
      await this.api.marcarConstancia(this.empresaId(), this.comprobanteId(), recibida);
      return recibida
        ? 'Se marcó que llegó la constancia de pago. No cambia el saldo.'
        : 'Se quitó la marca de la constancia de pago.';
    });
  }

  protected corregido(): void {
    this.error.set('');
    this.actualizar('Se corrigió el correo. Ya lo podés volver a enviar.');
  }

  private actualizar(aviso: string): void {
    this.avisado.emit(aviso);
    this.envios.reload();
  }

  private async hacer(
    accion: 'adjuntar' | 'enviar' | 'otro',
    operacion: () => Promise<string>,
  ): Promise<void> {
    this.error.set('');
    this.avisado.emit('');
    this.enCurso.set(accion);
    try {
      this.actualizar(await operacion());
    } catch (error) {
      this.error.set(mensajeDeError(error));
    } finally {
      this.enCurso.set(null);
    }
  }
}
