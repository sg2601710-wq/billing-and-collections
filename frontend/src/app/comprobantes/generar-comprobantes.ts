import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  inject,
  Injector,
  linkedSignal,
  signal,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { fecha, importe, leerNumero, mes, numero } from '../formato';
import { HonorarioDialogo } from '../honorarios/honorario-dialogo';
import { urlDeHonorarios } from '../honorarios/honorarios-api';
import { mensajeDeError } from '../mensaje-de-error';
import { ComprobanteDialogo } from './comprobante-dialogo';
import {
  Comprobante,
  comprobanteDelTrabajo,
  ComprobantesApi,
  Pendiente,
  Trabajo,
} from './comprobantes-api';

/** Lo que se eligió o escribió en una fila. Lo que falta conserva el valor propuesto. */
interface Cambios {
  elegido?: boolean;
  mantener?: boolean;
  fechaEmision?: string;
  monto?: string;
}

function idDe({ servicioId, tipo, periodo }: Pick<Pendiente, 'servicioId' | 'tipo' | 'periodo'>) {
  return `${servicioId}-${tipo}-${periodo}`;
}

@Component({
  selector: 'app-generar-comprobantes',
  imports: [ComprobanteDialogo, HonorarioDialogo, RouterLink],
  templateUrl: './generar-comprobantes.html',
})
export class GenerarComprobantes {
  private readonly api = inject(ComprobantesApi);
  private readonly injector = inject(Injector);
  private readonly elemento = inject<ElementRef<HTMLElement>>(ElementRef);

  protected readonly pendientes = this.api.pendientes();
  protected readonly trabajos = this.api.trabajosSinComprobante();
  protected readonly errorDeCarga = computed(() =>
    mensajeDeError(this.pendientes.error() ?? this.trabajos.error()),
  );

  /** Por fila, para conservarlo al actualizar el listado. */
  private readonly cambios = signal<Record<string, Cambios>>({});

  private readonly todos = computed(() =>
    this.pendientes.hasValue() ? this.pendientes.value() : [],
  );
  /** Uno por mes y servicio, aunque falten la factura y el recibo. */
  protected readonly sinRecordatorio = computed(() =>
    this.todos().filter(
      (pendiente, i, todos) =>
        pendiente.sinRecordatorio &&
        i ===
          todos.findIndex(
            (otro) =>
              otro.servicioId === pendiente.servicioId && otro.periodo === pendiente.periodo,
          ),
    ),
  );

  private readonly filas = computed(() =>
    this.todos()
      .filter((pendiente) => !pendiente.sinRecordatorio)
      .map((pendiente) => {
        const id = idDe(pendiente);
        const cambios = this.cambios()[id] ?? {};
        const bloqueado = pendiente.ajustePendiente && !cambios.mantener;
        const monto = cambios.monto ?? (pendiente.monto ? numero(pendiente.monto) : '');
        const fechaEmision = cambios.fechaEmision ?? pendiente.fechaPropuesta;
        return {
          id,
          pendiente,
          nombre: `${pendiente.tipo === 'FACTURA' ? 'Factura' : 'Recibo'} de ${mes(pendiente.periodo)} de ${pendiente.servicio}, ${pendiente.empresa}`,
          /** Falta decidir si se mantiene el honorario. */
          bloqueado,
          mantiene: pendiente.ajustePendiente && !bloqueado,
          elegido: !bloqueado && !!cambios.elegido,
          monto,
          fechaEmision,
          errorMonto:
            pendiente.montoEditable && monto.trim() && leerNumero(monto) === null
              ? 'Ingresá un número. Usá coma para los decimales, por ejemplo 1.500,50.'
              : '',
          errorFecha: fechaEmision ? '' : 'Indicá la fecha de emisión.',
        };
      }),
  );

  protected readonly meses = computed(() =>
    [...new Set(this.filas().map((fila) => fila.pendiente.periodo))].map((periodo) => {
      const filas = this.filas().filter((fila) => fila.pendiente.periodo === periodo);
      return { periodo, filas, ...this.resumir(filas) };
    }),
  );
  protected readonly total = computed(() => this.resumir(this.filas()));
  protected readonly elegidas = computed(() => this.filas().filter((fila) => fila.elegido));
  protected readonly sinDecidir = computed(
    () => this.filas().filter((fila) => fila.bloqueado).length,
  );

  protected readonly fecha = fecha;
  protected readonly importe = importe;
  protected readonly mes = mes;
  protected readonly aviso = signal('');
  /** Comprobantes ya generados que el último ajuste dejó con otro importe. Se descarta al cambiar el aviso. */
  protected readonly conDiferencia = linkedSignal({ source: this.aviso, computation: () => 0 });
  /** El aviso es de comprobantes recién generados. */
  protected readonly seGenero = signal(false);
  protected readonly error = signal('');
  protected readonly generando = signal(false);
  /** Trabajo eventual con el formulario abierto y su comprobante, con los datos que se proponen. */
  protected readonly aGenerar = signal<{ trabajo: Trabajo; comprobante: Comprobante } | null>(null);
  /** Fila para la que se carga un honorario. */
  protected readonly honorarioDe = signal<Pendiente | null>(null);
  protected readonly urlDelHonorario = computed(() => {
    const { empresaId, servicioId, tipo } = this.honorarioDe()!;
    return `${urlDeHonorarios(String(empresaId), String(servicioId))}/${tipo}`;
  });

