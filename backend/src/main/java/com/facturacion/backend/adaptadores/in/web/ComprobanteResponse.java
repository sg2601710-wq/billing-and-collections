package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.EstadoComprobante;
import com.facturacion.backend.dominio.Factura;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.dominio.Transferencia;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Aplicado;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Los importes van como texto, porque JavaScript perdería decimales al leerlos como números.
 *
 * @param sumaDeuda ya estuvo completo alguna vez, así que corregir su emisión cambia el vencimiento
 * @param saldo falta si todavía no suma deuda, igual que el estado
 * @param faltantes datos que faltan para completarlo; vacío si está completo
 */
record ComprobanteResponse(Long id, Long empresaId, String empresa, String cuit, Long servicioId, String servicio,
		TipoComprobante tipo, YearMonth periodo, String nro, LocalDate fechaEmision, String descripcion,
		String montoSinIva, String montoTotal, String observacion, boolean sumaDeuda,
		List<String> faltantes, String saldo, EstadoComprobante estado, List<PagoAplicado> pagos) {

	record PagoAplicado(String medio, LocalDate fecha, String importe) {
	}

	static ComprobanteResponse de(Registrado registrado) {
		Comprobante comprobante = registrado.comprobante();
		List<Acreditacion> cobros = registrado.cobros();
		EstadoComprobante estado = comprobante.estado(cobros, LocalDate.now()).orElse(null);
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
				estado == null ? null : HonorariosResponse.texto(comprobante.saldo(cobros)), estado,
				registrado.pagos().stream().map(ComprobanteResponse::pago).toList());
	}

	private static PagoAplicado pago(Aplicado aplicado) {
		String medio = switch (aplicado.pago()) {
			case Transferencia transferencia -> "Transferencia " + transferencia.getNroOperacion();
			case Cheque cheque -> "Cheque " + cheque.getNroCheque() + (cheque.estaVigente() ? "" : " (rechazado)");
			default -> "Efectivo";
		};
		return new PagoAplicado(medio, aplicado.pago().getFechaPago(),
				HonorariosResponse.texto(aplicado.acreditacion().getMontoAplicado()));
	}
}
