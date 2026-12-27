import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { fechaCorta, importe, mes, sinTildes } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { ComprobanteDialogo } from './comprobante-dialogo';
import { Comprobante, ComprobantesApi } from './comprobantes-api';

@Component({
  selector: 'app-comprobantes',
  imports: [ComprobanteDialogo, ConfirmarEliminacion, RouterLink],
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

  protected readonly soloIncompletos = signal(true);
  protected readonly busqueda = signal('');
  protected readonly visibles = computed(() => {
    const texto = sinTildes(this.busqueda().trim());
    const base = this.soloIncompletos() ? this.incompletos() : [...this.todos()].reverse();
    return base.filter(
      ({ empresa, nro }) => sinTildes(empresa).includes(texto) || (!!texto && nro === texto),
    );
  });

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly mes = mes;
  protected readonly lista = new Intl.ListFormat('es');
  protected readonly aviso = signal('');
  protected readonly enEdicion = signal<Comprobante | null>(null);
  protected readonly aEliminar = signal<Comprobante | null>(null);
  protected readonly eliminar = () => this.api.eliminar(this.aEliminar()!);

  protected titulo({ tipo, nro }: Comprobante): string {
    return `${tipo === 'FACTURA' ? 'Factura' : 'Recibo'} ${nro ?? 'sin número'}`;
  }

  /** Distingue los que todavía no tienen número. */
  protected nombre(comprobante: Comprobante): string {
    const { periodo, servicio, empresa } = comprobante;
    return `${this.titulo(comprobante)}${periodo ? ' de ' + mes(periodo) : ''}, ${servicio}, ${empresa}`;
  }

  protected abrirFormulario(comprobante: Comprobante): void {
    this.aviso.set('');
    this.enEdicion.set(comprobante);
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
