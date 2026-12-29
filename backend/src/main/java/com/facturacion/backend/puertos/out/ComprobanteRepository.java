package com.facturacion.backend.puertos.out;

import com.facturacion.backend.dominio.Comprobante;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Guarda facturas y recibos con sus retenciones, los datos de sus PDF y sus envíos. */
public interface ComprobanteRepository {

	/** Guarda un comprobante nuevo del servicio y devuelve el id asignado. */
	Long guardar(Long servicioId, Comprobante comprobante);

	/** Actualiza el comprobante sin cambiarlo de servicio. */
	void actualizar(Long id, Comprobante comprobante);

	/** Actualiza el comprobante y lo pasa a otro servicio. */
	void reasignar(Long id, Long servicioId, Comprobante comprobante);

	Optional<Comprobante> buscar(Long id);

	/** Comprobantes del servicio por id, ordenados por fecha de emisión. */
	Map<Long, Comprobante> listar(Long servicioId);

	/** Como mucho una factura y un recibo, que se numeran por separado. */
	Map<Long, Comprobante> listarPorNumero(String nro);

	/** Los de todos sus PDF guardados, del más viejo al actual. Dan nombre a cada archivo. */
	List<Long> idsDePdf(Long id);

	void eliminar(Long id);

	/** Los de todos los servicios, según el id de cada uno y con el mismo orden que el listado. */
	Map<Long, Map<Long, Comprobante>> listarPorServicio();
}
