package com.facturacion.backend.dominio;

import lombok.Getter;

/** El mensaje se muestra a la persona usuaria: dice qué pasó y qué hacer (RNF-03). */
public class ReglaDeNegocioException extends RuntimeException {

	/** Si la persona usuaria puede confirmar la operación de todas formas. */
	@Getter
	private final boolean confirmable;

	public ReglaDeNegocioException(String mensaje) {
		this(mensaje, false);
	}

	public ReglaDeNegocioException(String mensaje, boolean confirmable) {
		super(mensaje);
		this.confirmable = confirmable;
	}
}
