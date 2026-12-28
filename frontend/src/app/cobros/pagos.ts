import { Component, computed, inject, linkedSignal, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { estaEnRango, FiltroDeFechas, SIN_RANGO } from '../filtro-de-fechas';
import { aCentavos, fechaCorta, importe, sinTildes } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { CobrosApi, ESTADOS_DE_CHEQUE } from './cobros-api';

/** Filas que se agregan cada vez, para que la página no se vuelva lenta con años de datos. */
const POR_TANDA = 100;

/** Todos los cobros, del más reciente al más antiguo (RF-021). */
@Component({
  selector: 'app-pagos',
  imports: [FiltroDeFechas, RouterLink],
  templateUrl: './pagos.html',
})
export class Pagos {
  protected readonly listado = inject(CobrosApi).pagos();
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.listado.error()));
  protected readonly todos = computed(() =>
    this.listado.hasValue() ? [...this.listado.value()].reverse() : [],
  );

  protected readonly empresa = signal('');
  /** Vacío para mostrar todos, igual que el estado. */
  protected readonly tipo = signal('');
  /** Solo para los cheques: se descarta al cambiar de tipo. */
  protected readonly estado = linkedSignal({ source: this.tipo, computation: () => '' });
  protected readonly registro = linkedSignal({ source: this.tipo, computation: () => SIN_RANGO });
  protected readonly fecha = signal(SIN_RANGO);

  protected readonly encontrados = computed(() => {
    const empresa = sinTildes(this.empresa().trim());
    return this.todos().filter(
      (pago) =>
        sinTildes(pago.empresa).includes(empresa) &&
        (!this.tipo() || pago.tipo === this.tipo()) &&
        (!this.estado() || pago.estadoCheque === this.estado()) &&
        estaEnRango(pago.fecha, this.fecha()) &&
        estaEnRango(pago.fechaRegistro, this.registro()),
    );
  });
  private readonly limite = linkedSignal({
    source: this.encontrados,
    computation: () => POR_TANDA,
  });
  protected readonly visibles = computed(() => this.encontrados().slice(0, this.limite()));

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly estados = Object.entries(ESTADOS_DE_CHEQUE);
  protected readonly nombreDelEstado = ESTADOS_DE_CHEQUE;

  protected esCero(valor: string): boolean {
    return aCentavos(valor) === 0;
  }

  protected mostrarMas(): void {
    this.limite.update((limite) => limite + POR_TANDA);
  }
}
