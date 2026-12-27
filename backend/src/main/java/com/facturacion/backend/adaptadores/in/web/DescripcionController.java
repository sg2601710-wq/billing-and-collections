package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.puertos.in.GestionarDescripciones;
import java.time.YearMonth;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Se consultan con el servicio. Cada una se identifica por su primer mes, por ejemplo 2026-05. */
@RestController
@RequestMapping("/api/empresas/{empresaId}/servicios/{servicioId}/descripciones")
@RequiredArgsConstructor
class DescripcionController {

	private final GestionarDescripciones descripciones;

	@PostMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void registrar(@PathVariable Long empresaId, @PathVariable Long servicioId, @RequestBody DescripcionRequest solicitud) {
		descripciones.cargar(empresaId, servicioId, null, solicitud.aDominio());
	}

	@PutMapping("/{mes}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void corregir(@PathVariable Long empresaId, @PathVariable Long servicioId, @PathVariable YearMonth mes,
			@RequestBody DescripcionRequest solicitud) {
		descripciones.cargar(empresaId, servicioId, mes, solicitud.aDominio());
	}

	@DeleteMapping("/{mes}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void eliminar(@PathVariable Long empresaId, @PathVariable Long servicioId, @PathVariable YearMonth mes) {
		descripciones.eliminar(empresaId, servicioId, mes);
	}
}
