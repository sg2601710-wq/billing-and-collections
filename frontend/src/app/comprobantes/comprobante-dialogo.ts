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
import {
  applyWhen,
  FieldTree,
  form,
  FormField,
  FormRoot,
  pattern,
  required,
  SchemaPath,
  validate,
} from '@angular/forms/signals';
import { leerNumero, numero } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { Comprobante, ComprobantesApi } from './comprobantes-api';

/** Completa o corrige un comprobante, o genera el de un trabajo eventual. Se puede guardar incompleto. Se abre al crearse. */
@Component({
  selector: 'app-comprobante-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './comprobante-dialogo.html',
})
export class ComprobanteDialogo {
  private readonly api = inject(ComprobantesApi);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly comprobante = input.required<Comprobante>();
  readonly titulo = input.required<string>();
  /** Permite elegir entre factura y recibo. Sirve solo al generar. */
  readonly eligeTipo = input(false);
  readonly guardado = output<Comprobante>();
  readonly cerrado = output<void>();

  protected readonly esFactura = computed(() => this.datos().tipo === 'FACTURA');
  protected readonly error = signal('');

  private readonly datos = linkedSignal(() => {
    const { tipo, nro, fechaEmision, descripcion, montoSinIva, montoTotal, observacion } =
      this.comprobante();
    return {
      tipo,
      nro: nro ?? '',
      fechaEmision,
      sinIva: montoSinIva ? numero(montoSinIva) : '',
      total: montoTotal ? numero(montoTotal) : '',
      descripcion: descripcion ?? '',
      observacion: observacion ?? '',
    };
  });

  protected readonly formulario = form(
    this.datos,
    (campos) => {
      pattern(campos.nro, /^\s*\d*\s*$/, {
        message: 'El número lleva solo cifras, por ejemplo 6261.',
      });
      required(campos.fechaEmision, { message: 'Indicá la fecha de emisión.' });
      applyWhen(
        campos,
        () => this.esFactura(),
        ({ sinIva }) => this.esImporte(sinIva),
      );
      this.esImporte(campos.total);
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

  /** El total anterior ya no corresponde. El nuevo se puede reemplazar por el de ARCA. */
  protected async calcularTotal(sinIva: string): Promise<void> {
    const total = this.formulario.total().value;
    total.set('');
    const neto = leerNumero(sinIva);
    if (neto === null) {
      return;
    }
    // Si falla queda vacío y se calcula al guardar.
    const calculado = await this.api.totalConIva(neto).catch(() => '');
    // Mientras respondía se pudo cambiar el neto o el tipo, o escribir el total.
    if (calculado && this.esFactura() && leerNumero(this.datos().sinIva) === neto && !total()) {
      total.set(numero(calculado));
    }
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

  private esImporte(campo: SchemaPath<string>): void {
    validate(campo, ({ value }) =>
      value().trim() && leerNumero(value()) === null
        ? {
            kind: 'numero',
            message: 'Ingresá un número. Usá coma para los decimales, por ejemplo 1.500,50.',
          }
        : undefined,
    );
  }

  private async guardar(): Promise<undefined> {
    this.error.set('');
    const { tipo, nro, fechaEmision, sinIva, total, descripcion, observacion } = this.datos();
    try {
      const guardado = await this.api.guardar(this.comprobante(), tipo, {
        nro,
        fechaEmision,
        descripcion,
        montoSinIva: this.esFactura() ? leerNumero(sinIva) : null,
        montoTotal: leerNumero(total),
        observacion,
      });
      this.guardado.emit(guardado);
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }
}
