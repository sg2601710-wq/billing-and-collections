package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.OrdenDeCompra;
import java.time.YearMonth;

record OrdenDeCompraRequest(String numero, YearMonth periodoDesde, YearMonth periodoHasta) {

	OrdenDeCompra aDominio() {
		return new OrdenDeCompra(numero, periodoDesde, periodoHasta);
	}
}
