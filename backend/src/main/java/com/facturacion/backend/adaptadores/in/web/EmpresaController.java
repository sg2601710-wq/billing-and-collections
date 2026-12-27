package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.puertos.in.ConsultarEmpresas;
import com.facturacion.backend.puertos.in.EliminarEmpresa;
import com.facturacion.backend.puertos.in.ModificarEmpresa;
import com.facturacion.backend.puertos.in.RegistrarEmpresa;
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

	private final RegistrarEmpresa registrarEmpresa;
	private final ModificarEmpresa modificarEmpresa;
	private final EliminarEmpresa eliminarEmpresa;
	private final ConsultarEmpresas consultarEmpresas;

	@GetMapping
	List<EmpresaResponse> listar() {
		return consultarEmpresas.listar().entrySet().stream()
				.map(empresa -> EmpresaResponse.de(empresa.getKey(), empresa.getValue())).toList();
	}

	@GetMapping("/{id}")
	EmpresaResponse buscar(@PathVariable Long id) {
		return EmpresaResponse.de(id, consultarEmpresas.buscar(id));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	EmpresaResponse registrar(@RequestBody EmpresaRequest solicitud) {
		return buscar(registrarEmpresa.registrar(solicitud.aDominio()));
	}

	@PutMapping("/{id}")
	EmpresaResponse modificar(@PathVariable Long id, @RequestBody EmpresaRequest solicitud) {
		modificarEmpresa.modificar(id, solicitud.aDominio());
		return buscar(id);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void eliminar(@PathVariable Long id) {
		eliminarEmpresa.eliminar(id);
	}
}
