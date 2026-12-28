package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Cheque extends Pago {

	private static final int DIAS_HASTA_EL_AVISO = 20;

	private String nroCheque;
	private String cuitEmisor;
	private Banco bancoOrigen;
	private EstadoCheque estadoCheque;
	private Banco bancoDestino;
	private String destinatario;
	private String motivoEntrega;
	private LocalDate fechaRechazo;

	public Cheque(Empresa empresa, LocalDate fechaPago, BigDecimal monto, LocalDate fechaRegistro,
			BigDecimal montoDescartado, List<Acreditacion> acreditaciones,
			String nroCheque, String cuitEmisor, Banco bancoOrigen, EstadoCheque estadoCheque) {
		super(empresa, fechaPago, monto, fechaRegistro, montoDescartado, acreditaciones);
		this.nroCheque = nroCheque;
		this.cuitEmisor = cuitEmisor;
		this.bancoOrigen = bancoOrigen;
		this.estadoCheque = estadoCheque;
	}

	/**
	 * La fecha es la de cobro del cheque, que puede ser futura (RN-060). El emisor puede ser un tercero (RN-030). Lo que
	 * no se aplica queda como anticipo de la empresa que lo entrega.
	 */
	public static Cheque recibir(Empresa empresa, LocalDate fechaDeCobro, BigDecimal monto,
			List<Acreditacion> acreditaciones, LocalDate hoy, String nroCheque, String cuitEmisor, Banco banco) {
		verificarRecibido(fechaDeCobro, monto, acreditaciones);
		Cheque cheque = new Cheque(empresa, fechaDeCobro, monto, hoy, BigDecimal.ZERO, acreditaciones, nroCheque, cuitEmisor,
				banco, EstadoCheque.PENDIENTE_DE_LIQUIDACION);
		cheque.cargarDatos(nroCheque, cuitEmisor, banco);
		return cheque;
	}

	public void cargarDatos(String nroCheque, String cuitEmisor, Banco banco) {
		if (nroCheque == null || nroCheque.isBlank()) {
			throw new ReglaDeNegocioException("Ingresá el número de cheque.");
		}
		if (cuitEmisor == null || cuitEmisor.isBlank()) {
			throw new ReglaDeNegocioException("Ingresá el CUIT de quien emitió el cheque.");
		}
		if (banco == null) {
			throw new ReglaDeNegocioException("Elegí el banco del cheque.");
		}
		this.nroCheque = nroCheque.strip();
		this.cuitEmisor = Empresa.normalizarCuit(cuitEmisor);
		bancoOrigen = banco;
	}

	/** La de cobro (RN-060). */
	@Override
	protected boolean admiteFechaFutura() {
		return true;
	}

	/** El rechazo restituye la deuda desde el día en que se registra. */
	@Override
	public boolean estaVigente(LocalDate cierre) {
		return fechaRechazo == null || fechaRechazo.isAfter(cierre);
	}

	/** Sigue en poder de la persona usuaria a los 20 días de su fecha de cobro (RN-033). */
	public boolean estaDemorado(LocalDate hoy) {
		return estadoCheque == EstadoCheque.PENDIENTE_DE_LIQUIDACION
				&& !hoy.isBefore(getFechaPago().plusDays(DIAS_HASTA_EL_AVISO));
	}

	/** También corrige el banco de un depósito (RN-032). */
	public void depositar(Banco banco) {
		if (banco == null) {
			throw new ReglaDeNegocioException("Elegí el banco donde lo depositaste.");
		}
		verificarEstado(EstadoCheque.PENDIENTE_DE_LIQUIDACION, EstadoCheque.DEPOSITADO);
		bancoDestino = banco;
		estadoCheque = EstadoCheque.DEPOSITADO;
	}

	/** También corrige una entrega (RN-031 y RF-019). */
	public void entregar(String destinatario, String motivo) {
		verificarDestinatario(destinatario);
		if (motivo == null || motivo.isBlank()) {
			throw new ReglaDeNegocioException("Indicá por qué motivo lo entregaste.");
		}
		verificarEstado(EstadoCheque.PENDIENTE_DE_LIQUIDACION, EstadoCheque.ENTREGADO);
		this.destinatario = destinatario.strip();
		motivoEntrega = motivo.strip();
		estadoCheque = EstadoCheque.ENTREGADO;
	}

	/** Deshace la entrega o el depósito: vuelve a estar en poder de la persona usuaria. */
	public void volverAPendiente() {
		verificarEstado(EstadoCheque.DEPOSITADO, EstadoCheque.ENTREGADO);
		bancoDestino = null;
		quitarDestinatario();
		estadoCheque = EstadoCheque.PENDIENTE_DE_LIQUIDACION;
	}

	/** Conserva las acreditaciones, que dejan de contar. Así la deuda se restituye una sola vez (RN-029). */
	public void rechazar(LocalDate hoy) {
		verificarEstado(EstadoCheque.PENDIENTE_DE_LIQUIDACION, EstadoCheque.DEPOSITADO, EstadoCheque.ENTREGADO);
		quitarDestinatario();
		fechaRechazo = hoy;
		estadoCheque = EstadoCheque.RECHAZADO;
	}

	/** Sigue rechazado. También corrige a quién se devolvió. */
	public void devolver(String destinatario) {
		verificarDestinatario(destinatario);
		verificarEstado(EstadoCheque.RECHAZADO);
		this.destinatario = destinatario.strip();
	}

	/** Corrige un rechazo erróneo. Vuelve a contar con las acreditaciones indicadas; el resto queda como anticipo. */
	public Cheque sinRechazo(List<Acreditacion> acreditaciones) {
		verificarEstado(EstadoCheque.RECHAZADO);
		Cheque cheque = new Cheque(getEmpresa(), getFechaPago(), getMonto(), getFechaRegistro(), getMontoDescartado(),
				acreditaciones, nroCheque, cuitEmisor, bancoOrigen,
				bancoDestino == null ? EstadoCheque.PENDIENTE_DE_LIQUIDACION : EstadoCheque.DEPOSITADO);
		cheque.setBancoDestino(bancoDestino);
		return cheque;
	}

	private void quitarDestinatario() {
		destinatario = null;
		motivoEntrega = null;
	}

	private static void verificarDestinatario(String destinatario) {
		if (destinatario == null || destinatario.isBlank()) {
			throw new ReglaDeNegocioException("Indicá a quién se lo diste.");
		}
	}

	private void verificarEstado(EstadoCheque... admitidos) {
		if (!List.of(admitidos).contains(estadoCheque)) {
			throw new ReglaDeNegocioException("El cheque cambió de estado. Actualizá el listado y volvé a intentar.");
		}
	}
}
