import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TipoComprobante } from '../honorarios/honorarios-api';
import { mensajeDeError } from '../mensaje-de-error';
import { Comprobante, ComprobantesApi, titulo } from './comprobantes-api';
import { EnviosApi } from './envios-api';

/** Un PDF que no se pudo asociar solo, con lo que se elige para adjuntarlo a mano. */
interface SinAsociar {
  archivo: File;
  motivo: string;
  tipo: TipoComprobante;
  nro: string;
}

/** Carga muchos PDF juntos y reconoce de qué comprobante es cada uno (RF-013). */
@Component({
  selector: 'app-cargar-pdf',
  imports: [RouterLink],
  templateUrl: './cargar-pdf.html',
})
export class CargarPdf {
  private readonly api = inject(EnviosApi);

  private readonly comprobantes = inject(ComprobantesApi).comprobantes();
  protected readonly errorDeCarga = computed(() =>
    this.comprobantes.error() ? mensajeDeError(this.comprobantes.error()) : '',
  );
  /** Falta si no se está cargando nada. */
  protected readonly avance = signal<{ hechos: number; total: number } | null>(null);
  protected readonly asociados = signal<{ archivo: string; comprobante: string }[]>([]);
  protected readonly sinAsociar = signal<SinAsociar[]>([]);
  protected readonly adjuntando = signal<File | null>(null);

  protected readonly titulo = titulo;

  protected async cargar(campo: HTMLInputElement): Promise<void> {
    const archivos = [...(campo.files ?? [])];
    campo.value = '';
    // De a uno, porque la base admite un solo guardado a la vez.
    for (const [hechos, archivo] of archivos.entries()) {
      this.avance.set({ hechos, total: archivos.length });
      try {
        const asociado = await this.api.asociar(archivo);
        this.anotar(archivo, `${titulo(asociado)}, ${asociado.empresa}`);
      } catch (error) {
        const pendiente: SinAsociar = {
          archivo,
          motivo: mensajeDeError(error),
          tipo: 'FACTURA',
          nro: '',
        };
        this.sinAsociar.update((otros) => [...otros, pendiente]);
      }
    }
    this.avance.set(null);
    this.comprobantes.reload();
  }

  protected cambiar(archivo: File, datos: Partial<SinAsociar>): void {
    this.sinAsociar.update((otros) =>
      otros.map((otro) => (otro.archivo === archivo ? { ...otro, ...datos } : otro)),
    );
  }

  /** El comprobante con el tipo y el número que se indicaron. */
  protected elegido({ tipo, nro }: SinAsociar): Comprobante | undefined {
    const buscado = nro.trim().replace(/^0+/, '');
    return buscado && this.comprobantes.hasValue()
      ? this.comprobantes.value().find((otro) => otro.tipo === tipo && otro.nro === buscado)
      : undefined;
  }

  protected async adjuntar({ archivo }: SinAsociar, comprobante: Comprobante): Promise<void> {
    this.adjuntando.set(archivo);
    try {
      await this.api.adjuntar(comprobante.empresaId, comprobante.id!, archivo);
      this.quitar(archivo);
      this.anotar(archivo, `${titulo(comprobante)}, ${comprobante.empresa}`);
      this.comprobantes.reload();
    } catch (error) {
      this.cambiar(archivo, { motivo: mensajeDeError(error) });
    } finally {
      this.adjuntando.set(null);
    }
  }

  protected quitar(archivo: File): void {
    this.sinAsociar.update((otros) => otros.filter((otro) => otro.archivo !== archivo));
  }

  private anotar(archivo: File, comprobante: string): void {
    this.asociados.update((otros) => [...otros, { archivo: archivo.name, comprobante }]);
  }
}
