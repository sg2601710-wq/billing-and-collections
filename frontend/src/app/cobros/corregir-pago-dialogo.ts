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
  applyEach,
  applyWhen,
  FieldTree,
  form,
  FormField,
  FormRoot,
  required,
  SchemaPath,
  validate,
} from '@angular/forms/signals';
import { BancosApi } from '../bancos/bancos-api';
import { aCentavos, deCentavos, esImporteValido, importe, leerNumero, numero } from '../formato';
import { esConfirmable, mensajeDeError } from '../mensaje-de-error';
import { CobrosApi, Pago } from './cobros-api';

/** Corrige los datos de un pago. Se abre al crearse, con los bancos ya cargados. */
@Component({
  selector: 'app-corregir-pago-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './corregir-pago-dialogo.html',
})
export class CorregirPagoDialogo {
  private readonly api = inject(CobrosApi);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly pago = input.required<Pago>();
  readonly guardado = output<void>();
  readonly cerrado = output<void>();

  protected readonly importe = importe;
  protected readonly bancos = inject(BancosApi).bancos;
  protected readonly error = signal('');
  /** Lo que hay que confirmar. Se descarta al cambiar los datos. */
  protected readonly advertencia = linkedSignal({
    source: () => this.datos(),
    computation: () => '',
  });

  private readonly datos = linkedSignal(() => {
    const pago = this.pago();
    return {
      fecha: pago.fecha,
      monto: numero(pago.monto, 2),
      nroOperacion: pago.nroOperacion ?? '',
      bancoOrigen: pago.bancoOrigen ?? '',
      bancoDestino: pago.bancoDestino ?? '',
      tipoCuenta: pago.tipoCuenta ?? '',
      nroCheque: pago.nroCheque ?? '',
      cuitEmisor: pago.cuitEmisor ?? '',
      aplicaciones: pago.aplicaciones.map(({ importe }) => ({ importe: numero(importe, 2) })),
    };
  });

  /** En centavos, lo que el importe nuevo no alcanza a cubrir con el reparto actual. */
  protected readonly falta = computed(() => {
    const { monto, aplicaciones } = this.datos();
    const nuevo = leerNumero(monto);
    return nuevo === null
      ? 0
      : aplicaciones.reduce(
          (total, parte) => total + aCentavos(leerNumero(parte.importe) ?? '0'),
          -aCentavos(nuevo),
        );
  });
  /** Hay que elegir de qué comprobantes sacar. */
  protected readonly hayQueElegir = computed(() => {
    const nuevo = leerNumero(this.datos().monto);
    const cubierto = this.pago().aplicaciones.reduce(
      (total, parte) => total + aCentavos(parte.importe),
      0,
    );
    return this.pago().aplicaciones.length > 1 && nuevo !== null && aCentavos(nuevo) < cubierto;
  });

  protected readonly formulario = form(
    this.datos,
    (campos) => {
      required(campos.fecha, { message: 'Indicá la fecha.' });
      this.esImporte(campos.monto);
      applyEach(campos.aplicaciones, (parte) => this.esImporte(parte.importe));
      applyWhen(
        campos,
        () => this.pago().tipo === 'transferencia',
        ({ nroOperacion }) =>
          required(nroOperacion, { message: 'Ingresá el número de operación.' }),
      );
      applyWhen(
        campos,
        () => this.pago().tipo === 'cheque',
        ({ nroCheque, cuitEmisor }) => {
          required(nroCheque, { message: 'Ingresá el número de cheque.' });
          required(cuitEmisor, { message: 'Ingresá el CUIT de quien emitió el cheque.' });
        },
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

  protected enPesos(centavos: number): string {
    return importe(deCentavos(centavos));
  }

  private esImporte(campo: SchemaPath<string>): void {
    validate(campo, ({ value }) =>
      esImporteValido(value())
        ? undefined
        : {
            kind: 'numero',
            message: 'Ingresá un importe con hasta dos decimales, por ejemplo 1.500,50.',
          },
    );
  }

  private idDelBanco(nombre: string): string {
    const banco = this.bancos.hasValue()
      ? this.bancos.value().find((otro) => otro.nombre === nombre)
      : undefined;
    return banco ? String(banco.id) : '';
  }

  private async guardar(): Promise<undefined> {
    this.error.set('');
    const { monto, aplicaciones, bancoOrigen, bancoDestino, tipoCuenta, ...datos } = this.datos();
    const elegidas = this.hayQueElegir()
      ? aplicaciones.map((parte) => leerNumero(parte.importe)!)
      : this.pago().aplicaciones.map((parte) => parte.importe);
    try {
      await this.api.corregirPago(this.pago().id, {
        ...datos,
        monto: leerNumero(monto)!,
        aplicaciones: elegidas,
        bancoOrigenId: this.idDelBanco(bancoOrigen),
        bancoDestinoId: this.idDelBanco(bancoDestino),
        tipoCuenta: tipoCuenta || null,
        confirmada: !!this.advertencia(),
      });
      this.guardado.emit();
      this.dialogo().nativeElement.close();
    } catch (error) {
      (esConfirmable(error) ? this.advertencia : this.error).set(mensajeDeError(error));
    }
  }
}
