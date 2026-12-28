package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.dominio.TipoCuenta;
import com.facturacion.backend.puertos.in.GestionarComprobantes.DatosDeRetencion;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Registra los pagos y decide a qué comprobantes se aplican. */
public interface RegistrarCobros {

	/**
	 * Los comprobantes se indican por su id.
	 *
	 * @param retenciones las que se registran junto al cobro (RF-023)
	 * @param descartar si lo que sobra se descarta. Si no, queda como anticipo (RF-024)
	 */
	record Reparto(Map<Long, BigDecimal> aplicaciones, Map<Long, DatosDeRetencion> retenciones, boolean descartar) {
	}

	record DatosDeEfectivo(LocalDate fecha, BigDecimal monto, Reparto reparto) {
	}

	record DatosDeTransferencia(LocalDate fecha, BigDecimal monto, Reparto reparto,
			String nroOperacion, Long bancoOrigenId, Long bancoDestinoId, TipoCuenta tipoCuenta) {
	}

	/** La fecha es la de cobro del cheque. */
	record DatosDeCheque(LocalDate fecha, BigDecimal monto, Reparto reparto, String nroCheque,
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

	/**
	 * De dónde sale un anticipo: una transferencia o un cheque, o el saldo en efectivo de una empresa, que junta varios
	 * cobros.
	 *
	 * @param pagoId falta si es el saldo en efectivo
	 */
	record Origen(Long pagoId, Long empresaId) {
	}

	/** @param pago falta si es el saldo en efectivo */
	record Anticipo(Origen origen, Empresa empresa, Pago pago, BigDecimal disponible) {
	}

	/** Los que se pueden usar en el comprobante: los de su empresa y los de otras con el mismo CUIT (RF-018). */
	List<Anticipo> listarAnticipos(Long empresaId, Long comprobanteId);

	record Uso(Origen origen, BigDecimal importe) {
	}

	/**
	 * Aplica los anticipos, salvo que juntos superen la deuda. En ese caso no aplica nada y devuelve los importes
	 * reducidos desde el último, para volver a confirmar (RF-018).
	 */
	Optional<List<BigDecimal>> aplicarAnticipos(Long empresaId, Long comprobanteId, List<Uso> usos);

	/** Un cobro que formaba el saldo en efectivo, con lo que sumó y lo que se usó de él. */
	record Aporte(Long pagoId, LocalDate fecha, BigDecimal recibido, BigDecimal aporte, BigDecimal aplicado) {
	}

	/**
	 * Lo que un pago cubre de un comprobante.
	 *
	 * @param pago falta si es el saldo en efectivo
	 * @param fecha la que se muestra
	 * @param desde desde cuándo reduce la deuda
	 * @param aportes solo si es el saldo en efectivo
	 */
	record Aplicacion(Origen origen, Empresa empresa, Pago pago, LocalDate fecha, LocalDate desde, BigDecimal importe,
			boolean esAnticipo, List<Aporte> aportes) {
	}

	record Detalle(Registrado registrado, List<Aplicacion> aplicaciones) {
	}

	Detalle detallar(Long empresaId, Long comprobanteId);

	/** Cambia el importe desde la fecha original, sin afectar otras aplicaciones. Con cero la deshace (RF-018). */
	void corregirAplicacion(Long empresaId, Long comprobanteId, Origen origen, LocalDate desde, boolean esAnticipo,
			BigDecimal importe);

	/** Los pagos de la empresa con algo disponible o descartado, por id y ordenados por fecha. */
	Map<Long, Pago> listarConExcedente(Long empresaId);

	/** Reemplaza lo descartado del pago. Con cero vuelve a quedar como anticipo. */
	void descartar(Long pagoId, BigDecimal importe);

	/** Pasa lo aplicado, o una parte, a otro comprobante de la empresa o de otra con el mismo CUIT (RN-178). */
	void trasladarAplicacion(Long empresaId, Long comprobanteId, Origen origen, LocalDate desde, boolean esAnticipo,
			BigDecimal importe, TipoComprobante tipo, String nro);

	record DetalleDePago(Long empresaId, Pago pago) {
	}

	DetalleDePago detallarPago(Long pagoId);

	/** Los de todas las empresas por id, ordenados por fecha de pago (RF-021). */
	Map<Long, DetalleDePago> listarPagos();

	/**
	 * Según el medio de pago, algunos datos no se usan.
	 *
	 * @param aplicaciones lo que sigue cubriendo de cada comprobante, en el orden en que los devuelve el pago
	 * @param confirmada guardar aunque la fecha sea anterior a la emisión de un comprobante (RF-008)
	 */
	record DatosDePago(LocalDate fecha, BigDecimal monto, List<BigDecimal> aplicaciones, String nroOperacion,
			Long bancoOrigenId, Long bancoDestinoId, TipoCuenta tipoCuenta, String nroCheque, String cuitEmisor,
			boolean confirmada) {
	}

	void corregirPago(Long pagoId, DatosDePago datos);

	/** Todo lo que cubría vuelve a deberse (RF-010 y RF-011). */
	void eliminarPago(Long pagoId);

	/** El banco revirtió la transferencia. Todo lo que cubría vuelve a deberse (RN-170 a RN-173). */
	void cancelarTransferencia(Long pagoId);

	/** Lo que ya se pagó por otro medio pasa a ser anticipo. */
	void quitarCancelacion(Long pagoId);
}
