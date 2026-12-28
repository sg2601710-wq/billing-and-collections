package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarHonorarios;
import com.facturacion.backend.puertos.in.GestionarServicios;
import java.time.YearMonth;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Cada honorario se identifica por su tipo de comprobante y el mes en que empieza, por ejemplo FACTURA/2026-05. */
@RestController
@RequestMapping("/api/empresas/{empresaId}/servicios/{servicioId}/honorarios")
@RequiredArgsConstructor
class HonorarioController {

	private final GestionarHonorarios honorarios;
	private final GestionarServicios servicios;

	@GetMapping
	HonorariosResponse listar(@PathVariable Long empresaId, @PathVariable Long servicioId) {
		return HonorariosResponse.de(servicios.buscar(empresaId, servicioId));
	}

	@PostMapping("/{tipo}/calculo")
	CambioDeHonorarioResponse calcular(@PathVariable Long empresaId, @PathVariable Long servicioId,
			@PathVariable TipoComprobante tipo, @RequestParam(required = false) YearMonth corregido,
			@RequestBody HonorarioRequest solicitud) {
		return CambioDeHonorarioResponse
				.de(honorarios.calcular(empresaId, servicioId, corregido, solicitud.aDominio(tipo)));
	}

	/** Devuelve cuántos comprobantes ya generados quedaron con otro importe. */
	@PostMapping("/{tipo}")
	int registrar(@PathVariable Long empresaId, @PathVariable Long servicioId,
			@PathVariable TipoComprobante tipo, @RequestBody HonorarioRequest solicitud) {
		return honorarios.cargar(empresaId, servicioId, null, solicitud.aDominio(tipo)).size();
	}

	@PutMapping("/{tipo}/{mes}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void corregir(@PathVariable Long empresaId, @PathVariable Long servicioId,
			@PathVariable TipoComprobante tipo, @PathVariable YearMonth mes,
			@RequestBody HonorarioRequest solicitud) {
		honorarios.cargar(empresaId, servicioId, mes, solicitud.aDominio(tipo));
	}

	@DeleteMapping("/{tipo}/{mes}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void eliminar(@PathVariable Long empresaId, @PathVariable Long servicioId,
			@PathVariable TipoComprobante tipo, @PathVariable YearMonth mes) {
		honorarios.eliminar(empresaId, servicioId, tipo, mes);
	}

	@PutMapping("/proximo-ajuste")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void definirProximoAjuste(@PathVariable Long empresaId, @PathVariable Long servicioId,
			@RequestBody ProximoAjusteRequest solicitud) {
		honorarios.definirProximoAjuste(empresaId, servicioId, solicitud.fecha());
	}
}
