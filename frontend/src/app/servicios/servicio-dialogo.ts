import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  inject,
  Injector,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { form, FormField, FormRoot, required } from '@angular/forms/signals';
import { mensajeDeError } from '../mensaje-de-error';
import { Servicio, ServiciosApi, Vigencia } from './servicios-api';

/** Los campos vacíos del formulario son textos vacíos, no null. */
interface Periodo {
  tipoComprobante: NonNullable<Vigencia['tipoComprobante']> | '';
  periodoDesde: string;
  periodoHasta: string;
}

// Un objeto nuevo cada vez: el formulario distingue los períodos por su identidad.
function periodoVacio(): Periodo {
  return { tipoComprobante: '', periodoDesde: '', periodoHasta: '' };
}

/** Formulario de alta y modificación. Se abre al crearse y avisa al cerrarse. */
@Component({
  selector: 'app-servicio-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './servicio-dialogo.html',
})
export class ServicioDialogo {
  private readonly api = inject(ServiciosApi);
  private readonly injector = inject(Injector);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly empresaId = input.required<string>();
  readonly empresaEventual = input.required<boolean>();
  /** Sin servicio, se registra uno nuevo. */
  readonly servicio = input<Servicio>();
  readonly guardado = output<Servicio>();
  readonly cerrado = output<void>();

  protected readonly error = signal('');
  /** Una empresa eventual solo conserva como permanentes los servicios que ya lo eran. */
  protected readonly soloEventual = computed(
    () => this.empresaEventual() && (this.servicio()?.esEventual ?? true),
  );
  protected readonly borraPeriodos = computed(
    () => this.datos().esEventual && !!this.servicio()?.vigencias.length,
  );
  private readonly datos = linkedSignal(() => {
    const periodos = (this.servicio()?.vigencias ?? []).map((vigencia): Periodo => ({
      tipoComprobante: vigencia.tipoComprobante ?? '',
      periodoDesde: vigencia.periodoDesde ?? '',
      periodoHasta: vigencia.periodoHasta ?? '',
    }));
    return {
      nombre: this.servicio()?.nombre ?? '',
      esEventual: this.servicio()?.esEventual ?? this.empresaEventual(),
      // Siempre hay al menos un período para completar; los vacíos no se guardan.
      periodos: periodos.length ? periodos : [periodoVacio()],
    };
  });

  protected readonly formulario = form(
    this.datos,
    (campos) => required(campos.nombre, { message: 'Ingresá el nombre del servicio.' }),
    {
      submission: {
        action: () => this.guardar(),
        onInvalid: (campos) => campos().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  constructor() {
    afterNextRender(() => this.dialogo().nativeElement.showModal());
  }

  protected agregarPeriodo(): void {
    this.formulario.periodos().value.update((periodos) => [...periodos, periodoVacio()]);
    this.enfocarPeriodo(this.formulario.periodos.length - 1);
  }

  protected quitarPeriodo(indice: number): void {
    this.formulario.periodos().value.update((periodos) => periodos.filter((_, i) => i !== indice));
    this.formulario.periodos().markAsDirty();
    this.enfocarPeriodo(Math.max(indice - 1, 0));
  }

  private enfocarPeriodo(indice: number): void {
    afterNextRender(() => this.formulario.periodos[indice].tipoComprobante().focusBoundControl(), {
      injector: this.injector,
    });
  }

  protected cancelar(evento: Event): void {
    evento.preventDefault();
    if (this.formulario().submitting()) {
      return;
    }
    if (!this.formulario().dirty() || confirm('¿Descartar los cambios sin guardar?')) {
      this.dialogo().nativeElement.close();
    }
  }

  private async guardar(): Promise<undefined> {
    this.error.set('');
    const { nombre, esEventual, periodos } = this.datos();
    const vigencias = periodos
      .map((periodo): Vigencia => ({
        tipoComprobante: periodo.tipoComprobante || null,
        periodoDesde: periodo.periodoDesde || null,
        periodoHasta: periodo.periodoHasta || null,
      }))
      .filter((v) => v.tipoComprobante || v.periodoDesde || v.periodoHasta);
    try {
      const guardado = await this.api.guardar(this.empresaId(), this.servicio()?.id, {
        nombre,
        esEventual,
        vigencias: esEventual ? [] : vigencias,
      });
      this.guardado.emit(guardado);
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }
}
