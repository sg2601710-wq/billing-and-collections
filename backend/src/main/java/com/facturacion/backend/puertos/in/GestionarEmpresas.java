package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Empresa;
import java.util.Map;

public interface GestionarEmpresas {

	/** Devuelve el id asignado. */
	Long registrar(Empresa empresa);

	void modificar(Long id, Empresa empresa);

	void eliminar(Long id);

	Empresa buscar(Long id);

	/** Empresas por id, ordenadas por nombre. */
	Map<Long, Empresa> listar();
}
