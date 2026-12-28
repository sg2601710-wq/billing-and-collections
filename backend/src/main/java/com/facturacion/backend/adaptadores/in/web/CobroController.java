package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.EstadoCheque;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.puertos.in.RegistrarCobros;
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
class CobroController {

	private static final String DE_LA_EMPRESA = "/api/empresas/{empresaId}/cobros";
	private static final String COMPROBANTE = "/api/empresas/{empresaId}/comprobantes/{comprobanteId}";
	private static final String CHEQUE = "/api/cheques/{id}";

	private final RegistrarCobros cobros;

	record PropuestaResponse(ComprobanteResponse comprobante, String importe) {
	}

	/** Sin importe, devuelve los comprobantes que se pueden cobrar. */
	@GetMapping(DE_LA_EMPRESA + "/propuesta")
	List<PropuestaResponse> proponer(@PathVariable Long empresaId, @RequestParam(defaultValue = "0") BigDecimal monto,
			@RequestParam(required = false) Long elegido) {
		return cobros.proponer(empresaId, monto, elegido).stream()
				.map(propuesta -> new PropuestaResponse(ComprobanteResponse.de(propuesta.registrado()),
						HonorariosResponse.texto(propuesta.importe())))
				.toList();
	}

	@PostMapping(DE_LA_EMPRESA + "/efectivo")
	@ResponseStatus(HttpStatus.CREATED)
	void registrarEfectivo(@PathVariable Long empresaId, @RequestBody RegistrarCobros.DatosDeEfectivo datos) {
		cobros.registrarEfectivo(empresaId, datos);
	}

	@PostMapping(DE_LA_EMPRESA + "/transferencia")
	@ResponseStatus(HttpStatus.CREATED)
	void registrarTransferencia(@PathVariable Long empresaId, @RequestBody RegistrarCobros.DatosDeTransferencia datos) {
		cobros.registrarTransferencia(empresaId, datos);
	}

	@PostMapping(DE_LA_EMPRESA + "/cheque")
	@ResponseStatus(HttpStatus.CREATED)
	void registrarCheque(@PathVariable Long empresaId, @RequestBody RegistrarCobros.DatosDeCheque datos) {
		cobros.registrarCheque(empresaId, datos);
	}

	/** @param comprobante por ejemplo, «la factura 6261» */
	record AplicacionResponse(String comprobante, String importe) {
	}

	record ChequeResponse(Long id, String empresa, String nroCheque, String banco, String cuitEmisor, String monto,
			LocalDate fechaDeCobro, EstadoCheque estado, String bancoDestino, String destinatario, String motivoEntrega,
			LocalDate fechaRechazo, boolean demorado, List<AplicacionResponse> aplicaciones) {

		static ChequeResponse de(Long id, Cheque cheque) {
			return new ChequeResponse(id, cheque.getEmpresa().getNombre(), cheque.getNroCheque(),
					cheque.getBancoOrigen().getNombre(), cheque.getCuitEmisor(), HonorariosResponse.texto(cheque.getMonto()),
					cheque.getFechaPago(), cheque.getEstadoCheque(),
					cheque.getBancoDestino() == null ? null : cheque.getBancoDestino().getNombre(),
					cheque.getDestinatario(), cheque.getMotivoEntrega(), cheque.getFechaRechazo(),
					cheque.estaDemorado(LocalDate.now()),
					cheque.getAcreditaciones().stream()
							.map(acreditacion -> new AplicacionResponse(acreditacion.getComprobante().identificacion(),
									HonorariosResponse.texto(acreditacion.getMontoAplicado())))
							.toList());
		}
	}

	record EntregaRequest(String destinatario, String motivo) {
	}

	@GetMapping("/api/cheques")
	List<ChequeResponse> listarCheques() {
		return cobros.listarCheques().entrySet().stream()
				.map(cheque -> ChequeResponse.de(cheque.getKey(), cheque.getValue())).toList();
	}

