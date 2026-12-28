package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.EstadoCheque;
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
}
