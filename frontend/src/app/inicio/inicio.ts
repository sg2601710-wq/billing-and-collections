import { httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AnticiposDialogo } from '../cobros/anticipos-dialogo';
import { CobroDialogo } from '../cobros/cobro-dialogo';
import { CobrosApi } from '../cobros/cobros-api';
import {
  Comprobante,
  ComprobantesApi,
  Deuda,
  sePuedeCobrar,
  titulo,
} from '../comprobantes/comprobantes-api';
import { aCentavos, fechaCorta, importe } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';

/** Lo que hay que atender y las cuatro acciones principales (RF-025 y RNF-03). */
@Component({
  selector: 'app-inicio',
  imports: [AnticiposDialogo, CobroDialogo, RouterLink],
  templateUrl: './inicio.html',
})
export class Inicio {
  private readonly api = inject(ComprobantesApi);

  protected readonly pendientes = this.api.pendientes();
  protected readonly trabajos = this.api.trabajosSinComprobante();
  protected readonly incompletos = this.api.cantidadDeIncompletos();
  protected readonly vencidas = this.api.vencidas();
  private readonly diferencias = this.api.diferencias();
  protected readonly cheques = inject(CobrosApi).cheques();
  protected readonly respaldo = httpResource<{ problema: string | null }>(() => '/api/respaldo');
  private readonly consultas = [
    this.pendientes,
    this.trabajos,
    this.incompletos,
    this.vencidas,
    this.cheques,
    this.diferencias,
    this.respaldo,
  ];

  protected readonly errorDeCarga = computed(() => {
    const fallida = this.consultas.find((consulta) => consulta.error());
    return fallida && mensajeDeError(fallida.error());
  });
  /** Mensuales y trabajos eventuales. */
  protected readonly porGenerar = computed(() =>
    this.pendientes.hasValue() && this.trabajos.hasValue()
      ? this.pendientes.value().filter(({ sinRecordatorio }) => !sinRecordatorio).length +
        this.trabajos.value().length
      : null,
  );
  protected readonly porCompletar = computed(() =>
    this.incompletos.hasValue() ? this.incompletos.value() : null,
  );
  protected readonly conDiferencia = computed(() =>
    this.diferencias.hasValue()
      ? this.diferencias.value().filter(({ quitada }) => !quitada).length
      : 0,
  );
  protected readonly chequesDemorados = computed(() =>
    this.cheques.hasValue() ? this.cheques.value().filter(({ demorado }) => demorado) : [],
  );

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly titulo = titulo;
  protected readonly sePuedeCobrar = sePuedeCobrar;
  protected readonly aviso = signal('');
  protected readonly aCobrar = signal<Comprobante | null>(null);
  protected readonly conAnticipo = signal<Comprobante | null>(null);

  protected tieneAnticipo({ anticipo }: Deuda): boolean {
    return aCentavos(anticipo) > 0;
  }

  /** El mayor atraso de la empresa. */
  protected dias({ comprobantes }: Deuda): string {
    const dias = Math.max(...comprobantes.map(({ diasVencido }) => diasVencido ?? 0));
    return dias === 1 ? '1 día' : `${dias} días`;
  }

  protected aplicarAnticipo(comprobante: Comprobante): void {
    this.aviso.set('');
    this.conAnticipo.set(comprobante);
  }

  protected cobrar(comprobante: Comprobante): void {
    this.aviso.set('');
    this.aCobrar.set(comprobante);
  }

  protected cobrado(aviso: string): void {
    this.aviso.set(aviso);
    this.vencidas.reload();
  }

  protected reintentar(): void {
    this.consultas.forEach((consulta) => consulta.reload());
  }
}
