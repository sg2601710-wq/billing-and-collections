package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.ComprobantePendiente;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GenerarComprobantes.Pendiente;
import java.time.LocalDate;
import java.time.YearMonth;

/** Los importes van como texto, porque JavaScript perdería decimales al leerlos como números. */
record PendienteResponse(Long empresaId, String empresa, Long servicioId, String servicio, LocalDate proximoAjuste,
		TipoComprobante tipo, YearMonth periodo, String monto, String total, boolean montoEditable,
		LocalDate fechaPropuesta, boolean plazoVencido, boolean ajustePendiente, boolean sinRecordatorio) {

	static PendienteResponse de(Pendiente pendiente) {
		ComprobantePendiente comprobante = pendiente.comprobante();
		return new PendienteResponse(pendiente.empresaId(), pendiente.empresa(), pendiente.servicioId(),
				pendiente.servicio(), pendiente.proximoAjuste(), comprobante.tipo(), comprobante.periodo(),
				HonorariosResponse.texto(comprobante.monto()),
				HonorariosResponse.texto(comprobante.total()),
				comprobante.montoEditable(), comprobante.fechaPropuesta(), comprobante.plazoVencido(),
				comprobante.ajustePendiente(), comprobante.sinRecordatorio());
	}
}
