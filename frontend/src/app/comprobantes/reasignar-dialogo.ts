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
import { EmpresasApi } from '../empresas/empresas-api';
import { esConfirmable, mensajeDeError } from '../mensaje-de-error';
import { ServiciosApi } from '../servicios/servicios-api';
import { Comprobante, ComprobantesApi, titulo } from './comprobantes-api';

/** Pasa un comprobante a otra empresa o a otro servicio. Se abre al crearse. */
@Component({
  selector: 'app-reasignar-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './reasignar-dialogo.html',
})
export class ReasignarDialogo {
  private readonly api = inject(ComprobantesApi);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly comprobante = input.required<Comprobante>();
  /** Con el id de la empresa de destino. */
  readonly guardado = output<number>();
  readonly cerrado = output<void>();

  protected readonly titulo = titulo;
  protected readonly empresas = inject(EmpresasApi).empresas;
  /** Un trabajo eventual pasa entero. */
  protected readonly eventual = computed(() => this.comprobante().periodo === null);
  protected readonly error = signal('');
  /** Lo que hay que confirmar. Se descarta al cambiar los datos. */
  protected readonly advertencia = linkedSignal({
    source: () => this.datos(),
    computation: () => '',
  });

  private readonly datos = linkedSignal(() => ({
    empresaId: String(this.comprobante().empresaId),
    servicioId: '',
  }));
  private readonly servicios = inject(ServiciosApi).listar(() => this.datos().empresaId);
  protected readonly mensuales = computed(() =>
    this.servicios.hasValue()
      ? this.servicios
          .value()
          .filter(({ esEventual, id }) => !esEventual && id !== this.comprobante().servicioId)
      : [],
  );

  protected readonly formulario = form(
    this.datos,
    (campos) =>
      applyWhen(
        campos,
        () => !this.eventual(),
        ({ servicioId }) => required(servicioId, { message: 'Elegí el servicio.' }),
      ),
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

  /** El servicio elegido era de la otra empresa. */
  protected cambioLaEmpresa(): void {
    this.formulario.servicioId().value.set('');
  }

  private async guardar(): Promise<undefined> {
    this.error.set('');
    const { empresaId, servicioId } = this.datos();
    try {
      await this.api.reasignar(this.comprobante(), {
        empresaId: Number(empresaId),
        servicioId: this.eventual() ? null : Number(servicioId),
        confirmada: !!this.advertencia(),
      });
      this.guardado.emit(Number(empresaId));
      this.dialogo().nativeElement.close();
    } catch (error) {
      (esConfirmable(error) ? this.advertencia : this.error).set(mensajeDeError(error));
    }
  }
}
