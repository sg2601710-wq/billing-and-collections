import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  inject,
  Injector,
  signal,
  viewChild,
} from '@angular/core';
import { mensajeDeError } from '../mensaje-de-error';
import { EmpresaDialogo } from './empresa-dialogo';
import { Empresa, EmpresasApi } from './empresas-api';

function sinTildes(texto: string): string {
  return texto.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
}

@Component({
  selector: 'app-empresas',
  imports: [EmpresaDialogo],
  templateUrl: './empresas.html',
})
export class Empresas {
  private readonly api = inject(EmpresasApi);
  private readonly injector = inject(Injector);
  private readonly confirmacion = viewChild.required<ElementRef<HTMLDialogElement>>('confirmacion');

  protected readonly listado = this.api.empresas;
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.listado.error()));
  protected readonly todas = computed(() =>
    this.listado.hasValue()
      ? [...this.listado.value()].sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
      : [],
  );

  protected readonly busqueda = signal('');
  protected readonly visibles = computed(() => {
    const texto = sinTildes(this.busqueda().trim());
    const numeros = texto.replaceAll('-', '');
    return this.todas().filter(
      (empresa) =>
        sinTildes(empresa.nombre).includes(texto) ||
        (/^\d+$/.test(numeros) && empresa.cuit?.replaceAll('-', '').includes(numeros)),
    );
  });

  protected readonly aviso = signal('');
  /** Empresa del formulario abierto, «nueva» para un alta o null si está cerrado. */
  protected readonly enEdicion = signal<Empresa | 'nueva' | null>(null);

  protected readonly aEliminar = signal<Empresa | null>(null);
  protected readonly eliminando = signal(false);
  protected readonly errorAlEliminar = signal('');

  protected abrirFormulario(empresa: Empresa | 'nueva'): void {
    this.aviso.set('');
    this.enEdicion.set(empresa);
  }

  protected pedirConfirmacion(empresa: Empresa): void {
    this.aviso.set('');
    this.errorAlEliminar.set('');
    this.aEliminar.set(empresa);
    // Se abre con el contenido ya dibujado, para que el foco quede en «Cancelar».
    afterNextRender(() => this.confirmacion().nativeElement.showModal(), {
      injector: this.injector,
    });
  }

  protected async eliminar(empresa: Empresa): Promise<void> {
    this.eliminando.set(true);
    this.errorAlEliminar.set('');
    try {
      await this.api.eliminar(empresa.id);
      this.confirmacion().nativeElement.close();
      this.aviso.set(`Se eliminó «${empresa.nombre}».`);
    } catch (error) {
      this.errorAlEliminar.set(mensajeDeError(error));
    } finally {
      this.eliminando.set(false);
    }
  }
}
