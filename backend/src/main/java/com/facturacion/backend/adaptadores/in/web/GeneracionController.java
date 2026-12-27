package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.puertos.in.GenerarComprobantes;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/comprobantes")
@RequiredArgsConstructor
class GeneracionController {

	private final GenerarComprobantes generacion;

	@GetMapping("/pendientes")
	List<PendienteResponse> pendientes() {
		return generacion.pendientes().stream().map(PendienteResponse::de).toList();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void generar(@RequestBody List<GenerarComprobantes.Pedido> pedidos) {
		generacion.generar(pedidos);
	}
}
