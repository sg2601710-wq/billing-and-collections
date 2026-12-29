package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Deuda;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Los archivos que se descargan desde «Reportes» (RF-033 y RF-034). */
@RestController
class ReporteController {

	private static final MediaType EXCEL = MediaType
			.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

	private final GestionarComprobantes comprobantes;
	private final Resource firma;

	ReporteController(GestionarComprobantes comprobantes, @Value("${facturacion.firma}") Resource firma) {
		this.comprobantes = comprobantes;
		this.firma = firma;
	}

	/** @param empresaId falta para incluir a todas las que deben */
	@GetMapping("/api/reportes/deudas.xlsx")
	ResponseEntity<byte[]> deudasEnExcel(@RequestParam LocalDate cierre, @RequestParam(required = false) Long empresaId) {
		return archivo(EXCEL, ReporteEnExcel.deudas(deudas(cierre, empresaId), cierre));
	}

	/** @param empresaId falta para incluir a todas las que deben */
	@GetMapping("/api/reportes/deudas.pdf")
	ResponseEntity<byte[]> deudasEnPdf(@RequestParam LocalDate cierre, @RequestParam(required = false) Long empresaId) {
		return archivo(MediaType.APPLICATION_PDF, ReporteEnPdf.deudas(deudas(cierre, empresaId), cierre, firma));
	}

	private List<Deuda> deudas(LocalDate cierre, Long empresaId) {
		List<Deuda> deudas = empresaId == null ? comprobantes.listarDeudas(cierre)
				: List.of(comprobantes.consultarDeuda(empresaId, cierre)).stream()
						.filter(deuda -> deuda.saldo().signum() > 0).toList();
		if (deudas.isEmpty()) {
			throw new ReglaDeNegocioException(empresaId == null ? "Ninguna empresa debía nada en esa fecha."
					: "Esa empresa no debía nada en esa fecha.");
		}
		return deudas;
	}

	/** @param incompletos los que quedan afuera del archivo */
	record CantidadResponse(int completos, int incompletos) {
	}

	@GetMapping("/api/reportes/comprobantes")
	CantidadResponse contar(@RequestParam LocalDate desde, @RequestParam LocalDate hasta) {
		Map<Boolean, List<Registrado>> porCompletos = entre(desde, hasta);
		return new CantidadResponse(porCompletos.get(true).size(), porCompletos.get(false).size());
	}

	@GetMapping("/api/reportes/comprobantes.xlsx")
	ResponseEntity<byte[]> comprobantesEnExcel(@RequestParam LocalDate desde, @RequestParam LocalDate hasta) {
		List<Registrado> completos = entre(desde, hasta).get(true);
		if (completos.isEmpty()) {
			throw new ReglaDeNegocioException("No hay comprobantes completos entre esas fechas.");
		}
		return archivo(EXCEL, ReporteEnExcel.comprobantes(completos));
	}

	/** Ambas fechas incluidas. Con «true» los completos y con «false» los demás. */
	private Map<Boolean, List<Registrado>> entre(LocalDate desde, LocalDate hasta) {
		if (desde.isAfter(hasta)) {
			throw new ReglaDeNegocioException("La fecha desde tiene que ser anterior a la fecha hasta.");
		}
		return comprobantes.listar().stream().filter(registrado -> {
			LocalDate emision = registrado.comprobante().getFechaEmision();
			return !emision.isBefore(desde) && !emision.isAfter(hasta);
		}).collect(Collectors.partitioningBy(
				registrado -> registrado.comprobante().datosFaltantes(registrado.empresa()).isEmpty()));
	}

	private static ResponseEntity<byte[]> archivo(MediaType tipo, byte[] contenido) {
		return ResponseEntity.ok().contentType(tipo).body(contenido);
	}
}
