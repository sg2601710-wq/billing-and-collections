package com.facturacion.backend.dominio;

import lombok.Getter;

@Getter
public class Banco {

	private final String nombre;

	public Banco(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			throw new ReglaDeNegocioException("Ingresá el nombre del banco.");
		}
		this.nombre = nombre.strip();
	}

	/** Sin distinguir mayúsculas. */
	public boolean esElMismoQue(Banco otro) {
		return nombre.equalsIgnoreCase(otro.nombre);
	}
}
