package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.ArchivoPDF;
import com.facturacion.backend.dominio.EnvioPDF;

final class EnvioPDFMapper {

	private EnvioPDFMapper() {
	}

	static EnvioPDFEmbeddable aEntidad(EnvioPDF envio, ArchivoPDFEntity archivo) {
		return new EnvioPDFEmbeddable(archivo, envio.isFueEnviado(), envio.getFechaEnvio(), envio.getMotivoFallo(),
				envio.isEsExterno(), envio.getEmail());
	}

	static EnvioPDF aDominio(EnvioPDFEmbeddable fila, ArchivoPDF archivo) {
		return new EnvioPDF(archivo, fila.fueEnviado(), fila.fechaEnvio(), fila.motivoFallo(), fila.esExterno(),
				fila.email());
	}
}
