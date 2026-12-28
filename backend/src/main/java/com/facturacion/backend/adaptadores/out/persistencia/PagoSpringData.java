package com.facturacion.backend.adaptadores.out.persistencia;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface PagoSpringData extends JpaRepository<PagoEntity, Long> {

	List<PagoEntity> findAllByOrderByFechaPago();

	List<PagoEntity> findByEmpresaIdOrderByFechaPago(Long empresaId);

	@Query("""
			select p from PagoEntity p
			where exists (select 1 from p.acreditaciones a where a.comprobante.id = :comprobanteId)
			order by p.fechaPago""")
	List<PagoEntity> findByComprobante(Long comprobanteId);
}
