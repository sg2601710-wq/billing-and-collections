import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  inject,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { FieldTree, form, FormField, FormRoot, required } from '@angular/forms/signals';
import { mensajeDeError } from '../mensaje-de-error';
import { Registro, RegistrosApi, Tipo } from './registros-api';

/** Carga o corrección de una descripción o una orden de compra. Se abre al crearse. */
@Component({
  selector: 'app-registro-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './registro-dialogo.html',
})
export class RegistroDialogo {
  private readonly api = inject(RegistrosApi);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly urlDelServicio = input.required<string>();
  readonly tipo = input.required<Tipo>();
  /** Sin registro, se agrega uno nuevo. */
  readonly registro = input<Registro>();
  /** Texto que se propone al agregar. */
  readonly propuesta = input('');
  readonly guardado = output<void>();
  readonly cerrado = output<void>();

  protected readonly esOrden = computed(() => this.tipo() === 'ordenes-de-compra');
  protected readonly titulo = computed(
    () =>
      (this.registro() ? 'Corregir ' : 'Agregar ') +
      (this.esOrden() ? 'orden de compra' : 'descripción'),
  );
  protected readonly error = signal('');

  private readonly datos = linkedSignal(() => ({
    texto: this.registro()?.texto ?? this.propuesta(),
    periodoDesde: this.registro()?.periodoDesde ?? '',
    periodoHasta: this.registro()?.periodoHasta ?? '',
  }));

  protected readonly formulario = form(
    this.datos,
    (campos) => {
      required(campos.texto, {
        message: () =>
          this.esOrden() ? 'Ingresá el número de la orden.' : 'Escribí la descripción.',
      });
      required(campos.periodoDesde, { message: 'Indicá desde qué mes rige.' });
    },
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

  protected mensaje(campo: FieldTree<string>): string | undefined {
    return campo().touched() ? campo().errors()[0]?.message : undefined;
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
    const { texto, periodoDesde, periodoHasta } = this.datos();
    try {
      await this.api.guardar(this.urlDelServicio(), this.registro()?.periodoDesde, {
        tipo: this.tipo(),
        texto,
        periodoDesde,
        periodoHasta: periodoHasta || null,
      });
      this.guardado.emit();
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }
}
