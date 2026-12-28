import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CobroDialogo } from '../cobros/cobro-dialogo';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { sinTildes } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { EmpresaDialogo } from './empresa-dialogo';
import { Empresa, EmpresaGuardada, EmpresasApi } from './empresas-api';

@Component({
  selector: 'app-empresas',
  imports: [CobroDialogo, ConfirmarEliminacion, EmpresaDialogo, RouterLink],
  templateUrl: './empresas.html',
})
export class Empresas {
  private readonly api = inject(EmpresasApi);

  protected readonly listado = this.api.empresas;
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.listado.error()));
  protected readonly todas = computed(() =>
    this.listado.hasValue()
      ? [...this.listado.value()].sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
      : [],
  );

  protected readonly busqueda = signal('');
  /** Les falta el CUIT (RF-003). */
  protected readonly soloIncompletas = signal(false);
  protected readonly visibles = computed(() => {
    const texto = sinTildes(this.busqueda().trim());
    const numeros = texto.replaceAll('-', '');
    return this.todas().filter(
      (empresa) =>
        (!this.soloIncompletas() || !empresa.cuit) &&
        (sinTildes(empresa.nombre).includes(texto) ||
          (/^\d+$/.test(numeros) && empresa.cuit?.replaceAll('-', '').includes(numeros))),
    );
  });

  protected readonly aviso = signal('');
  /** Empresa del formulario abierto, «nueva» para un alta o null si está cerrado. */
  protected readonly enEdicion = signal<Empresa | 'nueva' | null>(null);

  protected readonly aCobrar = signal<Empresa | null>(null);

  protected readonly aEliminar = signal<Empresa | null>(null);
  protected readonly eliminar = () => this.api.eliminar(this.aEliminar()!.id);

  protected abrirFormulario(empresa: Empresa | 'nueva'): void {
    this.aviso.set('');
    this.enEdicion.set(empresa);
  }

  protected avisarGuardada({ empresa, comprobantesCompletados }: EmpresaGuardada): void {
    const completados = new Intl.ListFormat('es').format(comprobantesCompletados);
    this.aviso.set(
      `Se guardó «${empresa.nombre}».` +
        (completados ? ` Con el CUIT se completó: ${completados}.` : ''),
    );
  }

  protected cobrar(empresa: Empresa): void {
    this.aviso.set('');
    this.aCobrar.set(empresa);
  }

  protected pedirConfirmacion(empresa: Empresa): void {
    this.aviso.set('');
    this.aEliminar.set(empresa);
  }
}