  protected cambiar(id: string, cambios: Cambios): void {
    this.error.set('');
    this.cambios.update((todos) => ({ ...todos, [id]: { ...todos[id], ...cambios } }));
  }

  /** Elige o quita todas las de un mes, o todas si no se indica. Saltea las que tienen un ajuste sin decidir. */
  protected elegir(elegido: boolean, periodo?: string): void {
    for (const { id, bloqueado, pendiente } of this.filas()) {
      if (!bloqueado && (!periodo || pendiente.periodo === periodo)) {
        this.cambiar(id, { elegido });
      }
    }
  }

  protected generarTrabajo(trabajo: Trabajo): void {
    this.aviso.set('');
    this.error.set('');
    this.aGenerar.set({ trabajo, comprobante: comprobanteDelTrabajo(trabajo) });
  }

  protected trabajoGenerado({ tipo, servicio, faltantes }: Comprobante): void {
    this.seGenero.set(faltantes.length > 0);
    this.aviso.set(
      `Se generó ${tipo === 'FACTURA' ? 'la factura' : 'el recibo'} de «${servicio}». ` +
        (faltantes.length
          ? `Falta: ${new Intl.ListFormat('es').format(faltantes)}.`
          : 'Está completo.'),
    );
    this.trabajos.reload();
    scrollTo({ top: 0 });
  }

  protected reintentar(): void {
    this.pendientes.reload();
    this.trabajos.reload();
  }

  protected cargarHonorario(pendiente: Pendiente): void {
    this.aviso.set('');
    this.honorarioDe.set(pendiente);
  }

  /** «mayo de 2026 de Limpieza, Edificio Sur». */
  protected mesDelServicio({ periodo, servicio, empresa }: Pendiente): string {
    return `${mes(periodo)} de ${servicio}, ${empresa}`;
  }

  protected async recordar(pendiente: Pendiente, recordar: boolean): Promise<void> {
    this.aviso.set('');
    this.error.set('');
    try {
      await this.api.recordar(pendiente, recordar);
      this.seGenero.set(false);
      this.aviso.set(
        recordar
          ? `Se restauró el recordatorio de ${this.mesDelServicio(pendiente)}.`
          : `Se quitó el recordatorio de ${this.mesDelServicio(pendiente)}. Podés restaurarlo al final de esta pantalla.`,
      );
      // Si vuelve al listado, no tiene que aparecer elegido.
      for (const { id, pendiente: otro } of this.filas()) {
        if (otro.servicioId === pendiente.servicioId && otro.periodo === pendiente.periodo) {
          this.cambiar(id, { elegido: false });
        }
      }
      this.pendientes.reload();
      // El botón que se usó desaparece: el foco pasa al título.
      this.elemento.nativeElement.querySelector<HTMLElement>('h1')?.focus();
      scrollTo({ top: 0 });
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }

  protected honorarioGuardado(conDiferencia: number): void {
    this.seGenero.set(false);
    this.aviso.set('Se guardó el honorario.');
    this.conDiferencia.set(conDiferencia);
    this.pendientes.reload();
  }

  protected async generar(evento: Event): Promise<void> {
    evento.preventDefault();
    this.aviso.set('');
    this.error.set('');
    const elegidas = this.elegidas();
    if (elegidas.some((fila) => fila.errorMonto || fila.errorFecha)) {
      this.error.set('Hay datos para corregir en los comprobantes elegidos.');
      afterNextRender(
        () =>
          this.elemento.nativeElement
            .querySelector<HTMLElement>('[data-elegido] [aria-invalid="true"]')
            ?.focus(),
        { injector: this.injector },
      );
      return;
    }
    this.generando.set(true);
    try {
      const rechazados = await this.api.generar(
        elegidas.map(({ pendiente, fechaEmision, monto, mantiene }) => ({
          servicioId: pendiente.servicioId,
          tipo: pendiente.tipo,
          periodo: pendiente.periodo,
          fechaEmision,
          monto: pendiente.montoEditable ? leerNumero(monto) : pendiente.monto,
          mantenerHonorario: mantiene,
        })),
      );
      const generados = elegidas.length - rechazados.length;
      if (generados) {
        this.seGenero.set(true);
        this.aviso.set(
          generados === 1 ? 'Se generó 1 comprobante.' : `Se generaron ${generados} comprobantes.`,
        );
      }
      this.error.set(rechazados.map(({ motivo }) => motivo).join('\n'));
      const quedaron = new Set(rechazados.map(({ pedido }) => idDe(pedido)));
      this.cambios.update((todos) => {
        const quedan = { ...todos };
        elegidas.filter(({ id }) => !quedaron.has(id)).forEach(({ id }) => delete quedan[id]);
        return quedan;
      });
      scrollTo({ top: 0 });
    } catch (error) {
      this.error.set(mensajeDeError(error));
    } finally {
      // También si se cortó a mitad de camino, porque algunos se pudieron generar.
      this.pendientes.reload();
      this.generando.set(false);
    }
  }

  private resumir(filas: { bloqueado: boolean; elegido: boolean }[]) {
    const elegibles = filas.filter((fila) => !fila.bloqueado);
    const elegidas = elegibles.filter((fila) => fila.elegido).length;
    return {
      elegibles: elegibles.length,
      todas: elegidas > 0 && elegidas === elegibles.length,
      algunas: elegidas > 0 && elegidas < elegibles.length,
    };
  }
}
