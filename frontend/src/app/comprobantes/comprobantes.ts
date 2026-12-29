import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CobroDialogo } from '../cobros/cobro-dialogo';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { estaEnRango, FiltroDeFechas, SIN_RANGO } from '../filtro-de-fechas';
import { fechaCorta, importe, mes, sinTildes } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { ComprobanteDialogo } from './comprobante-dialogo';
import { Comprobante, ComprobantesApi, sePuedeCobrar, titulo } from './comprobantes-api';
import { urlDelPdf } from './envios-api';

/** Filas que se agregan cada vez, para que la página no se vuelva lenta con años de datos. */
const POR_TANDA = 100;

@Component({
  selector: 'app-comprobantes',
  imports: [CobroDialogo, ComprobanteDialogo, ConfirmarEliminacion, FiltroDeFechas, RouterLink],
  templateUrl: './comprobantes.html',
})
export class Comprobantes {
  private readonly api = inject(ComprobantesApi);

  protected readonly listado = this.api.comprobantes();
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.listado.error()));
  /** Del más antiguo al más reciente. */
  protected readonly todos = computed(() => (this.listado.hasValue() ? this.listado.value() : []));
  /** Viene de la dirección de la página: incompletos, sinCobrar o todos. */
  readonly mostrar = input<string>();
  protected readonly vista = linkedSignal(() => this.mostrar() ?? 'todos');
  protected readonly busqueda = signal('');
  /** De la emisión o del mes facturado, uno por vez (RF-031). */
  protected readonly fechas = signal(SIN_RANGO);
  /** Los que coinciden con la búsqueda, del más antiguo al más reciente. */
  private readonly coincidentes = computed(() => {
    // Cada palabra puede ser parte del nombre o el número, para combinarlos.
    const palabras = sinTildes(this.busqueda()).split(/\s+/).filter(Boolean);
    const fechas = this.fechas();
    return this.todos().filter(
      ({ empresa, nro, fechaEmision, periodo }) =>
        estaEnRango(fechas.periodo ? periodo : fechaEmision, fechas) &&
        palabras.every((palabra) => sinTildes(empresa).includes(palabra) || nro === palabra),
    );
  });
  protected readonly encontrados = computed(() => {
    const coincidentes = this.coincidentes();
    return this.vista() === 'todos'
      ? [...coincidentes].reverse()
      : coincidentes.filter(
          this.vista() === 'sinCobrar'
            ? ({ estado }) => estado === 'PENDIENTE' || estado === 'VENCIDO'
            : ({ faltantes }) => faltantes.length > 0,
        );
  });
  /** Los que coinciden, pero no están entre los pendientes que se muestran. */
  protected readonly enOtraVista = computed(
    () => this.coincidentes().length - this.encontrados().length,
  );
  private readonly limite = linkedSignal({
    source: this.encontrados,
    computation: () => POR_TANDA,
  });
  protected readonly visibles = computed(() => this.encontrados().slice(0, this.limite()));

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
  protected readonly urlDelPdf = urlDelPdf;

  /** Distingue los que todavía no tienen número. */
  protected nombre(comprobante: Comprobante): string {
    const { periodo, servicio, empresa } = comprobante;
    return `${this.titulo(comprobante)}${periodo ? ' de ' + mes(periodo) : ''}, ${servicio}, ${empresa}`;
  }

  /** Por ejemplo, «Efectivo ($ 40,00) y Cheque 12 ($ 100,00)». */
  protected pagosDe({ pagos }: Comprobante): string {
    return this.lista.format(pagos.map((pago) => `${pago.medio} (${importe(pago.importe)})`));
  }

  protected mostrarMas(): void {
    this.limite.update((limite) => limite + POR_TANDA);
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
