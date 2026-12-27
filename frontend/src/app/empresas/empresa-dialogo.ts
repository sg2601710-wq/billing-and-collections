import {
  afterNextRender,
  Component,
  ElementRef,
  inject,
  Injector,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import {
  applyEach,
  FieldTree,
  form,
  FormField,
  FormRoot,
  pattern,
  required,
} from '@angular/forms/signals';
import { mensajeDeError } from '../mensaje-de-error';
import { Empresa, EmpresaGuardada, EmpresasApi } from './empresas-api';

/** Formulario de alta y modificación. Se abre al crearse y avisa al cerrarse. */
@Component({
  selector: 'app-empresa-dialogo',
  imports: [FormField, FormRoot],
  templateUrl: './empresa-dialogo.html',
})
export class EmpresaDialogo {
  private readonly api = inject(EmpresasApi);
  private readonly injector = inject(Injector);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');

  /** Sin empresa, se registra una nueva. */
  readonly empresa = input<Empresa>();
  readonly guardada = output<EmpresaGuardada>();
  readonly cerrada = output<void>();

  protected readonly error = signal('');
  private readonly datos = linkedSignal(() => ({
    nombre: this.empresa()?.nombre ?? '',
    cuit: this.empresa()?.cuit ?? '',
    // Siempre hay al menos un renglón para escribir; los vacíos no se guardan.
    correos: this.empresa()?.emails.length ? this.empresa()!.emails : [''],
    esEventual: this.empresa()?.esEventual ?? false,
  }));

  protected readonly formulario = form(
    this.datos,
    (campos) => {
      required(campos.nombre, { message: 'Ingresá el nombre de la empresa.' });
      pattern(campos.cuit, /^\s*(\d{2}-?\d{8}-?\d)?\s*$/, {
        message: 'El CUIT debe tener 11 números, por ejemplo 30-12345678-9.',
      });
      applyEach(campos.correos, (correo) => {
        pattern(correo, /^\s*([^\s@]+@[^\s@]+\.[^\s@]+)?\s*$/, {
          message: 'El correo no es válido. Revisalo, por ejemplo nombre@empresa.com.',
        });
      });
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

  protected mostrarError(campo: FieldTree<string>): boolean {
    return campo().touched() && campo().invalid();
  }

  protected agregarCorreo(): void {
    this.formulario.correos().value.update((correos) => [...correos, '']);
    this.enfocarCorreo(this.formulario.correos.length - 1);
  }

  protected quitarCorreo(indice: number): void {
    this.formulario.correos().value.update((correos) => correos.filter((_, i) => i !== indice));
    this.formulario.correos().markAsDirty();
    this.enfocarCorreo(Math.max(indice - 1, 0));
  }

  private enfocarCorreo(indice: number): void {
    afterNextRender(() => this.formulario.correos[indice]().focusBoundControl(), {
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
    const { nombre, cuit, correos, esEventual } = this.datos();
    try {
      const guardada = await this.api.guardar(this.empresa()?.id, {
        nombre,
        cuit,
        esEventual,
        emails: correos.filter((correo) => correo.trim()),
      });
      this.guardada.emit(guardada);
      this.dialogo().nativeElement.close();
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }
}
