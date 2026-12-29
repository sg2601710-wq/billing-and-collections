package com.facturacion.backend.adaptadores.in.web;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Apaga el sistema desde el botón «Salir» (RNF-04). */
@RestController
@RequiredArgsConstructor
class SistemaController {

	private final ConfigurableApplicationContext contexto;

	/**
	 * Al cerrarse, Spring espera a que terminen los pedidos en curso, incluido este. Exige JSON para que otra página web
	 * abierta en el navegador no lo pueda apagar.
	 */
	@PostMapping(path = "/api/salir", consumes = MediaType.APPLICATION_JSON_VALUE)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void salir() {
		Thread.ofPlatform().name("salir").start(() -> System.exit(SpringApplication.exit(contexto)));
	}
}
