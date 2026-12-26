package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Cheque extends Pago {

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
}
