package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Empresa;
import java.util.List;

record EmpresaRequest(String nombre, String cuit, Boolean esEventual, List<String> emails) {

	Empresa aDominio() {
		Empresa empresa = new Empresa(nombre);
		empresa.setCuit(cuit);
		empresa.setEsEventual(Boolean.TRUE.equals(esEventual));
		empresa.setEmails(emails == null ? List.of() : emails);
		return empresa;
	}
}
