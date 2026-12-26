package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Transferencia extends Pago {

	private String nroOperacion;
	private Banco bancoOrigen;
	private Banco bancoDestino;
	private TipoCuenta tipoCuenta;
	private LocalDate fechaCancelacion;

	public Transferencia(Empresa empresa, LocalDate fechaPago, BigDecimal monto, LocalDate fechaRegistro,
			BigDecimal montoDescartado, List<Acreditacion> acreditaciones,
			String nroOperacion, Banco bancoOrigen, Banco bancoDestino, TipoCuenta tipoCuenta) {
		super(empresa, fechaPago, monto, fechaRegistro, montoDescartado, acreditaciones);
		this.nroOperacion = nroOperacion;
		this.bancoOrigen = bancoOrigen;
		this.bancoDestino = bancoDestino;
		this.tipoCuenta = tipoCuenta;
	}
}
