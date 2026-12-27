package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.dominio.VigenciaServicio;
import java.time.YearMonth;

record VigenciaDTO(TipoComprobante tipoComprobante, YearMonth periodoDesde, YearMonth periodoHasta) {

	VigenciaServicio aDominio() {
		return new VigenciaServicio(periodoDesde, periodoHasta, tipoComprobante);
	}

	static VigenciaDTO de(VigenciaServicio vigencia) {
		return new VigenciaDTO(vigencia.getTipoComprobante(), vigencia.getPeriodoDesde(), vigencia.getPeriodoHasta());
	}
}
