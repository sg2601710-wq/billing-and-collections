import { Component, computed, inject, signal } from '@angular/core';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { mensajeDeError } from '../mensaje-de-error';
import { BancoDialogo } from './banco-dialogo';
import { Banco, BancosApi } from './bancos-api';

@Component({
  selector: 'app-bancos',
  imports: [BancoDialogo, ConfirmarEliminacion],
  templateUrl: './bancos.html',
})
export class Bancos {
  private readonly api = inject(BancosApi);

  protected readonly listado = this.api.bancos;
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.listado.error()));
  protected readonly aviso = signal('');
  /** Banco del formulario abierto, «nuevo» para un alta o null si está cerrado. */
  protected readonly enEdicion = signal<Banco | 'nuevo' | null>(null);
  protected readonly aEliminar = signal<Banco | null>(null);
  protected readonly eliminar = () => this.api.eliminar(this.aEliminar()!.id);

  protected abrirFormulario(banco: Banco | 'nuevo'): void {
    this.aviso.set('');
    this.enEdicion.set(banco);
  }

  protected pedirConfirmacion(banco: Banco): void {
    this.aviso.set('');
    this.aEliminar.set(banco);
  }
}
