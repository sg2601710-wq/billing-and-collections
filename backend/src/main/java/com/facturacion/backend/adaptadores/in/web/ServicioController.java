package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.puertos.in.GestionarServicios;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresas/{empresaId}/servicios")
@RequiredArgsConstructor
class ServicioController {

	private final GestionarServicios servicios;

	@GetMapping
	List<ServicioResponse> listar(@PathVariable Long empresaId) {
		return servicios.listar(empresaId).entrySet().stream()
				.map(servicio -> ServicioResponse.de(servicio.getKey(), servicio.getValue())).toList();
	}

	@GetMapping("/{id}")
	ServicioResponse buscar(@PathVariable Long empresaId, @PathVariable Long id) {
		return ServicioResponse.de(id, servicios.buscar(empresaId, id));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	ServicioResponse registrar(@PathVariable Long empresaId, @RequestBody ServicioRequest solicitud) {
		return buscar(empresaId, servicios.registrar(empresaId, solicitud.aDominio()));
	}

	@PutMapping("/{id}")
	ServicioResponse modificar(@PathVariable Long empresaId, @PathVariable Long id,
			@RequestBody ServicioRequest solicitud) {
		servicios.modificar(empresaId, id, solicitud.aDominio());
		return buscar(empresaId, id);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void eliminar(@PathVariable Long empresaId, @PathVariable Long id) {
		servicios.eliminar(empresaId, id);
	}
}
