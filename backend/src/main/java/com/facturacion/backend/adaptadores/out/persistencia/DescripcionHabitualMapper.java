package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.DescripcionHabitual;

final class DescripcionHabitualMapper {

	private DescripcionHabitualMapper() {
	}

	static DescripcionHabitualEmbeddable aEntidad(DescripcionHabitual descripcion) {
		return new DescripcionHabitualEmbeddable(descripcion.getTexto(), descripcion.getPeriodoDesde());
	}

	static DescripcionHabitual aDominio(DescripcionHabitualEmbeddable fila) {
		return new DescripcionHabitual(fila.texto(), fila.periodoDesde());
	}
}
