package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Banco;
import com.facturacion.backend.puertos.in.GestionarBancos;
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
@RequestMapping("/api/bancos")
@RequiredArgsConstructor
class BancoController {

	private final GestionarBancos bancos;

	record BancoRequest(String nombre) {
	}

	record BancoResponse(Long id, String nombre) {
	}

	@GetMapping
	List<BancoResponse> listar() {
		return bancos.listar().entrySet().stream()
				.map(banco -> new BancoResponse(banco.getKey(), banco.getValue().getNombre())).toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	void registrar(@RequestBody BancoRequest solicitud) {
		bancos.registrar(new Banco(solicitud.nombre()));
	}

	@PutMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void modificar(@PathVariable Long id, @RequestBody BancoRequest solicitud) {
		bancos.modificar(id, new Banco(solicitud.nombre()));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void eliminar(@PathVariable Long id) {
		bancos.eliminar(id);
	}
}
