package com.facturacion.backend.puertos.out;

/** Saca el texto de un PDF, para reconocer de qué comprobante es. */
public interface LectorDePdf {

	/** El de la primera página. Vacío si no se puede leer o es una imagen, como un documento escaneado. */
	String leer(byte[] contenido);
}
