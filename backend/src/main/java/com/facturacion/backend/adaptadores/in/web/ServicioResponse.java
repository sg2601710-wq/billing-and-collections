package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.DescripcionHabitual;
import com.facturacion.backend.dominio.OrdenDeCompra;
import com.facturacion.backend.dominio.Servicio;
import java.time.YearMonth;
import java.util.List;

/** Las descripciones y las órdenes van de la más reciente a la más antigua. */
record ServicioResponse(Long id, String nombre, boolean esEventual, List<VigenciaDTO> vigencias,
		List<Descripcion> descripciones, List<Orden> ordenesDeCompra) {

	record Descripcion(String texto, YearMonth periodoDesde, boolean vigente) {
	}

	record Orden(String numero, YearMonth periodoDesde, YearMonth periodoHasta, boolean vigente) {
	}

	static ServicioResponse de(Long id, Servicio servicio) {
		DescripcionHabitual descripcionVigente = servicio.descripcionDe(YearMonth.now()).orElse(null);
		OrdenDeCompra ordenVigente = servicio.ordenDe(YearMonth.now()).orElse(null);
		return new ServicioResponse(id, servicio.getNombre(), servicio.isEsEventual(),
				servicio.getVigencias().stream().map(VigenciaDTO::de).toList(),
				servicio.getDescripcionesHabituales().reversed().stream()
						.map(descripcion -> new Descripcion(descripcion.getTexto(), descripcion.getPeriodoDesde(),
								descripcion == descripcionVigente))
						.toList(),
				servicio.getOrdenesDeCompra().reversed().stream()
						.map(orden -> new Orden(orden.getNumero(), orden.getPeriodoDesde(), orden.getPeriodoHasta(),
								orden == ordenVigente))
						.toList());
	}
}
