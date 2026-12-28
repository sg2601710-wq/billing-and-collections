package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Factura;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Los importes van como texto, porque JavaScript perdería decimales al leerlos como números.
 *
 * @param sumaDeuda ya estuvo completo alguna vez, así que corregir su emisión cambia el vencimiento
 * @param faltantes datos que faltan para completarlo; vacío si está completo
 */
record ComprobanteResponse(Long id, Long empresaId, String empresa, String cuit, Long servicioId, String servicio,
		TipoComprobante tipo, YearMonth periodo, String nro, LocalDate fechaEmision, String descripcion,
		String montoSinIva, String montoTotal, String observacion, boolean sumaDeuda,
		List<String> faltantes) {

	static ComprobanteResponse de(Registrado registrado) {
		Comprobante comprobante = registrado.comprobante();
		boolean numerado = comprobante.getNro() != null;
		return new ComprobanteResponse(registrado.id(), registrado.empresaId(),
				numerado ? comprobante.getNombreEmpresa() : registrado.empresa().getNombre(),
				numerado ? comprobante.getCuitEmpresa() : registrado.empresa().getCuit(), registrado.servicioId(),
				registrado.servicio(), comprobante.tipo(), comprobante.getPeriodo(), comprobante.getNro(),
				comprobante.getFechaEmision(), comprobante.getDescripcion(),
				comprobante instanceof Factura factura ? HonorariosResponse.texto(factura.getMontoSinIva()) : null,
				HonorariosResponse.texto(comprobante.getMontoTotal()), comprobante.getObservacion(),
				comprobante.getFechaInicioDeuda() != null,
				comprobante.datosFaltantes(registrado.empresa()));
	}
}
