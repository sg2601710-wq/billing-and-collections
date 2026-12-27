package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Empresa;
import java.util.List;

record EmpresaResponse(Long id, String nombre, String cuit, boolean esEventual, List<String> emails) {

	static EmpresaResponse de(Long id, Empresa empresa) {
		return new EmpresaResponse(id, empresa.getNombre(), empresa.getCuit(), empresa.isEsEventual(),
				empresa.getEmails());
	}
}
