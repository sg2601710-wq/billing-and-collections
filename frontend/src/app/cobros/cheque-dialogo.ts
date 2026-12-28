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
import { applyWhen, FieldTree, form, FormField, FormRoot, required } from '@angular/forms/signals';
import { BancosApi } from '../bancos/bancos-api';
import { EmpresasApi } from '../empresas/empresas-api';
import { importe } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { Cheque, CobrosApi } from './cobros-api';

export type Accion =
  'depositar' | 'entregar' | 'volverAPendiente' | 'rechazar' | 'devolver' | 'quitarRechazo';

const TEXTOS: Record<Accion, { titulo: string; boton: string; aviso: string }> = {
  depositar: {
    titulo: 'Depositar cheque',
    boton: 'Registrar depósito',
    aviso: 'Se registró el depósito',
  },
  entregar: {
    titulo: 'Entregar cheque',
    boton: 'Registrar entrega',
    aviso: 'Se registró la entrega',
  },
  volverAPendiente: {
    titulo: 'Volver a pendiente de liquidación',
    boton: 'Volver a pendiente',
    aviso: 'Volvió a estar pendiente de liquidación',
  },
  rechazar: { titulo: 'Rechazar cheque', boton: 'Marcar rechazado', aviso: 'Se marcó rechazado' },
  devolver: {
    titulo: 'Devolver cheque rechazado',
    boton: 'Registrar devolución',
    aviso: 'Se registró la devolución',
  },
  quitarRechazo: {
    titulo: 'Quitar rechazo',
    boton: 'Quitar rechazo',
    aviso: 'Se quitó el rechazo',
  },
};

/** Pide los datos o la confirmación de un cambio en el cheque. Se abre al crearse. */
@Component({
  selector: 'app-cheque-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './cheque-dialogo.html',
})
export class ChequeDialogo {
  private readonly api = inject(CobrosApi);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly cheque = input.required<Cheque>();
  readonly accion = input.required<Accion>();
  /** Con el aviso para mostrar. */
  readonly guardado = output<string>();
  readonly cerrado = output<void>();

  protected readonly importe = importe;
  protected readonly bancos = inject(BancosApi).bancos;
  protected readonly empresas = inject(EmpresasApi).empresas;
  protected readonly textos = computed(() => TEXTOS[this.accion()]);
  protected readonly pideDestinatario = computed(
    () => this.accion() === 'entregar' || this.accion() === 'devolver',
  );
  protected readonly error = signal('');
  /** Cómo quedaría sin el rechazo. Null hasta que carga. */
  protected readonly sinRechazo = signal<Cheque | null>(null);
  /** Lo que ya se pagó por otro medio cambia lo que se vuelve a aplicar. */
  protected readonly cambiaElReparto = computed(() => {
    const { aplicaciones } = this.cheque();
    return JSON.stringify(aplicaciones) !== JSON.stringify(this.sinRechazo()?.aplicaciones);
  });

  private readonly datos = linkedSignal(() => ({
    bancoId: '',
    destinatario:
      this.cheque().destinatario ?? (this.accion() === 'devolver' ? this.cheque().empresa : ''),
    motivo: this.cheque().motivoEntrega ?? '',
  }));

  protected readonly formulario = form(
    this.datos,
    (campos) => {
      applyWhen(
        campos,
        () => this.accion() === 'depositar',
        ({ bancoId }) => required(bancoId, { message: 'Elegí el banco donde lo depositaste.' }),
      );
      applyWhen(
        campos,
        () => this.pideDestinatario(),
        ({ destinatario }) => required(destinatario, { message: 'Indicá a quién se lo diste.' }),
      );
      applyWhen(
        campos,
        () => this.accion() === 'entregar',
        ({ motivo }) => required(motivo, { message: 'Indicá por qué motivo lo entregaste.' }),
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
    afterNextRender(() => {
      this.dialogo().nativeElement.showModal();
      if (this.accion() === 'quitarRechazo') {
        this.api.proponerSinRechazo(this.cheque().id).then(
          (cheque) => this.sinRechazo.set(cheque),
          (error) => this.error.set(mensajeDeError(error)),
        );
      }
    });
  }

  protected mensaje(campo: FieldTree<string>): string | undefined {
    return campo().touched() ? campo().errors()[0]?.message : undefined;
  }

  private async guardar(): Promise<undefined> {
    this.error.set('');
    const { id, nroCheque } = this.cheque();
    const { bancoId, destinatario, motivo } = this.datos();
    const acciones: Record<Accion, () => Promise<void>> = {
      depositar: () => this.api.depositar(id, bancoId),
      entregar: () => this.api.entregar(id, destinatario, motivo),
      volverAPendiente: () => this.api.volverAPendiente(id),
      rechazar: () => this.api.rechazar(id),
      devolver: () => this.api.devolver(id, destinatario),
      quitarRechazo: () => this.api.quitarRechazo(id),
    };
    try {
      await acciones[this.accion()]();
      this.guardado.emit(`Cheque ${nroCheque}: ${this.textos().aviso.toLowerCase()}.`);
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }
}
