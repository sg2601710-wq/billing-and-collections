package com.facturacion.backend.dominio;

/** El mensaje se muestra a la persona usuaria: dice qué pasó y qué hacer (RNF-03). */
public class ReglaDeNegocioException extends RuntimeException {

	public ReglaDeNegocioException(String mensaje) {
		super(mensaje);
	}
}
