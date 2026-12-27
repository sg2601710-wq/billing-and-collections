package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.HistoricoHonorario;
import com.facturacion.backend.dominio.TipoComprobante;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Se indica el monto o el porcentaje. */
record HonorarioRequest(LocalDate fechaDesde, BigDecimal monto, BigDecimal porcentaje, LocalDate fechaRegistro) {

	HistoricoHonorario aDominio(TipoComprobante tipo) {
		return porcentaje == null ? HistoricoHonorario.conImporte(tipo, fechaDesde, monto, fechaRegistro)
				: HistoricoHonorario.conPorcentaje(tipo, fechaDesde, porcentaje, fechaRegistro);
	}
}
