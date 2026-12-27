package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.OrdenDeCompra;
import java.time.YearMonth;

/** Las órdenes se consultan en el servicio, con {@link GestionarServicios}. */
public interface GestionarOrdenesDeCompra {

	/** Agrega una nueva, o corrige la que empieza en el mes indicado. */
	void cargar(Long empresaId, Long servicioId, YearMonth corregida, OrdenDeCompra orden);

	void eliminar(Long empresaId, Long servicioId, YearMonth mes);
}
