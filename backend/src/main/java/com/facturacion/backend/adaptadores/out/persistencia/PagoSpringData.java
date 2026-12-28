package com.facturacion.backend.adaptadores.out.persistencia;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface PagoSpringData extends JpaRepository<PagoEntity, Long> {

	List<PagoEntity> findAllByOrderByFechaPago();

	List<PagoEntity> findByEmpresaIdOrderByFechaPago(Long empresaId);

	// Con «in» y no con «exists», que recorre todas las acreditaciones por cada pago.
	@Query("""
			select p from PagoEntity p
			where p.id in (select q.id from PagoEntity q join q.acreditaciones a where a.comprobante.id = :comprobanteId)
			order by p.fechaPago""")
	List<PagoEntity> findByComprobante(Long comprobanteId);

	@Query("""
			select p from PagoEntity p
			where p.empresaId = :empresaId or p.id in (select q.id from PagoEntity q join q.acreditaciones a
				where a.comprobante.servicioId in (select s.id from ServicioEntity s where s.empresaId = :empresaId))
			order by p.fechaPago""")
	List<PagoEntity> findByDeudora(Long empresaId);

	@Query("select t from TransferenciaEntity t where lower(t.nroOperacion) = lower(:nro)")
	List<PagoEntity> findByNroOperacion(String nro);

	@Query("select c from ChequeEntity c order by c.fechaPago")
	List<PagoEntity> findCheques();
}
