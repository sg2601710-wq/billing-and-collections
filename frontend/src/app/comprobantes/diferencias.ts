import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { fechaCorta, importe, mes } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { ComprobanteDialogo } from './comprobante-dialogo';
import { Comprobante, ComprobantesApi, Diferencia, titulo } from './comprobantes-api';

/** Comprobantes con deuda generados a un honorario que después cambió (RF-030). */
@Component({
  selector: 'app-diferencias',
  imports: [ComprobanteDialogo, RouterLink],
  templateUrl: './diferencias.html',
})
export class Diferencias {
  private readonly api = inject(ComprobantesApi);

  protected readonly listado = this.api.diferencias();
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.listado.error()));
  private readonly todas = computed(() => (this.listado.hasValue() ? this.listado.value() : []));
  protected readonly visibles = computed(() => this.todas().filter(({ quitada }) => !quitada));
  protected readonly quitadas = computed(() => this.todas().filter(({ quitada }) => quitada));

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly mes = mes;
  protected readonly titulo = titulo;
  protected readonly aviso = signal('');
  protected readonly error = signal('');
  /** Con los importes que corresponden al honorario, para aceptarlos o cambiarlos. */
  protected readonly enEdicion = signal<Comprobante | null>(null);

  protected corregir({ comprobante, honorario, totalPropuesto }: Diferencia): void {
    this.limpiar();
    this.enEdicion.set({
      ...comprobante,
      montoSinIva: comprobante.tipo === 'FACTURA' ? honorario : null,
      montoTotal: totalPropuesto,
    });
  }

  protected async avisar({ comprobante }: Diferencia, avisar: boolean): Promise<void> {
    this.limpiar();
    try {
      await this.api.avisarDiferencia(comprobante, avisar);
      this.actualizar(
        `${titulo(comprobante)}: ${avisar ? 'vuelve a estar en el aviso' : 'se quitó del aviso'}.`,
      );
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }

  protected actualizar(aviso: string): void {
    this.aviso.set(aviso);
    this.listado.reload();
  }

  private limpiar(): void {
    this.aviso.set('');
    this.error.set('');
  }
}
