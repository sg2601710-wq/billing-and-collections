package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Factura;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class ComprobanteController {

	private static final String DEL_SERVICIO = "/api/empresas/{empresaId}/servicios/{servicioId}/comprobantes";
	private static final String UNO = DEL_SERVICIO + "/{id}";

	private final GestionarComprobantes comprobantes;

	@GetMapping("/api/comprobantes")
	List<ComprobanteResponse> listar() {
		return comprobantes.listar().stream().map(ComprobanteResponse::de).toList();
	}

	/** Lo muestra el formulario mientras se escribe el neto. */
	@GetMapping("/api/comprobantes/total-con-iva")
	String totalConIva(@RequestParam BigDecimal neto) {
		return HonorariosResponse.texto(Factura.conIva(neto));
	}

	@PostMapping(DEL_SERVICIO)
	@ResponseStatus(HttpStatus.CREATED)
	ComprobanteResponse generarEventual(@PathVariable Long empresaId, @PathVariable Long servicioId,
			@RequestParam TipoComprobante tipo, @RequestBody GestionarComprobantes.Datos datos) {
		return ComprobanteResponse.de(comprobantes.generarEventual(empresaId, servicioId, tipo, datos));
	}

	@PutMapping(UNO)
	ComprobanteResponse modificar(@PathVariable Long empresaId, @PathVariable Long servicioId, @PathVariable Long id,
			@RequestBody GestionarComprobantes.Datos datos) {
		return ComprobanteResponse.de(comprobantes.modificar(empresaId, servicioId, id, datos));
	}

	@DeleteMapping(UNO)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void eliminar(@PathVariable Long empresaId, @PathVariable Long servicioId, @PathVariable Long id) {
		comprobantes.eliminar(empresaId, servicioId, id);
	}
}
