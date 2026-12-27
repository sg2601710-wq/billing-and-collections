package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.DescripcionHabitual;
import java.time.YearMonth;

record DescripcionRequest(String texto, YearMonth periodoDesde) {

	DescripcionHabitual aDominio() {
		return new DescripcionHabitual(texto, periodoDesde);
	}
}