	@PutMapping(CHEQUE + "/deposito")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void depositar(@PathVariable Long id, @RequestParam Long bancoId) {
		cobros.depositarCheque(id, bancoId);
	}

	@PutMapping(CHEQUE + "/entrega")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void entregar(@PathVariable Long id, @RequestBody EntregaRequest entrega) {
		cobros.entregarCheque(id, entrega.destinatario(), entrega.motivo());
	}

	/** Deshace la entrega o el depósito. */
	@DeleteMapping(CHEQUE + "/destino")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void volverAPendiente(@PathVariable Long id) {
		cobros.volverChequeAPendiente(id);
	}

	@PutMapping(CHEQUE + "/rechazo")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void rechazar(@PathVariable Long id) {
		cobros.rechazarCheque(id);
	}

	/** Cómo quedaría el cheque sin el rechazo. */
	@GetMapping(CHEQUE + "/sin-rechazo")
	ChequeResponse proponerSinRechazo(@PathVariable Long id) {
		return ChequeResponse.de(id, cobros.proponerSinRechazo(id));
	}

	@DeleteMapping(CHEQUE + "/rechazo")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void quitarRechazo(@PathVariable Long id) {
		cobros.quitarRechazo(id);
	}

	@PutMapping(CHEQUE + "/devolucion")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void devolver(@PathVariable Long id, @RequestBody EntregaRequest devolucion) {
		cobros.devolverCheque(id, devolucion.destinatario());
	}

	/** @param medio por ejemplo, «Transferencia 9001» o «Saldo en efectivo» */
	record AnticipoResponse(RegistrarCobros.Origen origen, String empresa, String medio, LocalDate fecha,
			String disponible) {
	}

	@GetMapping(COMPROBANTE + "/anticipos")
	List<AnticipoResponse> listarAnticipos(@PathVariable Long empresaId, @PathVariable Long comprobanteId) {
		return cobros.listarAnticipos(empresaId, comprobanteId).stream()
				.map(anticipo -> new AnticipoResponse(anticipo.origen(), anticipo.empresa().getNombre(),
						medio(anticipo.pago()), anticipo.pago() == null ? null : anticipo.pago().getFechaPago(),
						HonorariosResponse.texto(anticipo.disponible())))
				.toList();
	}

	/** @param reducidos importes para volver a confirmar; faltan si se aplicaron */
	record AplicadosResponse(List<String> reducidos) {
	}

	@PostMapping(COMPROBANTE + "/anticipos")
	AplicadosResponse aplicarAnticipos(@PathVariable Long empresaId, @PathVariable Long comprobanteId,
			@RequestBody List<RegistrarCobros.Uso> usos) {
		return new AplicadosResponse(cobros.aplicarAnticipos(empresaId, comprobanteId, usos)
				.map(importes -> importes.stream().map(HonorariosResponse::texto).toList()).orElse(null));
	}

	record AporteResponse(LocalDate fecha, String recibido, String aporte, String aplicado) {
	}

	record AplicadaResponse(RegistrarCobros.Origen origen, String empresa, String medio, LocalDate fechaDelPago,
			String recibido, LocalDate fecha, LocalDate desde, String importe, boolean esAnticipo, boolean vigente,
			List<AporteResponse> aportes) {
	}

	record RetencionResponse(String nroCertificado, String importe, LocalDate fecha) {
	}

	/** Los importes faltan si el comprobante no suma deuda. */
	record DetalleResponse(ComprobanteResponse comprobante, String cobrado, String retenido,
			String excedenteDeRetenciones, String diferenciaAceptada, boolean admiteAceptarDiferencia,
			List<AplicadaResponse> aplicaciones, List<RetencionResponse> retenciones) {
	}

