import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CobroDialogo } from '../cobros/cobro-dialogo';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { fechaCorta, importe, mes, sinTildes } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { ComprobanteDialogo } from './comprobante-dialogo';
import { Comprobante, ComprobantesApi, sePuedeCobrar, titulo } from './comprobantes-api';

@Component({
  selector: 'app-comprobantes',
  imports: [CobroDialogo, ComprobanteDialogo, ConfirmarEliminacion, RouterLink],
  templateUrl: './comprobantes.html',
})
export class Comprobantes {
  private readonly api = inject(ComprobantesApi);

  protected readonly listado = this.api.comprobantes();
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.listado.error()));
  /** Del más antiguo al más reciente. */
  protected readonly todos = computed(() => (this.listado.hasValue() ? this.listado.value() : []));
  protected readonly incompletos = computed(() =>
    this.todos().filter((comprobante) => comprobante.faltantes.length > 0),
  );

  protected readonly sinCobrar = computed(() =>
    this.todos().filter(({ estado }) => estado === 'PENDIENTE' || estado === 'VENCIDO'),
  );

  /** Viene de la dirección de la página: incompletos, sinCobrar o todos. */
  readonly mostrar = input<string>();
  protected readonly vista = linkedSignal(() => this.mostrar() ?? 'incompletos');
  protected readonly busqueda = signal('');
  /** Fecha de emisión, por ejemplo 2026-05-01. Vacía para no filtrar. */
  protected readonly emision = signal('');
  protected readonly visibles = computed(() => {
    // Cada palabra puede ser parte del nombre o el número, para combinarlos.
    const palabras = sinTildes(this.busqueda()).split(/\s+/).filter(Boolean);
    const base =
      this.vista() === 'todos'
        ? [...this.todos()].reverse()
        : this.vista() === 'sinCobrar'
          ? this.sinCobrar()
          : this.incompletos();
    return base.filter(
      ({ empresa, nro, fechaEmision }) =>
        (!this.emision() || fechaEmision === this.emision()) &&
        palabras.every((palabra) => sinTildes(empresa).includes(palabra) || nro === palabra),
    );
  });

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly mes = mes;
  protected readonly lista = new Intl.ListFormat('es');
  protected readonly aviso = signal('');
  protected readonly enEdicion = signal<Comprobante | null>(null);
  protected readonly aEliminar = signal<Comprobante | null>(null);
  protected readonly aCobrar = signal<Comprobante | null>(null);
  protected readonly eliminar = () => this.api.eliminar(this.aEliminar()!);

  protected readonly titulo = titulo;

  protected readonly sePuedeCobrar = sePuedeCobrar;

  /** Distingue los que todavía no tienen número. */
  protected nombre(comprobante: Comprobante): string {
    const { periodo, servicio, empresa } = comprobante;
    return `${this.titulo(comprobante)}${periodo ? ' de ' + mes(periodo) : ''}, ${servicio}, ${empresa}`;
  }

  /** Por ejemplo, «Efectivo ($ 40,00) y Cheque 12 ($ 100,00)». */
  protected pagosDe({ pagos }: Comprobante): string {
    return this.lista.format(pagos.map((pago) => `${pago.medio} (${importe(pago.importe)})`));
  }

  protected abrirFormulario(comprobante: Comprobante): void {
    this.aviso.set('');
    this.enEdicion.set(comprobante);
  }

  protected cobrar(comprobante: Comprobante): void {
    this.aviso.set('');
    this.aCobrar.set(comprobante);
  }

  protected pedirConfirmacion(comprobante: Comprobante): void {
    this.aviso.set('');
    this.aEliminar.set(comprobante);
  }

  protected guardado(comprobante: Comprobante): void {
    this.actualizar(
      comprobante.faltantes.length
        ? `Se guardó. Falta: ${this.lista.format(comprobante.faltantes)}.`
        : `${this.titulo(comprobante)}: completo, por ${importe(comprobante.montoTotal!)}.`,
    );
  }

  protected actualizar(aviso: string): void {
    this.aviso.set(aviso);
    this.listado.reload();
  }
}
