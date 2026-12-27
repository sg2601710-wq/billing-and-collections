package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Empresa;

public interface RegistrarEmpresa {

	/** Devuelve el id asignado. */
	Long registrar(Empresa empresa);
}
