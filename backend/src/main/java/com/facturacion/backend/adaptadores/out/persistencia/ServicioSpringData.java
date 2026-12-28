package com.facturacion.backend.adaptadores.out.persistencia;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ServicioSpringData extends JpaRepository<ServicioEntity, Long> {

	List<ServicioEntity> findByEmpresaIdOrderByNombre(Long empresaId);

	List<ServicioEntity> findAllByOrderByNombre();
}
