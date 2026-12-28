package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Comprobante;

final class AcreditacionMapper {

	private AcreditacionMapper() {
	}

	static AcreditacionEmbeddable aEntidad(Acreditacion acreditacion, ComprobanteEntity comprobante) {
		return new AcreditacionEmbeddable(comprobante, acreditacion.getMontoAplicado(), acreditacion.getFecha(),
				acreditacion.isEsAnticipo());
	}

	static Acreditacion aDominio(AcreditacionEmbeddable fila, Comprobante comprobante) {
		return new Acreditacion(comprobante, fila.montoAplicado(), fila.fecha(), fila.esAnticipo());
	}
}
