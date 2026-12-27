package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.VigenciaServicio;

final class VigenciaServicioMapper {

	private VigenciaServicioMapper() {
	}

	static VigenciaServicioEmbeddable aEntidad(VigenciaServicio vigencia) {
		return new VigenciaServicioEmbeddable(vigencia.getPeriodoDesde(), vigencia.getPeriodoHasta(), vigencia.getTipoComprobante());
	}

	static VigenciaServicio aDominio(VigenciaServicioEmbeddable fila) {
		return new VigenciaServicio(fila.periodoDesde(), fila.periodoHasta(), fila.tipoComprobante());
	}
}
