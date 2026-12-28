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
import { Comprobante, titulo } from '../comprobantes/comprobantes-api';
import {
  aCentavos,
  deCentavos,
  esImporteValido,
  fechaCorta,
  hoy,
  importe,
  leerNumero,
  numero,
} from '../formato';
import { esConfirmable, mensajeDeError } from '../mensaje-de-error';
import { CobrosApi, Medio } from './cobros-api';

/** Registra un cobro y lo reparte entre los comprobantes de la empresa. Se abre al crearse. */
@Component({
  selector: 'app-cobro-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './cobro-dialogo.html',
})
export class CobroDialogo {
  private readonly api = inject(CobrosApi);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly empresaId = input.required<number>();
  readonly empresa = input.required<string>();
  /** Se propone como emisor del cheque. */
  readonly cuit = input<string | null>(null);
  /** Comprobante que se cubre primero. Sin elegido, se empieza por el más antiguo. */
  readonly elegido = input<number | null>(null);
  /** Con el aviso para mostrar. */
  readonly guardado = output<string>();
  readonly cerrado = output<void>();

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly titulo = titulo;
  protected readonly hoy = hoy();
  protected readonly bancos = inject(BancosApi).bancos;
  protected readonly error = signal('');
  /** Lo que hay que confirmar. Se descarta al cambiar los datos. */
  protected readonly advertencia = linkedSignal({
    source: () => this.datos(),
    computation: () => '',
  });
  /** Los que se pueden cobrar, en el mismo orden que el reparto. Null hasta que cargan. */
  protected readonly cobrables = signal<Comprobante[] | null>(null);
  protected readonly proponiendo = signal(false);
  /** Si se cambió a mano, no se vuelve a proponer solo. */
  private repartoManual = false;
  /** Descarta las respuestas de propuestas anteriores. */
  private turno = 0;

  private readonly datos = linkedSignal(() => ({
    medio: 'transferencia' as Medio,
    monto: '',
    fecha: this.hoy,
    nroOperacion: '',
    bancoOrigenId: '',
    bancoDestinoId: '',
    tipoCuenta: '',
    nroCheque: '',
    cuitEmisor: this.cuit() ?? '',
    descartar: false,
    reparto: [] as { id: number; importe: string; retencion: string; certificado: string }[],
  }));

  protected readonly formulario = form(
    this.datos,
    (campos) => {
      required(campos.monto, { message: 'Ingresá el importe recibido.' });
      this.esImporte(campos.monto);
      required(campos.fecha, { message: 'Indicá la fecha del cobro.' });
      applyWhen(
        campos,
        ({ valueOf }) => valueOf(campos.medio) === 'transferencia',
        (transferencia) => {
          required(transferencia.nroOperacion, { message: 'Ingresá el número de operación.' });
          required(transferencia.bancoOrigenId, { message: 'Elegí el banco de origen.' });
          required(transferencia.bancoDestinoId, { message: 'Elegí el banco de destino.' });
          required(transferencia.tipoCuenta, { message: 'Elegí el tipo de cuenta.' });
        },
      );
      applyWhen(
        campos,
        ({ valueOf }) => valueOf(campos.medio) === 'cheque',
        (cheque) => {
          required(cheque.nroCheque, { message: 'Ingresá el número de cheque.' });
          required(cheque.cuitEmisor, { message: 'Ingresá el CUIT de quien emitió el cheque.' });
          required(cheque.bancoOrigenId, { message: 'Elegí el banco del cheque.' });
        },
      );
      applyEach(campos.reparto, (parte) => {
        this.esImporte(parte.importe);
        this.esImporte(parte.retencion);
      });
    },
    {
      submission: {
        action: () => this.guardar(),
        onInvalid: (campos) => campos().errorSummary()[0]?.fieldTree().focusBoundControl(),
      },
    },
  );

  /** En centavos. Es negativo si se aplica más de lo recibido, y null si falta el importe. */
  protected readonly sinAplicar = computed(() => {
    const { monto, reparto } = this.datos();
    const recibido = leerNumero(monto);
    return recibido === null
      ? null
      : reparto.reduce(
          (resto, parte) => resto - aCentavos(leerNumero(parte.importe) ?? '0'),
          aCentavos(recibido),
        );
  });

  constructor() {
    afterNextRender(() => {
      this.dialogo().nativeElement.showModal();
      this.proponer();
    });
  }

  protected mensaje(campo: FieldTree<string>): string | undefined {
    return campo().touched() ? campo().errors()[0]?.message : undefined;
  }

