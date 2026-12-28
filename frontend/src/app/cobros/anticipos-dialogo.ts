import {
  afterNextRender,
  Component,
  ElementRef,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { applyEach, FieldTree, form, FormField, FormRoot, validate } from '@angular/forms/signals';
import { Comprobante, titulo } from '../comprobantes/comprobantes-api';
import { aCentavos, esImporteValido, fechaCorta, importe, leerNumero, numero } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { Anticipo, CobrosApi } from './cobros-api';

/** Aplica uno o varios anticipos a un comprobante. Se abre al crearse. */
@Component({
  selector: 'app-anticipos-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './anticipos-dialogo.html',
})
export class AnticiposDialogo {
  private readonly api = inject(CobrosApi);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  readonly comprobante = input.required<Comprobante>();
  /** Con el aviso para mostrar. */
  readonly guardado = output<string>();
  readonly cerrado = output<void>();

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly titulo = titulo;
  protected readonly error = signal('');
  protected readonly reducido = signal(false);
  /** Null hasta que cargan. */
  protected readonly anticipos = signal<Anticipo[] | null>(null);
  /** Lugares en la lista, en el orden en que se eligieron. Si sobra, se reduce desde el último (RF-018). */
  private elegidos: number[] = [];

  private readonly datos = signal({ usos: [] as { importe: string }[] });
  protected readonly formulario = form(
    this.datos,
    (campos) =>
      applyEach(campos.usos, (uso) =>
        validate(uso.importe, ({ value }) =>
          !value().trim() || esImporteValido(value())
            ? undefined
            : {
                kind: 'numero',
                message: 'Ingresá un importe con hasta dos decimales, por ejemplo 1.500,50.',
              },
        ),
      ),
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
      this.api.anticipos(this.comprobante()).then(
        (anticipos) => {
          this.datos.set({ usos: anticipos.map(() => ({ importe: '' })) });
          this.anticipos.set(anticipos);
        },
        (error) => this.error.set(mensajeDeError(error)),
      );
    });
  }

  protected mensaje(campo: FieldTree<string>): string | undefined {
    return campo().touched() ? campo().errors()[0]?.message : undefined;
  }

  protected cambio(indice: number, texto: string): void {
    this.reducido.set(false);
    if (!texto.trim()) {
      this.elegidos = this.elegidos.filter((elegido) => elegido !== indice);
    } else if (!this.elegidos.includes(indice)) {
      this.elegidos.push(indice);
    }
  }

  private async guardar(): Promise<undefined> {
    this.error.set('');
    const { usos } = this.datos();
    this.elegidos = this.elegidos.filter(
      (indice) => aCentavos(leerNumero(usos[indice].importe) ?? '0') > 0,
    );
    if (!this.elegidos.length) {
      this.error.set('Ingresá cuánto usar de algún anticipo.');
      return;
    }
    try {
      const reducidos = await this.api.aplicarAnticipos(
        this.comprobante(),
        this.elegidos.map((indice) => ({
          origen: this.anticipos()![indice].origen,
          importe: leerNumero(usos[indice].importe)!,
        })),
      );
      if (reducidos) {
        this.datos.set({
          usos: usos.map((uso, indice) => {
            const reducido = reducidos[this.elegidos.indexOf(indice)];
            return reducido === undefined
              ? uso
              : { importe: aCentavos(reducido) > 0 ? numero(reducido, 2) : '' };
          }),
        });
        this.reducido.set(true);
        return;
      }
      this.guardado.emit(`Se aplicó el anticipo a «${titulo(this.comprobante())}».`);
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }
}
