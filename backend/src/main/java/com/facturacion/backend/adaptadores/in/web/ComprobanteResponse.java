package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.ArchivoPDF;
import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.EstadoComprobante;
import com.facturacion.backend.dominio.Factura;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.dominio.Transferencia;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Los importes van como texto, porque JavaScript perdería decimales al leerlos como números.
 *
 * @param sumaDeuda ya estuvo completo alguna vez, así que corregir su emisión cambia el vencimiento
 * @param saldo falta si todavía no suma deuda, igual que el estado
 * @param diasVencido falta si no está vencido
 * @param fechaDePago la del pago que lo canceló; falta si no está pagado
 * @param excedente lo cobrado por encima del total; falta si no hay
 * @param pdf nombre del actual; falta si no tiene
 * @param faltantes datos que faltan para completarlo; vacío si está completo
 */
record ComprobanteResponse(Long id, Long empresaId, String empresa, String cuit, Long servicioId, String servicio,
		TipoComprobante tipo, YearMonth periodo, String nro, LocalDate fechaEmision, String descripcion,
		String montoSinIva, String montoTotal, String observacion, boolean sumaDeuda,
		List<String> faltantes, String saldo, EstadoComprobante estado, LocalDate vencimiento,
		Long diasVencido, LocalDate fechaDePago, String excedente, List<PagoAplicado> pagos, String pdf,
		boolean enviado) {

	record PagoAplicado(String medio, LocalDate fecha, String importe) {
	}

	static ComprobanteResponse de(Registrado registrado) {
		return de(registrado, LocalDate.now());
	}

	/** Con el saldo, el estado y los pagos al cierre de ese día. */
	static ComprobanteResponse de(Registrado registrado, LocalDate cierre) {
		Comprobante comprobante = registrado.comprobante();
		List<Acreditacion> cobros = registrado.cobros(cierre);
		EstadoComprobante estado = comprobante.estado(cobros, cierre).orElse(null);
		boolean numerado = comprobante.getNro() != null;
		return new ComprobanteResponse(registrado.id(), registrado.empresaId(),
				numerado ? comprobante.getNombreEmpresa() : registrado.empresa().getNombre(),
				numerado ? comprobante.getCuitEmpresa() : registrado.empresa().getCuit(), registrado.servicioId(),
				registrado.servicio(), comprobante.tipo(), comprobante.getPeriodo(), comprobante.getNro(),
				comprobante.getFechaEmision(), comprobante.getDescripcion(),
				comprobante instanceof Factura factura ? HonorariosResponse.texto(factura.getMontoSinIva()) : null,
				HonorariosResponse.texto(comprobante.getMontoTotal()), comprobante.getObservacion(),
				comprobante.getFechaInicioDeuda() != null,
				comprobante.datosFaltantes(registrado.empresa()),
				estado == null ? null : HonorariosResponse.texto(comprobante.saldo(cobros, cierre)), estado,
				estado == null ? null : comprobante.vencimiento(),
				estado == EstadoComprobante.VENCIDO ? ChronoUnit.DAYS.between(comprobante.vencimiento(), cierre) : null,
				estado == EstadoComprobante.PAGADO ? registrado.fechaDelUltimoPago(cierre).orElse(null) : null,
				estado == null || comprobante.excedenteDeCobros(cobros).signum() == 0 ? null
						: HonorariosResponse.texto(comprobante.excedenteDeCobros(cobros)),
				pagos(registrado, cierre), comprobante.pdfActual().map(ArchivoPDF::getNombre).orElse(null),
				comprobante.estaEnviado());
	}

	private static List<PagoAplicado> pagos(Registrado registrado, LocalDate cierre) {
		List<PagoAplicado> pagos = new ArrayList<>();
		registrado.pagos().stream().filter(aplicado -> !aplicado.acreditacion().getFecha().isAfter(cierre))
				.forEach(aplicado -> pagos.add(new PagoAplicado(
						(aplicado.acreditacion().isEsAnticipo() ? "Anticipo, " : "") + medio(aplicado.pago(), cierre),
						aplicado.fecha(), HonorariosResponse.texto(aplicado.acreditacion().getMontoAplicado()))));
		registrado.comprobante().getRetenciones().stream().filter(retencion -> !retencion.getFecha().isAfter(cierre))
				.forEach(retencion -> pagos.add(new PagoAplicado("Retención", retencion.getFecha(),
						HonorariosResponse.texto(retencion.getImporte()))));
		pagos.sort(Comparator.comparing(PagoAplicado::fecha));
		return pagos;
	}

	/** Por ejemplo, «Transferencia 9001». */
	static String medio(Pago pago, LocalDate cierre) {
		return switch (pago) {
			case Transferencia transferencia -> "Transferencia " + transferencia.getNroOperacion()
					+ (transferencia.estaVigente(cierre) ? "" : " (cancelada)");
			case Cheque cheque -> "Cheque " + cheque.getNroCheque() + (cheque.estaVigente(cierre) ? "" : " (rechazado)");
			default -> "Efectivo";
		};
	}
}
