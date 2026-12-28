package com.facturacion.backend.adaptadores.out.persistencia;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ComprobanteSpringData extends JpaRepository<ComprobanteEntity, Long> {

	List<ComprobanteEntity> findByServicioIdOrderByFechaEmision(Long servicioId);

	/** Como mucho una factura y un recibo, que se numeran por separado. */
	List<ComprobanteEntity> findByNro(String nro);

	List<ComprobanteEntity> findAllByOrderByFechaEmision();
}
