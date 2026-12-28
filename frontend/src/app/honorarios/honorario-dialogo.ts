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
import { FieldTree, form, FormField, FormRoot, required, validate } from '@angular/forms/signals';
import { fecha, hoy, importe, leerNumero, numero } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import {
  CambioDeHonorario,
  DatosDeHonorario,
  delTipo,
  Honorario,
  HonorariosApi,
  TipoComprobante,
} from './honorarios-api';

/** Carga o corrección en dos pasos: completar los datos y revisar el cambio antes de guardar. */
@Component({
  selector: 'app-honorario-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './honorario-dialogo.html',
})
export class HonorarioDialogo {
  private readonly api = inject(HonorariosApi);
  private readonly injector = inject(Injector);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');
  private readonly titulo = viewChild.required<ElementRef<HTMLElement>>('titulo');

  /** Dirección de los honorarios de ese tipo de comprobante. */
  readonly url = input.required<string>();
  readonly tipo = input.required<TipoComprobante>();
  /** Sin honorario, se carga uno nuevo. */
  readonly honorario = input<Honorario>();
  /** Fecha que se propone para uno nuevo. */
  readonly proximoAjuste = input<string | null>(null);
  /** Con la cantidad de comprobantes ya generados que quedaron con otro importe. */
  readonly guardado = output<number>();
  readonly cerrado = output<void>();

  protected readonly fecha = fecha;
  protected readonly importe = importe;
  protected readonly error = signal('');
  /** Cambio calculado, mientras se revisa antes de guardar. */
  protected readonly cambio = signal<CambioDeHonorario | null>(null);
  protected readonly tituloDelPaso = computed(() => {
    if (this.cambio()) {
      return `Revisar honorario ${delTipo(this.tipo())}`;
    }
    return `${this.honorario() ? 'Corregir' : 'Cargar'} honorario ${delTipo(this.tipo())}`;
  });

  private readonly datos = linkedSignal(() => {
    const honorario = this.honorario();
    return {
      fechaDesde: honorario?.fechaDesde ?? this.proximoAjuste() ?? '',
      forma: honorario?.porcentaje ? 'porcentaje' : 'importe',
      valor: honorario ? numero(honorario.porcentaje ?? honorario.monto) : '',
      fechaRegistro: hoy(),
    };
  });

  protected readonly formulario = form(
    this.datos,
    (campos) => {
      required(campos.fechaDesde, { message: 'Indicá desde qué fecha rige.' });
      validate(campos.valor, ({ value }) =>
        leerNumero(value()) === null
          ? {
              kind: 'numero',
              message: 'Ingresá un número. Usá coma para los decimales, por ejemplo 1.500,50.',
            }
          : undefined,
      );
      required(campos.fechaRegistro, { message: 'Indicá la fecha de registro.' });
    },
    {
      submission: {
        action: () => (this.cambio() ? this.guardar() : this.revisar()),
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

  protected volver(): void {
    this.error.set('');
    this.cambio.set(null);
    this.enfocarTitulo();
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

  private async revisar(): Promise<undefined> {
    this.error.set('');
    try {
      this.cambio.set(await this.api.calcular(this.url(), this.honorario(), this.aEnviar()));
      this.enfocarTitulo();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }

  private async guardar(): Promise<undefined> {
    this.error.set('');
    try {
      this.guardado.emit(await this.api.guardar(this.url(), this.honorario(), this.aEnviar()));
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }

  private aEnviar(): DatosDeHonorario {
    const { fechaDesde, forma, valor, fechaRegistro } = this.datos();
    const numeroLeido = leerNumero(valor);
    return {
      fechaDesde,
      fechaRegistro,
      monto: forma === 'importe' ? numeroLeido : null,
      porcentaje: forma === 'porcentaje' ? numeroLeido : null,
    };
  }

  /** Al cambiar de paso desaparece lo que tenía el foco. */
  private enfocarTitulo(): void {
    afterNextRender(() => this.titulo().nativeElement.focus(), { injector: this.injector });
  }
}
