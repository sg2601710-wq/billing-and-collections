import { Component, input, model, signal } from '@angular/core';

/** Fechas o meses como texto, por ejemplo 2026-05-01 o 2026-05. Vacío si no tiene límite. */
export interface Rango {
  /** Con período, se compara con el mes facturado y no con una fecha. */
  periodo: boolean;
  desde: string;
  hasta: string;
}

export const SIN_RANGO: Rango = { periodo: false, desde: '', hasta: '' };

/** Sin valor, solo entra si no se filtra. */
export function estaEnRango(valor: string | null, { desde, hasta }: Rango): boolean {
  return (
    (!desde && !hasta) ||
    (valor !== null && (!desde || valor >= desde) && (!hasta || valor <= hasta))
  );
}

/** Filtra por día, mes o intervalo y, si se pide, por período facturado. */
@Component({
  selector: 'app-filtro-de-fechas',
  template: `
    <div class="flex flex-wrap items-end gap-3">
      <div>
        <label [for]="nombre() + '-modo'" class="font-semibold">{{ etiqueta() }}</label>
        <select
          #modos
          [id]="nombre() + '-modo'"
          class="campo mt-1 block"
          (change)="elegir(modos.value)"
        >
          <option value="" [selected]="modo() === ''">Cualquiera</option>
          <option value="dia" [selected]="modo() === 'dia'">
            {{ conPeriodo() ? 'Emisión: un día' : 'Un día' }}
          </option>
          <option value="mes" [selected]="modo() === 'mes'">
            {{ conPeriodo() ? 'Emisión: un mes' : 'Un mes' }}
          </option>
          <option value="intervalo" [selected]="modo() === 'intervalo'">
            {{ conPeriodo() ? 'Emisión: un intervalo' : 'Un intervalo' }}
          </option>
          @if (conPeriodo()) {
            <option value="periodo" [selected]="modo() === 'periodo'">Mes facturado</option>
          }
        </select>
      </div>
      @switch (modo()) {
        @case ('dia') {
          <div>
            <label [for]="nombre() + '-dia'" class="font-semibold">Día</label>
            <input
              #dia
              [id]="nombre() + '-dia'"
              type="date"
              class="campo mt-1 block"
              (input)="filtrar(dia.value, dia.value)"
            />
          </div>
        }
        @case ('intervalo') {
          <div>
            <label [for]="nombre() + '-desde'" class="font-semibold">Desde</label>
            <input
              #desde
              [id]="nombre() + '-desde'"
              type="date"
              class="campo mt-1 block"
              (input)="filtrar(desde.value, rango().hasta)"
            />
          </div>
          <div>
            <label [for]="nombre() + '-hasta'" class="font-semibold">Hasta</label>
            <input
              #hasta
              [id]="nombre() + '-hasta'"
              type="date"
              class="campo mt-1 block"
              (input)="filtrar(rango().desde, hasta.value)"
            />
          </div>
        }
        @case ('') {}
        @default {
          <div>
            <label [for]="nombre() + '-mes'" class="font-semibold">Mes</label>
            <input
              #mes
              [id]="nombre() + '-mes'"
              type="month"
              placeholder="2026-05"
              class="campo mt-1 block"
              (input)="filtrarMes(mes.value)"
            />
          </div>
        }
      }
    </div>
  `,
})
export class FiltroDeFechas {
  readonly etiqueta = input.required<string>();
  /** Para que los ids no se repitan en la página. */
  readonly nombre = input.required<string>();
  readonly conPeriodo = input(false);
  readonly rango = model.required<Rango>();

  protected readonly modo = signal('');

  protected elegir(modo: string): void {
    this.modo.set(modo);
    this.rango.set({ ...SIN_RANGO, periodo: modo === 'periodo' });
  }

  protected filtrar(desde: string, hasta: string): void {
    this.rango.set({ ...SIN_RANGO, desde, hasta });
  }

  protected filtrarMes(mes: string): void {
    const periodo = this.modo() === 'periodo';
    // El día 31 alcanza para comparar como texto, aunque el mes sea más corto.
    this.rango.set(
      periodo || !mes
        ? { periodo, desde: mes, hasta: mes }
        : { periodo, desde: `${mes}-01`, hasta: `${mes}-31` },
    );
  }
}
