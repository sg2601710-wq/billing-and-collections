package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.EstadoComprobante;
import com.facturacion.backend.dominio.Factura;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Deuda;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Los datos de un comprobante al cierre de un día, comunes a todos los reportes.
 *
 * @param neto falta en los recibos, igual que el IVA
 * @param cobrado sin las retenciones ni la diferencia aceptada
 */
record FilaDeReporte(Registrado registrado, Comprobante comprobante, BigDecimal neto, BigDecimal iva,
		BigDecimal cobrado, BigDecimal retenido, BigDecimal saldo, EstadoComprobante estado) {

	static FilaDeReporte de(Registrado registrado, LocalDate cierre) {
		Comprobante comprobante = registrado.comprobante();
		List<Acreditacion> cobros = registrado.cobros(cierre);
		BigDecimal neto = comprobante instanceof Factura factura ? factura.getMontoSinIva() : null;
		return new FilaDeReporte(registrado, comprobante, neto,
				neto == null ? null : comprobante.getMontoTotal().subtract(neto),
				cobros.stream().map(Acreditacion::getMontoAplicado).reduce(BigDecimal.ZERO, BigDecimal::add),
				comprobante.retenido(cierre), comprobante.saldo(cobros, cierre),
				comprobante.estado(cobros, cierre).orElse(null));
	}

	/** Los que se deben, por fecha de emisión. */
	static List<FilaDeReporte> deudas(Deuda deuda, LocalDate cierre) {
		return deuda.comprobantes().stream().map(registrado -> de(registrado, cierre))
				.filter(fila -> fila.saldo().signum() > 0).toList();
	}

	/** Por ejemplo, «Factura 6261». */
	String titulo() {
		return (neto == null ? "Recibo " : "Factura ") + comprobante.getNro();
	}

	boolean vencido() {
		return estado == EstadoComprobante.VENCIDO;
	}
}
