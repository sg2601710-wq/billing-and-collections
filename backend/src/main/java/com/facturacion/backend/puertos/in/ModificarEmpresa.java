package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Empresa;

public interface ModificarEmpresa {

	void modificar(Long id, Empresa empresa);
}
