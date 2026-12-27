package com.facturacion.backend.adaptadores.out.persistencia;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface EmpresaSpringData extends JpaRepository<EmpresaEntity, Long> {

	// Trae los emails en la misma consulta, en lugar de una por empresa.
	@EntityGraph(attributePaths = "emails")
	List<EmpresaEntity> findAllByOrderByNombre();

	Optional<EmpresaEntity> findByNombreAndCuit(String nombre, String cuit);
}
