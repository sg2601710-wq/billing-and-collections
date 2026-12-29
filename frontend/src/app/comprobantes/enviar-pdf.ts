import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { fechaCorta } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { titulo } from './comprobantes-api';
import { EnviosApi, PorEnviar, urlDelPdf } from './envios-api';

/** Envía juntos los comprobantes pendientes, después de revisar qué se manda y a quién (RF-013). */
@Component({
  selector: 'app-enviar-pdf',
  imports: [RouterLink],
  templateUrl: './enviar-pdf.html',
})
export class EnviarPdf {
  private readonly api = inject(EnviosApi);

  protected readonly listado = this.api.porEnviar();
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.listado.error()));
  private readonly todos = computed(() => (this.listado.hasValue() ? this.listado.value() : []));
  protected readonly listos = computed(() => this.todos().filter(({ correos }) => correos.length));
  protected readonly sinCorreo = computed(() =>
    this.todos().filter(({ correos }) => !correos.length),
  );
  protected readonly cuenta = this.api.cuenta();
  protected readonly faltaCuenta = computed(
    () => this.cuenta.hasValue() && this.cuenta.value().cuenta === null,
  );
  /** Por id. Se guardan los que no van, para que sigan desmarcados cuando se actualiza la lista. */
  private readonly excluidos = signal<ReadonlySet<number>>(new Set());
  protected readonly elegidos = computed(
    () =>
      new Set(
        this.listos()
          .map(({ id }) => id)
          .filter((id) => !this.excluidos().has(id)),
      ),
  );

  /** Falta si no se está enviando. */
  protected readonly avance = signal<{ hechos: number; total: number } | null>(null);
  protected readonly detenido = signal(false);
  protected readonly resultado = signal('');
  protected readonly fallidos = signal<{ comprobante: PorEnviar; motivos: string[] }[]>([]);

  protected readonly fechaCorta = fechaCorta;
  protected readonly titulo = titulo;
  protected readonly urlDelPdf = urlDelPdf;

  constructor() {
    // Al salir de la pantalla no se sigue enviando sin que se vea.
    inject(DestroyRef).onDestroy(() => this.detenido.set(true));
  }

  protected elegir(id: number, elegido: boolean): void {
    const excluidos = new Set(this.excluidos());
    if (elegido) {
      excluidos.delete(id);
    } else {
      excluidos.add(id);
    }
    this.excluidos.set(excluidos);
  }

  protected elegirTodos(elegidos: boolean): void {
    this.excluidos.set(new Set(elegidos ? [] : this.listos().map(({ id }) => id)));
  }

  protected async enviar(): Promise<void> {
    const aEnviar = this.listos().filter(({ id }) => this.elegidos().has(id));
    this.detenido.set(false);
    this.resultado.set('');
    this.fallidos.set([]);
    let hechos = 0;
    for (const comprobante of aEnviar) {
      if (this.detenido()) {
        break;
      }
      this.avance.set({ hechos, total: aEnviar.length });
      const motivos = await this.enviarUno(comprobante);
      if (motivos.length) {
        this.fallidos.update((otros) => [...otros, { comprobante, motivos }]);
      }
      hechos++;
    }
    const enviados = hechos - this.fallidos().length;
    this.resultado.set(
      (enviados === 1 ? 'Se envió 1 comprobante.' : `Se enviaron ${enviados} comprobantes.`) +
        (hechos < aEnviar.length ? ` Quedaron ${aEnviar.length - hechos} sin enviar.` : ''),
    );
    this.avance.set(null);
    this.listado.reload();
  }

  /** Devuelve lo que falló. */
  private async enviarUno({ empresaId, id, correos }: PorEnviar): Promise<string[]> {
    try {
      const fallos = await this.api.enviar(empresaId, id, correos);
      return Object.entries(fallos).map(([correo, motivo]) => `${correo}: ${motivo}`);
    } catch (error) {
      return [mensajeDeError(error)];
    }
  }
}
