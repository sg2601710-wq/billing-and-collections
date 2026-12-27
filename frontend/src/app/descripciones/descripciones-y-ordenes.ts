import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ConfirmarEliminacion } from '../confirmar-eliminacion';
import { mes, meses } from '../formato';
import { mensajeDeError } from '../mensaje-de-error';
import { ServiciosApi, urlDeServicios } from '../servicios/servicios-api';
import { RegistroDialogo } from './registro-dialogo';
import { Registro, RegistrosApi, Tipo } from './registros-api';

@Component({
  selector: 'app-descripciones-y-ordenes',
  imports: [ConfirmarEliminacion, RegistroDialogo, RouterLink],
  templateUrl: './descripciones-y-ordenes.html',
})
export class DescripcionesYOrdenes {
  private readonly api = inject(RegistrosApi);

  /** Vienen de la dirección de la página. */
  readonly empresaId = input.required<string>();
  readonly servicioId = input.required<string>();
  protected readonly url = computed(
    () => `${urlDeServicios(this.empresaId())}/${this.servicioId()}`,
  );

  protected readonly servicio = inject(ServiciosApi).consultar(this.url);
  protected readonly errorDeCarga = computed(() => mensajeDeError(this.servicio.error()));

  protected readonly secciones = computed(() => {
    if (!this.servicio.hasValue()) {
      return [];
    }
    const { descripciones, ordenesDeCompra } = this.servicio.value();
    return [
      {
        tipo: 'descripciones' as const,
        titulo: 'Descripciones habituales',
        ayuda:
          'Son opcionales. Sin una descripción, se usa el nombre del servicio. El período y la orden de compra se agregan solos.',
        boton: 'Agregar descripción',
        columna: 'Descripción',
        vacio: 'Todavía no hay descripciones.',
        registros: descripciones.map((descripcion): Registro => ({
          ...descripcion,
          tipo: 'descripciones',
          periodoHasta: null,
        })),
      },
      {
        tipo: 'ordenes-de-compra' as const,
        titulo: 'Órdenes de compra',
        ayuda: 'Son opcionales. Cargalas si el cliente las pide en sus facturas.',
        boton: 'Agregar orden',
        columna: 'Número',
        vacio: 'Todavía no hay órdenes de compra.',
        registros: ordenesDeCompra.map(({ numero, ...orden }): Registro => ({
          ...orden,
          tipo: 'ordenes-de-compra',
          texto: numero,
        })),
      },
    ];
  });

  protected readonly meses = meses;
  protected readonly aviso = signal('');
  /** Formulario abierto. Sin registro, es para agregar uno. */
  protected readonly enEdicion = signal<{ tipo: Tipo; registro?: Registro } | null>(null);
  protected readonly aEliminar = signal<Registro | null>(null);
  protected readonly eliminar = () => this.api.eliminar(this.url(), this.aEliminar()!);

  protected nombre({ tipo, texto, periodoDesde }: Registro): string {
    return tipo === 'descripciones'
      ? `Descripción desde ${mes(periodoDesde)}`
      : `Orden ${texto} desde ${mes(periodoDesde)}`;
  }

  protected abrirFormulario(tipo: Tipo, registro?: Registro): void {
    this.aviso.set('');
    this.enEdicion.set({ tipo, registro });
  }

  protected pedirConfirmacion(registro: Registro): void {
    this.aviso.set('');
    this.aEliminar.set(registro);
  }

  protected actualizar(aviso: string): void {
    this.aviso.set(aviso);
    this.servicio.reload();
  }
}
