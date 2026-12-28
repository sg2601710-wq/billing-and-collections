import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { applyWhen, FieldTree, form, FormField, FormRoot, validate } from '@angular/forms/signals';
import { TipoComprobante } from '../honorarios/honorarios-api';
import { esImporteValido, leerNumero, numero } from '../formato';
import { esConfirmable, mensajeDeError } from '../mensaje-de-error';

/** Lo que se pide. El importe es texto para no perder decimales. */
export interface DatosDelImporte {
  importe: string;
  nroCertificado: string;
  tipo: string;
  nro: string;
  /** Se avisó de algo raro y se confirmó igual. */
  confirmada: boolean;
}

export interface PedidoDeImporte {
  titulo: string;
  boton: string;
  etiqueta: string;
  /** Importe que se propone. */
  inicial?: string;
  ayuda?: string;
  /** Pide el número de certificado de una retención, con este valor inicial. */
  certificado?: string;
  /** Pide el tipo y el número de otro comprobante, con este tipo inicial. */
  conDestino?: TipoComprobante;
  guardar: (datos: DatosDelImporte) => Promise<void>;
  /** Para mostrar después de guardar. */
  aviso: string;
}

/** Pide un importe para corregir un pago o una retención. Se abre al crearse. */
@Component({
  selector: 'app-importe-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './importe-dialogo.html',
})
export class ImporteDialogo {
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly pedido = input.required<PedidoDeImporte>();
  /** Con el aviso para mostrar. */
  readonly guardado = output<string>();
  readonly cerrado = output<void>();

  protected readonly error = signal('');
  /** Lo que hay que confirmar. Se descarta al cambiar los datos. */
  protected readonly advertencia = linkedSignal({
    source: () => this.datos(),
    computation: () => '',
  });
  protected readonly conCertificado = computed(() => this.pedido().certificado !== undefined);

  private readonly datos = linkedSignal(() => ({
    importe: this.pedido().inicial ? numero(this.pedido().inicial!, 2) : '',
    nroCertificado: this.pedido().certificado ?? '',
    tipo: this.pedido().conDestino ?? 'FACTURA',
    nro: '',
  }));

  protected readonly formulario = form(
    this.datos,
    (campos) => {
      validate(campos.importe, ({ value }) =>
        esImporteValido(value())
          ? undefined
          : {
              kind: 'numero',
              message: 'Ingresá un importe con hasta dos decimales, por ejemplo 1.500,50.',
            },
      );
      applyWhen(
        campos,
        () => !!this.pedido().conDestino,
        ({ nro }) =>
          validate(nro, ({ value }) =>
            value().trim()
              ? undefined
              : { kind: 'required', message: 'Ingresá el número del comprobante.' },
          ),
      );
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

  private async guardar(): Promise<undefined> {
    this.error.set('');
    const datos = this.datos();
    try {
      await this.pedido().guardar({
        ...datos,
        importe: leerNumero(datos.importe)!,
        confirmada: !!this.advertencia(),
      });
      this.guardado.emit(this.pedido().aviso);
      this.dialogo().nativeElement.close();
    } catch (error) {
      (esConfirmable(error) ? this.advertencia : this.error).set(mensajeDeError(error));
    }
  }
}
