import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { fechaCorta, importe } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { Accion, ChequeDialogo } from './cheque-dialogo';
import { Cheque, CobrosApi, EstadoCheque } from './cobros-api';

const ESTADOS: Record<EstadoCheque, string> = {
  PENDIENTE_DE_LIQUIDACION: 'Pendiente de liquidación',
  DEPOSITADO: 'Depositado',
  ENTREGADO: 'Entregado',
  RECHAZADO: 'Rechazado',
};

@Component({
  selector: 'app-cheques',
  imports: [ChequeDialogo, RouterLink],
  templateUrl: './cheques.html',
})
export class Cheques {
  protected readonly listado = inject(CobrosApi).cheques();
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.listado.error()));
  protected readonly todos = computed(() => (this.listado.hasValue() ? this.listado.value() : []));

  /** Vacío para mostrar todos. */
  protected readonly estado = signal('');
  protected readonly visibles = computed(() =>
    this.todos().filter(({ estado }) => !this.estado() || estado === this.estado()),
  );

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly nombreDelEstado = ESTADOS;
  protected readonly estados = Object.entries(ESTADOS);
  protected readonly aviso = signal('');
  protected readonly enCurso = signal<{ cheque: Cheque; accion: Accion } | null>(null);

  protected acciones({ estado, destinatario }: Cheque): { accion: Accion; texto: string }[] {
    const rechazar = { accion: 'rechazar' as const, texto: 'Rechazar' };
    switch (estado) {
      case 'PENDIENTE_DE_LIQUIDACION':
        return [
          { accion: 'depositar', texto: 'Depositar' },
          { accion: 'entregar', texto: 'Entregar' },
          rechazar,
        ];
      case 'DEPOSITADO':
        return [{ accion: 'volverAPendiente', texto: 'Deshacer depósito' }, rechazar];
      case 'ENTREGADO':
        return [
          { accion: 'entregar', texto: 'Corregir entrega' },
          { accion: 'volverAPendiente', texto: 'Deshacer entrega' },
          rechazar,
        ];
      case 'RECHAZADO':
        return [
          { accion: 'devolver', texto: destinatario ? 'Corregir devolución' : 'Devolver' },
          { accion: 'quitarRechazo', texto: 'Quitar rechazo' },
        ];
    }
  }

  protected abrir(cheque: Cheque, accion: Accion): void {
    this.aviso.set('');
    this.enCurso.set({ cheque, accion });
  }

  protected guardado(aviso: string): void {
    this.aviso.set(aviso);
    this.listado.reload();
  }
}
