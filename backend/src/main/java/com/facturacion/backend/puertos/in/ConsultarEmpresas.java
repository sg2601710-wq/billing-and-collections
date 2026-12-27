package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Empresa;
import java.util.Map;

public interface ConsultarEmpresas {

	Empresa buscar(Long id);

	/** Empresas por id, ordenadas por nombre. */
	Map<Long, Empresa> listar();
}
