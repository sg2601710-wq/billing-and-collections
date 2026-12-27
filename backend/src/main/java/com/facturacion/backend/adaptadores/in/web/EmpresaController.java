package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.puertos.in.GestionarEmpresas;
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
@RequestMapping("/api/empresas")
@RequiredArgsConstructor
class EmpresaController {

	private final GestionarEmpresas empresas;

	@GetMapping
	List<EmpresaResponse> listar() {
		return empresas.listar().entrySet().stream()
				.map(empresa -> EmpresaResponse.de(empresa.getKey(), empresa.getValue())).toList();
	}

	@GetMapping("/{id}")
	EmpresaResponse buscar(@PathVariable Long id) {
		return EmpresaResponse.de(id, empresas.buscar(id));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	EmpresaResponse registrar(@RequestBody EmpresaRequest solicitud) {
		return buscar(empresas.registrar(solicitud.aDominio()));
	}

	@PutMapping("/{id}")
	EmpresaModificadaResponse modificar(@PathVariable Long id, @RequestBody EmpresaRequest solicitud) {
		List<Comprobante> completados = empresas.modificar(id, solicitud.aDominio());
		return EmpresaModificadaResponse.de(buscar(id), completados);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void eliminar(@PathVariable Long id) {
		empresas.eliminar(id);
	}
}
