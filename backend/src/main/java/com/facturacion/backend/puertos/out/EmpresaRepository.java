package com.facturacion.backend.puertos.out;

import com.facturacion.backend.dominio.Empresa;
import java.util.Map;
import java.util.Optional;

/** Guarda la empresa y sus emails. Los servicios no se guardan desde acá. */
public interface EmpresaRepository {

	/** Guarda una empresa nueva y devuelve el id asignado. */
	Long guardar(Empresa empresa);

	void actualizar(Long id, Empresa empresa);

	Optional<Empresa> buscar(Long id);

	/** Empresas por id, ordenadas por nombre. */
	Map<Long, Empresa> listar();

	void eliminar(Long id);
}