	@GetMapping(COMPROBANTE)
	DetalleResponse detallar(@PathVariable Long empresaId, @PathVariable Long comprobanteId) {
		LocalDate hoy = LocalDate.now();
		RegistrarCobros.Detalle detalle = cobros.detallar(empresaId, comprobanteId);
		Comprobante comprobante = detalle.registrado().comprobante();
		List<Acreditacion> vigentes = detalle.registrado().cobros(hoy);
		boolean sumaDeuda = comprobante.estado(vigentes, hoy).isPresent();
		return new DetalleResponse(ComprobanteResponse.de(detalle.registrado()),
				HonorariosResponse.texto(vigentes.stream().map(Acreditacion::getMontoAplicado).reduce(BigDecimal.ZERO, BigDecimal::add)),
				HonorariosResponse.texto(comprobante.retenido(hoy)),
				sumaDeuda ? HonorariosResponse.texto(comprobante.excedenteDeRetenciones(vigentes, hoy)) : null,
				HonorariosResponse.texto(comprobante.getDiferenciaAceptada()),
				sumaDeuda && comprobante.admiteAceptarDiferencia(vigentes, hoy),
				detalle.aplicaciones().stream().map(CobroController::aplicada).toList(),
				comprobante.getRetenciones().stream().map(retencion -> new RetencionResponse(retencion.getNroCertificado(),
						HonorariosResponse.texto(retencion.getImporte()), retencion.getFecha())).toList());
	}

	private static AplicadaResponse aplicada(RegistrarCobros.Aplicacion aplicacion) {
		Pago pago = aplicacion.pago();
		return new AplicadaResponse(aplicacion.origen(), aplicacion.empresa().getNombre(), medio(pago),
				pago == null ? null : pago.getFechaPago(), pago == null ? null : HonorariosResponse.texto(pago.getMonto()),
				aplicacion.fecha(), aplicacion.desde(), HonorariosResponse.texto(aplicacion.importe()),
				aplicacion.esAnticipo(), pago == null || pago.estaVigente(LocalDate.now()),
				aplicacion.aportes().stream().map(aporte -> new AporteResponse(aporte.fecha(),
						HonorariosResponse.texto(aporte.recibido()), HonorariosResponse.texto(aporte.aporte()),
						HonorariosResponse.texto(aporte.aplicado()))).toList());
	}

	private static String medio(Pago pago) {
		return pago == null ? "Saldo en efectivo" : ComprobanteResponse.medio(pago, LocalDate.now());
	}

	record AplicacionRequest(RegistrarCobros.Origen origen, LocalDate desde, boolean esAnticipo, BigDecimal importe) {
	}

	/** Con importe cero la deshace. */
	@PutMapping(COMPROBANTE + "/aplicaciones")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void corregirAplicacion(@PathVariable Long empresaId, @PathVariable Long comprobanteId,
			@RequestBody AplicacionRequest aplicacion) {
		cobros.corregirAplicacion(empresaId, comprobanteId, aplicacion.origen(), aplicacion.desde(),
				aplicacion.esAnticipo(), aplicacion.importe());
	}

	record ExcedenteResponse(Long pagoId, String medio, LocalDate fecha, String recibido, String disponible,
			String descartado) {
	}

	@GetMapping("/api/empresas/{empresaId}/excedentes")
	List<ExcedenteResponse> listarConExcedente(@PathVariable Long empresaId) {
		return cobros.listarConExcedente(empresaId).entrySet().stream()
				.map(pago -> new ExcedenteResponse(pago.getKey(), medio(pago.getValue()), pago.getValue().getFechaPago(),
						HonorariosResponse.texto(pago.getValue().getMonto()),
						HonorariosResponse.texto(pago.getValue().disponible()),
						HonorariosResponse.texto(pago.getValue().getMontoDescartado())))
				.toList();
	}

	@PutMapping("/api/pagos/{pagoId}/descarte")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void descartar(@PathVariable Long pagoId, @RequestParam BigDecimal importe) {
		cobros.descartar(pagoId, importe);
	}
}
