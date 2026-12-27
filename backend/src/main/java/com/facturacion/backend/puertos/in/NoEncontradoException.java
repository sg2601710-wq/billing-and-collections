package com.facturacion.backend.puertos.in;

/** El mensaje se muestra a la persona usuaria. */
public class NoEncontradoException extends RuntimeException {

	public NoEncontradoException(String mensaje) {
		super(mensaje);
	}
}
