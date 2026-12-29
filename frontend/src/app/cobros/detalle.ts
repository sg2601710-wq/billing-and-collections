import { Component, computed, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { ReasignarDialogo } from '../comprobantes/reasignar-dialogo';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { sePuedeCobrar, titulo } from '../comprobantes/comprobantes-api';
import { PdfYCorreo } from '../comprobantes/pdf-y-correo';
import { aCentavos, fechaCorta, importe, mes } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { AnticiposDialogo } from './anticipos-dialogo';
import { CobroDialogo } from './cobro-dialogo';
import { Aplicacion, CobrosApi, Retencion } from './cobros-api';
import { ImporteDialogo, PedidoDeImporte } from './importe-dialogo';

/** Todo lo que cubre un comprobante, para consultarlo y corregirlo. */
@Component({
  selector: 'app-detalle',
  imports: [
    AnticiposDialogo,
    CobroDialogo,
    ConfirmarEliminacion,
    ImporteDialogo,
    PdfYCorreo,
    ReasignarDialogo,
    RouterLink,
  ],
  templateUrl: './detalle.html',
})
export class DetalleDeComprobante {
  private readonly api = inject(CobrosApi);
  private readonly router = inject(Router);

  /** Vienen de la dirección de la página. */
  readonly empresaId = input.required<string>();
  readonly comprobanteId = input.required<string>();

  protected readonly detalle = this.api.detalle(this.empresaId, this.comprobanteId);
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.detalle.error()));

  protected readonly fechaCorta = fechaCorta;
  protected readonly importe = importe;
  protected readonly mes = mes;
  protected readonly titulo = titulo;
  protected readonly sePuedeCobrar = sePuedeCobrar;
  protected readonly aviso = signal('');
  protected readonly error = signal('');
  protected readonly abierto = signal<'cobro' | 'anticipos' | 'reasignar' | null>(null);
  protected readonly pedido = signal<PedidoDeImporte | null>(null);
  protected readonly aQuitar = signal<{
    nombre: string;
    explicacion: string;
    boton: string;
    aviso: string;
    quitar: () => Promise<void>;
  } | null>(null);

  protected esCero(valor: string | null): boolean {
    return !valor || aCentavos(valor) === 0;
  }

  protected actualizar(aviso: string): void {
    this.aviso.set(aviso);
    this.detalle.reload();
  }

  protected abrir(dialogo: 'cobro' | 'anticipos' | 'reasignar'): void {
    this.limpiar();
    this.abierto.set(dialogo);
  }

  protected corregirPago(aplicacion: Aplicacion): void {
    this.limpiar();
    this.pedido.set({
      titulo: `Corregir ${this.nombre(aplicacion)}`,
      boton: 'Guardar',
      etiqueta: 'Importe aplicado a este comprobante',
      inicial: aplicacion.importe,
      ayuda:
        'Lo que saques queda disponible como anticipo. El cambio rige desde la fecha original.',
      guardar: ({ importe }) =>
        this.api.corregirAplicacion(this.comprobante(), aplicacion, importe),
      aviso: 'Se corrigió el importe aplicado.',
    });
  }

  protected trasladarPago(aplicacion: Aplicacion): void {
    this.limpiar();
    this.pedido.set({
      titulo: `Pasar ${this.nombre(aplicacion)} a otro comprobante`,
      boton: 'Pasar',
      etiqueta: 'Importe que se pasa',
      inicial: aplicacion.importe,
      ayuda:
        'Tiene que ser de esta empresa o de otra con el mismo CUIT. El cambio rige desde la fecha original.',
      conDestino: this.comprobante().tipo,
      guardar: (datos) => this.api.trasladarAplicacion(this.comprobante(), aplicacion, datos),
      aviso: 'Se pasó el pago al otro comprobante.',
    });
  }

  protected reasignado(empresaId: number): void {
    // Al cambiar de dirección se vuelve a cargar todo, y el diálogo no llega a avisar que se cerró.
    this.abierto.set(null);
    this.actualizar('Se cambió la empresa o el servicio.');
    this.router.navigate(['/empresas', empresaId, 'comprobantes', this.comprobanteId()], {
      replaceUrl: true,
    });
  }

  protected deshacerPago(aplicacion: Aplicacion): void {
    this.limpiar();
    this.aQuitar.set({
      nombre: this.nombre(aplicacion),
      explicacion: `Dejan de estar aplicados ${importe(aplicacion.importe)} a este comprobante. El pago no se borra: ese importe queda disponible como anticipo de ${aplicacion.empresa}.`,
      boton: 'Deshacer',
      aviso: 'Se deshizo la aplicación.',
      quitar: () => this.api.corregirAplicacion(this.comprobante(), aplicacion, '0'),
    });
  }

  protected agregarRetencion(): void {
    this.limpiar();
    this.pedido.set({
      titulo: 'Agregar retención',
      boton: 'Agregar',
      etiqueta: 'Importe retenido',
      certificado: '',
      guardar: (datos) => this.api.registrarRetencion(this.comprobante(), datos),
      aviso: 'Se registró la retención.',
    });
  }

  protected corregirRetencion(retencion: Retencion, indice: number): void {
    this.limpiar();
    this.pedido.set({
      titulo: 'Corregir retención',
      boton: 'Guardar',
      etiqueta: 'Importe retenido',
      inicial: retencion.importe,
      certificado: retencion.nroCertificado ?? '',
      guardar: (datos) => this.api.corregirRetencion(this.comprobante(), indice, retencion, datos),
      aviso: 'Se corrigió la retención.',
    });
  }

  protected trasladarRetencion(retencion: Retencion, indice: number): void {
    this.limpiar();
    this.pedido.set({
      titulo: 'Pasar retención a otro comprobante',
      boton: 'Pasar',
      etiqueta: 'Importe que se pasa',
      inicial: retencion.importe,
      ayuda: 'Podés pasar una parte. Conserva la fecha en que se registró.',
      conDestino: this.comprobante().tipo,
      guardar: (datos) => this.api.trasladarRetencion(this.comprobante(), indice, retencion, datos),
      aviso: 'Se pasó la retención al otro comprobante.',
    });
  }

  protected eliminarRetencion(retencion: Retencion, indice: number): void {
    this.limpiar();
    this.aQuitar.set({
      nombre: `Retención de ${importe(retencion.importe)}`,
      explicacion: 'Ese importe vuelve a deberse. Esta acción no se puede deshacer.',
      boton: 'Eliminar retención',
      aviso: 'Se eliminó la retención.',
      quitar: () => this.api.eliminarRetencion(this.comprobante(), indice, retencion),
    });
  }

  protected async aceptarDiferencia(aceptar: boolean): Promise<void> {
    this.limpiar();
    try {
      await this.api.aceptarDiferencia(this.comprobante(), aceptar);
      this.actualizar(
        aceptar ? 'Se aceptó la diferencia.' : 'La diferencia vuelve a estar pendiente.',
      );
    } catch (error) {
      this.error.set(mensajeDeError(error));
    }
  }

  private nombre({ esAnticipo, medio }: Aplicacion): string {
    return esAnticipo ? `anticipo (${medio})` : medio;
  }

  private comprobante() {
    return this.detalle.value()!.comprobante;
  }

  private limpiar(): void {
    this.aviso.set('');
    this.error.set('');
  }
}
