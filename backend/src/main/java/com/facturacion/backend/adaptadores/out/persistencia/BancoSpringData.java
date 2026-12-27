package com.facturacion.backend.adaptadores.out.persistencia;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface BancoSpringData extends JpaRepository<BancoEntity, Long> {

	List<BancoEntity> findAllByOrderByNombre();

	Optional<BancoEntity> findByNombre(String nombre);
}
