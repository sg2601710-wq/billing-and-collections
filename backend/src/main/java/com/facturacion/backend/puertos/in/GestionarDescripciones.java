package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.DescripcionHabitual;
import java.time.YearMonth;

/** Las descripciones se consultan en el servicio, con {@link GestionarServicios}. */
public interface GestionarDescripciones {

	/** Agrega una nueva, o corrige la que empieza en el mes indicado. */
	void cargar(Long empresaId, Long servicioId, YearMonth corregida, DescripcionHabitual descripcion);

	void eliminar(Long empresaId, Long servicioId, YearMonth mes);
}
