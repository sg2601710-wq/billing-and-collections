package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.HistoricoHonorario;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Se indica el monto o el porcentaje. */
record HonorarioRequest(LocalDate fechaDesde, BigDecimal monto, BigDecimal porcentaje, LocalDate fechaRegistro) {

	HistoricoHonorario aDominio() {
		return porcentaje == null ? HistoricoHonorario.conImporte(fechaDesde, monto, fechaRegistro)
				: HistoricoHonorario.conPorcentaje(fechaDesde, porcentaje, fechaRegistro);
	}
}
