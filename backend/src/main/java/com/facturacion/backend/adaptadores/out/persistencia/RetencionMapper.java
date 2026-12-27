package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Retencion;

final class RetencionMapper {

	private RetencionMapper() {
	}

	static RetencionEmbeddable aEntidad(Retencion retencion) {
		return new RetencionEmbeddable(retencion.getNroCertificado(), retencion.getImporte(), retencion.getFecha());
	}

	static Retencion aDominio(RetencionEmbeddable fila) {
		return new Retencion(fila.nroCertificado(), fila.importe(), fila.fecha());
	}
}
