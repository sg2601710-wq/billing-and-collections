package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.HistoricoHonorario;

final class HistoricoHonorarioMapper {

	private HistoricoHonorarioMapper() {
	}

	static HistoricoHonorarioEmbeddable aEntidad(HistoricoHonorario honorario) {
		return new HistoricoHonorarioEmbeddable(honorario.getTipoComprobante(), honorario.getFechaDesde(),
				honorario.getFechaHasta(), honorario.getMonto(), honorario.getPorcentaje(), honorario.getFechaRegistro());
	}

	static HistoricoHonorario aDominio(HistoricoHonorarioEmbeddable fila) {
		return new HistoricoHonorario(fila.tipoComprobante(), fila.fechaDesde(), fila.fechaHasta(), fila.monto(),
				fila.porcentaje(), fila.fechaRegistro());
	}
}
