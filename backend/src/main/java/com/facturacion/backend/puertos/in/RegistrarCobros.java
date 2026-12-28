package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.TipoCuenta;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** En las aplicaciones va cuánto se aplica a cada comprobante, según su id. Lo que sobra queda como anticipo. */
public interface RegistrarCobros {

	record DatosDeEfectivo(LocalDate fecha, BigDecimal monto, Map<Long, BigDecimal> aplicaciones) {
	}

	record DatosDeTransferencia(LocalDate fecha, BigDecimal monto, Map<Long, BigDecimal> aplicaciones,
			String nroOperacion, Long bancoOrigenId, Long bancoDestinoId, TipoCuenta tipoCuenta) {
	}

	/** La fecha es la de cobro del cheque. */
	record DatosDeCheque(LocalDate fecha, BigDecimal monto, Map<Long, BigDecimal> aplicaciones, String nroCheque,
			String cuitEmisor, Long bancoOrigenId) {
	}

	record Propuesta(Registrado registrado, BigDecimal importe) {
	}

	/**
	 * Todos los comprobantes que la empresa puede pagar, con lo que se propone aplicar a cada uno.
	 *
	 * @param elegidoId comprobante que se cubre antes que los demás; puede faltar (RN-023)
	 */
	List<Propuesta> proponer(Long empresaId, BigDecimal monto, Long elegidoId);

	void registrarEfectivo(Long empresaId, DatosDeEfectivo datos);

	void registrarTransferencia(Long empresaId, DatosDeTransferencia datos);

	void registrarCheque(Long empresaId, DatosDeCheque datos);

	/** Los de todas las empresas por id, ordenados por fecha de cobro. */
	Map<Long, Cheque> listarCheques();

	void depositarCheque(Long id, Long bancoId);

	void entregarCheque(Long id, String destinatario, String motivo);

	/** Deshace la entrega o el depósito. */
	void volverChequeAPendiente(Long id);

	/** Restituye la deuda que cubría. */
	void rechazarCheque(Long id);

	/** Registra a quién se devolvió uno rechazado. */
	void devolverCheque(Long id, String destinatario);

	/**
	 * Cómo quedaría el cheque si se quita un rechazo erróneo. Lo que ya se pagó por otro medio pasa a ser anticipo
	 * (RF-019).
	 */
	Cheque proponerSinRechazo(Long id);

	void quitarRechazo(Long id);
}
