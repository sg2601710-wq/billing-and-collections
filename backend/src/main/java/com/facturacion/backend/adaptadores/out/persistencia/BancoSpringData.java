package com.facturacion.backend.adaptadores.out.persistencia;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface BancoSpringData extends JpaRepository<BancoEntity, Long> {

	List<BancoEntity> findAllByOrderByNombre();
}
