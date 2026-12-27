package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Comprobante;
import java.util.List;

/** @param comprobantesCompletados los que solo esperaban el CUIT, por ejemplo «la factura 6261» */
record EmpresaModificadaResponse(EmpresaResponse empresa, List<String> comprobantesCompletados) {

	static EmpresaModificadaResponse de(EmpresaResponse empresa, List<Comprobante> completados) {
		return new EmpresaModificadaResponse(empresa,
				completados.stream().map(Comprobante::identificacion).toList());
	}
}
