package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Factura;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarHonorarios;
import java.math.BigDecimal;
import java.time.LocalDate;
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

	/** No hace falta el servicio, porque estos cambios no dependen de él. */
	private static final String DE_LA_EMPRESA = "/api/empresas/{empresaId}/comprobantes/{id}";
	private static final String RETENCION = DE_LA_EMPRESA + "/retenciones/{indice}";

	private final GestionarComprobantes comprobantes;
	private final GestionarHonorarios honorarios;

	@GetMapping("/api/comprobantes")
	List<ComprobanteResponse> listar() {
		return comprobantes.listar().stream().map(ComprobanteResponse::de).toList();
	}

	record DeudaResponse(Long empresaId, String empresa, String cuit, String saldo, String vencido, String anticipo,
			List<ComprobanteResponse> comprobantes) {

		static DeudaResponse de(GestionarComprobantes.Deuda deuda, LocalDate cierre) {
			return new DeudaResponse(deuda.empresaId(), deuda.empresa().getNombre(), deuda.empresa().getCuit(),
					HonorariosResponse.texto(deuda.saldo()), HonorariosResponse.texto(deuda.vencido()),
					HonorariosResponse.texto(deuda.anticipo()),
					deuda.comprobantes().stream().map(registrado -> ComprobanteResponse.de(registrado, cierre)).toList());
		}
	}

	/** Para el aviso de la pantalla inicial. */
	@GetMapping("/api/comprobantes/incompletos")
	int contarIncompletos() {
		return (int) comprobantes.listar().stream()
				.filter(registrado -> !registrado.comprobante().datosFaltantes(registrado.empresa()).isEmpty()).count();
	}

	/** Al cierre de ese día, que puede ser hoy o uno anterior. */
	@GetMapping("/api/empresas/{empresaId}/deuda")
	DeudaResponse consultarDeuda(@PathVariable Long empresaId, @RequestParam LocalDate cierre) {
		return DeudaResponse.de(comprobantes.consultarDeuda(empresaId, cierre), cierre);
	}

	@GetMapping("/api/deudas-vencidas")
	List<DeudaResponse> listarVencidas() {
		return comprobantes.listarVencidas().stream().map(deuda -> DeudaResponse.de(deuda, LocalDate.now())).toList();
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

	@PostMapping(DE_LA_EMPRESA + "/retenciones")
	@ResponseStatus(HttpStatus.CREATED)
	void registrarRetencion(@PathVariable Long empresaId, @PathVariable Long id,
			@RequestBody GestionarComprobantes.DatosDeRetencion datos) {
		comprobantes.registrarRetencion(empresaId, id, datos);
	}

	@PutMapping(RETENCION)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void corregirRetencion(@PathVariable Long empresaId, @PathVariable Long id, @PathVariable int indice,
			@RequestParam BigDecimal original, @RequestBody GestionarComprobantes.DatosDeRetencion datos) {
		comprobantes.corregirRetencion(empresaId, id, indice, original, datos);
	}

	@DeleteMapping(RETENCION)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void eliminarRetencion(@PathVariable Long empresaId, @PathVariable Long id, @PathVariable int indice,
			@RequestParam BigDecimal original) {
		comprobantes.eliminarRetencion(empresaId, id, indice, original);
	}

	record TrasladoRequest(TipoComprobante tipo, String nro, BigDecimal importe, boolean confirmada) {
	}

	@PostMapping(RETENCION + "/traslado")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void trasladarRetencion(@PathVariable Long empresaId, @PathVariable Long id, @PathVariable int indice,
			@RequestParam BigDecimal original, @RequestBody TrasladoRequest traslado) {
		comprobantes.trasladarRetencion(empresaId, id, indice, original, traslado.tipo(), traslado.nro(),
				traslado.importe(), traslado.confirmada());
	}

	@PutMapping(DE_LA_EMPRESA + "/diferencia-aceptada")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void aceptarDiferencia(@PathVariable Long empresaId, @PathVariable Long id) {
		comprobantes.aceptarDiferencia(empresaId, id);
	}

	@DeleteMapping(DE_LA_EMPRESA + "/diferencia-aceptada")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void quitarDiferencia(@PathVariable Long empresaId, @PathVariable Long id) {
		comprobantes.quitarDiferencia(empresaId, id);
	}

	/** @param servicioId falta si es un trabajo eventual, que pasa entero */
	record ReasignacionRequest(Long empresaId, Long servicioId, boolean confirmada) {
	}

	@PutMapping(DE_LA_EMPRESA + "/destino")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reasignar(@PathVariable Long empresaId, @PathVariable Long id, @RequestBody ReasignacionRequest destino) {
		comprobantes.reasignar(empresaId, id, destino.empresaId(), destino.servicioId(), destino.confirmada());
	}

	/**
	 * @param honorario el que rige en su mes, sin IVA en las facturas
	 * @param totalPropuesto el que tendría con ese honorario
	 * @param conIva la diferencia con IVA; falta en los recibos
	 */
	record DiferenciaResponse(ComprobanteResponse comprobante, String honorario, String totalPropuesto, String importe,
			String conIva, boolean quitada) {

		static DiferenciaResponse de(GestionarHonorarios.Diferencia diferencia) {
			boolean esFactura = diferencia.registrado().comprobante() instanceof Factura;
			return new DiferenciaResponse(ComprobanteResponse.de(diferencia.registrado()),
					HonorariosResponse.texto(diferencia.honorario()),
					HonorariosResponse.texto(esFactura ? Factura.conIva(diferencia.honorario())
							: diferencia.registrado().comprobante().getMontoTotal().add(diferencia.importe())),
					HonorariosResponse.texto(diferencia.importe()),
					esFactura ? HonorariosResponse.texto(Factura.conIva(diferencia.importe())) : null, diferencia.quitada());
		}
	}

	@GetMapping("/api/diferencias-de-honorarios")
	List<DiferenciaResponse> listarDiferencias() {
		return honorarios.listarDiferencias().stream().map(DiferenciaResponse::de).toList();
	}

	@PutMapping(DE_LA_EMPRESA + "/aviso-de-diferencia")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void incluirEnElAviso(@PathVariable Long empresaId, @PathVariable Long id) {
		comprobantes.avisarDiferencia(empresaId, id, true);
	}

	@DeleteMapping(DE_LA_EMPRESA + "/aviso-de-diferencia")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void quitarDelAviso(@PathVariable Long empresaId, @PathVariable Long id) {
		comprobantes.avisarDiferencia(empresaId, id, false);
	}
}
