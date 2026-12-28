import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { aCentavos, fechaCorta, importe } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { CobrosApi } from './cobros-api';
import { CorregirPagoDialogo } from './corregir-pago-dialogo';

/** Los datos de un pago y lo que cubre, para corregirlo, cancelarlo o eliminarlo. */
@Component({
  selector: 'app-pago',
  imports: [ConfirmarEliminacion, CorregirPagoDialogo, RouterLink],
  templateUrl: './pago.html',
})
export class DetalleDePago {
  private readonly api = inject(CobrosApi);

  /** Viene de la dirección de la página. */
  readonly pagoId = input.required<string>();

  protected readonly pago = this.api.pago(this.pagoId);
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.pago.error()));

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly aviso = signal('');
  protected readonly eliminado = signal(false);
  protected readonly abierto = signal<
    'corregir' | 'eliminar' | 'cancelar' | 'quitarCancelacion' | null
  >(null);

  protected readonly eliminar = () => this.api.eliminarPago(this.pago.value()!.id);
  protected readonly cancelar = () => this.api.cancelarTransferencia(this.pago.value()!.id, true);
  protected readonly quitarCancelacion = () =>
    this.api.cancelarTransferencia(this.pago.value()!.id, false);

  protected esCero(valor: string): boolean {
    return aCentavos(valor) === 0;
  }

  /** Por ejemplo, «la factura 1 ($ 100,00) y el recibo 2 ($ 50,00)». */
  protected loQueCubre(): string {
    return new Intl.ListFormat('es').format(
      this.pago
        .value()!
        .aplicaciones.map(
          ({ comprobante, importe: cubierto }) => `${comprobante} (${importe(cubierto)})`,
        ),
    );
  }

  protected abrir(dialogo: 'corregir' | 'eliminar' | 'cancelar' | 'quitarCancelacion'): void {
    this.aviso.set('');
    this.abierto.set(dialogo);
  }

  protected actualizar(aviso: string): void {
    this.aviso.set(aviso);
    this.pago.reload();
  }
}
