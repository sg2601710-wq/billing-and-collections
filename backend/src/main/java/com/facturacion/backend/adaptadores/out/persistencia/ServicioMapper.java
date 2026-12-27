package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Servicio;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

final class ServicioMapper {

	private ServicioMapper() {
	}

	static ServicioEntity aEntidad(Long id, Long empresaId, Servicio servicio) {
		return new ServicioEntity(id, empresaId, servicio.getNombre(), servicio.isEsEventual(),
				servicio.getProximoAjuste(),
				new ArrayList<>(servicio.getPeriodosSinRecordatorio()),
				convertir(servicio.getVigencias(), VigenciaServicioMapper::aEntidad),
				convertir(servicio.getHistoricoHonorarios(), HistoricoHonorarioMapper::aEntidad),
				convertir(servicio.getOrdenesDeCompra(), OrdenDeCompraMapper::aEntidad),
				convertir(servicio.getDescripcionesHabituales(), DescripcionHabitualMapper::aEntidad));
	}

	static Servicio aDominio(ServicioEntity entidad, List<Comprobante> comprobantes) {
		Servicio servicio = new Servicio(entidad.getNombre());
		if (entidad.isEsEventual()) {
			servicio.hacerEventual();
		} else {
			servicio.hacerPermanente(convertir(entidad.getVigencias(), VigenciaServicioMapper::aDominio));
		}
		servicio.setProximoAjuste(entidad.getProximoAjuste());
		servicio.setPeriodosSinRecordatorio(new ArrayList<>(entidad.getPeriodosSinRecordatorio()));
		servicio.setHistoricoHonorarios(convertir(entidad.getHistoricoHonorarios(), HistoricoHonorarioMapper::aDominio));
		servicio.setOrdenesDeCompra(convertir(entidad.getOrdenesDeCompra(), OrdenDeCompraMapper::aDominio));
		servicio.setDescripcionesHabituales(
				convertir(entidad.getDescripcionesHabituales(), DescripcionHabitualMapper::aDominio));
		servicio.setComprobantes(comprobantes);
		return servicio;
	}

	private static <A, B> List<B> convertir(List<A> origen, Function<A, B> conversion) {
		return new ArrayList<>(origen.stream().map(conversion).toList());
	}
}
