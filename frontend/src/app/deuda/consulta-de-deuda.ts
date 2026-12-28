import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { CobroDialogo } from '../cobros/cobro-dialogo';
import {
  Comprobante,
  ComprobantesApi,
  sePuedeCobrar,
  titulo,
} from '../comprobantes/comprobantes-api';
import { EmpresasApi } from '../empresas/empresas-api';
import { aCentavos, fecha, fechaCorta, hoy, importe } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';

/** Lo que debe una empresa, hoy o al cierre de un día anterior (RF-015). */
@Component({
  selector: 'app-consulta-de-deuda',
  imports: [CobroDialogo],
  templateUrl: './consulta-de-deuda.html',
})
export class ConsultaDeDeuda {
  /** Id de la empresa. Viene de la dirección de la página. */
  readonly empresa = input<string>();

  protected readonly hoy = hoy();
  protected readonly empresas = inject(EmpresasApi).empresas;
  protected readonly empresaId = linkedSignal(() => this.empresa() ?? '');
  protected readonly cierre = signal(this.hoy);
  protected readonly esHoy = computed(() => this.cierre() === this.hoy);
  protected readonly deuda = inject(ComprobantesApi).deuda(this.empresaId, this.cierre);
  protected readonly errorDeCarga = computed(() =>
    mensajeDeError(this.empresas.error() ?? this.deuda.error()),
  );

  protected readonly conPagados = signal(false);
  protected readonly visibles = computed(() =>
    this.deuda.hasValue()
      ? this.deuda
          .value()
          .comprobantes.filter(({ estado }) => this.conPagados() || estado !== 'PAGADO')
      : [],
  );

  protected readonly fecha = fecha;
  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly titulo = titulo;
  protected readonly sePuedeCobrar = sePuedeCobrar;
  protected readonly aviso = signal('');
  protected readonly aCobrar = signal<Comprobante | null>(null);

  protected esCero(valor: string): boolean {
    return aCentavos(valor) === 0;
  }

  /** Puede estar pagado, así que también se muestran esos. */
  protected verSituacionActual(): void {
    this.conPagados.set(true);
    this.cierre.set(this.hoy);
  }

  protected cobrar(comprobante: Comprobante): void {
    this.aviso.set('');
    this.aCobrar.set(comprobante);
  }

  protected cobrado(aviso: string): void {
    this.aviso.set(aviso);
    this.deuda.reload();
  }

  protected reintentar(): void {
    this.empresas.reload();
    this.deuda.reload();
  }
}
