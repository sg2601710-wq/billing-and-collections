import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ComprobanteDialogo } from '../comprobantes/comprobante-dialogo';
import { Comprobante } from '../comprobantes/comprobantes-api';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { EmpresasApi } from '../empresas/empresas-api';
import { hoy, mes, meses } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { ServicioDialogo } from './servicio-dialogo';
import { Servicio, ServiciosApi } from './servicios-api';

@Component({
  selector: 'app-servicios',
  imports: [ComprobanteDialogo, ConfirmarEliminacion, RouterLink, ServicioDialogo],
  templateUrl: './servicios.html',
})
export class Servicios {
  private readonly api = inject(ServiciosApi);
  private readonly empresas = inject(EmpresasApi).empresas;

  /** Viene de la dirección de la página. */
  readonly empresaId = input.required<string>();
  protected readonly empresa = computed(() =>
    this.empresas.hasValue()
      ? this.empresas.value().find((empresa) => empresa.id === Number(this.empresaId()))
      : undefined,
  );

  protected readonly listado = this.api.listar(this.empresaId);
  protected readonly error = computed(() => this.listado.error() ?? this.empresas.error());
  protected readonly mensaje = computed(() => mensajeDeError(this.error()));
  protected readonly todos = computed(() =>
    this.listado.hasValue()
      ? [...this.listado.value()].sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'))
      : [],
  );

  protected readonly meses = meses;
  protected readonly aviso = signal('');
  /** Servicio del formulario abierto, «nuevo» para un alta o null si está cerrado. */
  protected readonly enEdicion = signal<Servicio | 'nuevo' | null>(null);
  /** Comprobante de un trabajo eventual, con los datos que se proponen. */
  protected readonly aGenerar = signal<Comprobante | null>(null);
  protected readonly aEliminar = signal<Servicio | null>(null);
  protected readonly eliminar = () => this.api.eliminar(this.empresaId(), this.aEliminar()!.id);

  protected abrirFormulario(servicio: Servicio | 'nuevo'): void {
    this.aviso.set('');
    this.enEdicion.set(servicio);
  }

  protected pedirConfirmacion(servicio: Servicio): void {
    this.aviso.set('');
    this.aEliminar.set(servicio);
  }

  protected generarComprobante(servicio: Servicio): void {
    this.aviso.set('');
    const { id, nombre, cuit } = this.empresa()!;
    this.aGenerar.set({
      id: null,
      empresaId: id,
      empresa: nombre,
      cuit,
      servicioId: servicio.id,
      servicio: servicio.nombre,
      tipo: 'FACTURA',
      periodo: null,
      nro: null,
      fechaEmision: hoy(),
      descripcion: servicio.nombre,
      montoSinIva: null,
      observacion: null,
      montoTotal: null,
      sumaDeuda: false,
      faltantes: [],
      saldo: null,
      estado: null,
      vencimiento: null,
      diasVencido: null,
      fechaDePago: null,
      excedente: null,
      pagos: [],
    });
  }

  protected comprobanteGenerado({ tipo, servicio, faltantes }: Comprobante): void {
    const generado = `Se generó ${tipo === 'FACTURA' ? 'la factura' : 'el recibo'} de «${servicio}».`;
    this.actualizar(
      faltantes.length
        ? `${generado} Falta: ${new Intl.ListFormat('es').format(faltantes)}. Podés completar los datos en «Comprobantes».`
        : `${generado} Está completo.`,
    );
  }

  protected servicioGuardado({ nombre, comprobantesPosteriores }: Servicio): void {
    const posteriores = comprobantesPosteriores.map(
      ({ tipo, nro, periodo }) =>
        `${tipo === 'FACTURA' ? 'la factura' : 'el recibo'}${nro ? ' ' + nro : ''} de ${mes(periodo)}`,
    );
    this.actualizar(
      `Se guardó «${nombre}».` +
        (posteriores.length
          ? ` Tiene comprobantes posteriores a su último mes: ${new Intl.ListFormat('es').format(posteriores)}. Se conservan: si no corresponden, eliminalos en «Comprobantes».`
          : ''),
    );
  }

  protected actualizar(aviso: string): void {
    this.aviso.set(aviso);
    this.listado.reload();
  }

  protected volverAIntentar(): void {
    this.empresas.reload();
    this.listado.reload();
  }
}
