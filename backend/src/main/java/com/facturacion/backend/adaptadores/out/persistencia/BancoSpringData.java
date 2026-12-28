package com.facturacion.backend.adaptadores.out.persistencia;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface BancoSpringData extends JpaRepository<BancoEntity, Long> {

	List<BancoEntity> findAllByOrderByNombre();

	Optional<BancoEntity> findByNombre(String nombre);

	@Query("select count(t) from TransferenciaEntity t where t.bancoOrigen.id = :id or t.bancoDestino.id = :id")
	long contarTransferencias(Long id);

	@Query("select count(c) from ChequeEntity c where c.bancoOrigen.id = :id or c.bancoDestino.id = :id")
	long contarCheques(Long id);
}
