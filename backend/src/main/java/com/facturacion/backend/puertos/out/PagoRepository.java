package com.facturacion.backend.puertos.out;

import com.facturacion.backend.dominio.Pago;
import java.util.Map;
import java.util.Optional;

/**
 * Guarda efectivo, transferencias y cheques con sus acreditaciones. La empresa, los bancos y los comprobantes tienen
 * que estar guardados antes, y los comprobantes tener número.
 */
public interface PagoRepository {

	/** Guarda un pago nuevo y devuelve el id asignado. */
	Long guardar(Pago pago);

	void actualizar(Long id, Pago pago);

	Optional<Pago> buscar(Long id);

	/** Todos los pagos por id, ordenados por fecha de pago. */
	Map<Long, Pago> listar();

	/** Pagos de la empresa por id, ordenados por fecha de pago. */
	Map<Long, Pago> listar(Long empresaId);

	/** Pagos con alguna acreditación al comprobante, por id y ordenados por fecha de pago. */
	Map<Long, Pago> listarPorComprobante(Long comprobanteId);

	/** Los de la empresa y los de otras que se aplicaron a sus comprobantes, por id y ordenados por fecha de pago. */
	Map<Long, Pago> listarPorDeudora(Long empresaId);

	/** Transferencias con ese número, sin distinguir mayúsculas ni el banco. */
	Map<Long, Pago> listarPorNumeroDeOperacion(String nro);

	/** Por id, ordenados por fecha de cobro. */
	Map<Long, Pago> listarCheques();

	void eliminar(Long id);
}