  protected enPesos(centavos: number): string {
    return importe(deCentavos(Math.abs(centavos)));
  }

  protected cambioElMonto(): void {
    if (!this.repartoManual) {
      this.proponer();
    }
  }

  protected cambioElReparto(): void {
    this.repartoManual = true;
    this.turno++;
    this.proponiendo.set(false);
  }

  protected dejarComoAnticipo(): void {
    this.cambioElReparto();
    this.vaciarReparto();
  }

  /** El orden y los importes los decide el backend. */
  protected async proponer(): Promise<void> {
    this.repartoManual = false;
    this.error.set('');
    this.vaciarReparto();
    const turno = ++this.turno;
    this.proponiendo.set(true);
    try {
      const propuestas = await this.api.proponer(
        this.empresaId(),
        leerNumero(this.datos().monto) ?? '0',
        this.elegido(),
      );
      if (turno !== this.turno) {
        return;
      }
      // La propuesta cambia los importes, pero conserva las retenciones que ya se escribieron.
      const retenciones = new Map(this.datos().reparto.map((parte) => [parte.id, parte]));
      this.cobrables.set(propuestas.map(({ comprobante }) => comprobante));
      this.datos.update((datos) => ({
        ...datos,
        reparto: propuestas.map(({ comprobante, importe }) => ({
          id: comprobante.id!,
          importe: aCentavos(importe) > 0 ? numero(importe, 2) : '',
          retencion: retenciones.get(comprobante.id!)?.retencion ?? '',
          certificado: retenciones.get(comprobante.id!)?.certificado ?? '',
        })),
      }));
    } catch (error) {
      if (turno === this.turno) {
        this.error.set(mensajeDeError(error));
      }
    } finally {
      if (turno === this.turno) {
        this.proponiendo.set(false);
      }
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

  private vaciarReparto(): void {
    this.datos.update((datos) => ({
      ...datos,
      reparto: datos.reparto.map((parte) => ({ ...parte, importe: '' })),
    }));
  }

  private esImporte(campo: SchemaPath<string>): void {
    validate(campo, ({ value }) =>
      !value().trim() || esImporteValido(value())
        ? undefined
        : {
            kind: 'numero',
            message: 'Ingresá un importe con hasta dos decimales, por ejemplo 1.500,50.',
          },
    );
  }

  private async guardar(): Promise<undefined> {
    this.error.set('');
    const { medio, fecha, reparto, monto, descartar, bancoOrigenId, ...datos } = this.datos();
    const { nroOperacion, bancoDestinoId, tipoCuenta, nroCheque, cuitEmisor } = datos;
    const recibido = leerNumero(monto)!;
    const sinAplicar = this.sinAplicar()!;
    const aplicaciones = Object.fromEntries(
      reparto
        .map(({ id, importe }) => [id, leerNumero(importe) ?? '0'] as const)
        .filter(([, importe]) => aCentavos(importe) > 0),
    );
    const retenciones = Object.fromEntries(
      reparto
        .filter(({ retencion }) => aCentavos(leerNumero(retencion) ?? '0') > 0)
        .map(({ id, retencion, certificado }) => [
          id,
          {
            importe: leerNumero(retencion)!,
            nroCertificado: certificado,
            confirmada: !!this.advertencia(),
          },
        ]),
    );
    const cobro = {
      fecha,
      monto: recibido,
      reparto: { aplicaciones, retenciones, descartar: descartar && sinAplicar > 0 },
    };
    const porMedio = {
      efectivo: cobro,
      transferencia: { ...cobro, nroOperacion, bancoOrigenId, bancoDestinoId, tipoCuenta },
      cheque: { ...cobro, nroCheque, cuitEmisor, bancoOrigenId },
    };
    const nombres = {
      efectivo: 'el cobro en efectivo',
      transferencia: 'la transferencia',
      cheque: 'el cheque',
    };
    try {
      await this.api.registrar(this.empresaId(), medio, porMedio[medio]);
      const anticipo =
        sinAplicar <= 0
          ? ''
          : descartar
            ? ` Se descartaron ${this.enPesos(sinAplicar)}.`
            : ` Quedan ${this.enPesos(sinAplicar)} como anticipo de la empresa.`;
      this.guardado.emit(
        `Se registró ${nombres[medio]} de «${this.empresa()}» por ${importe(recibido)}.${anticipo}`,
      );
      this.dialogo().nativeElement.close();
    } catch (error) {
      (esConfirmable(error) ? this.advertencia : this.error).set(mensajeDeError(error));
    }
  }
}
