package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class Efectivo extends Pago {

	public Efectivo(Empresa empresa, LocalDate fechaPago, BigDecimal monto, LocalDate fechaRegistro,
			BigDecimal montoDescartado, List<Acreditacion> acreditaciones) {
		super(empresa, fechaPago, monto, fechaRegistro, montoDescartado, acreditaciones);
	}

	/** Lo que no se aplica queda como anticipo de la empresa (RF-022). */
	public static Efectivo recibir(Empresa empresa, LocalDate fecha, BigDecimal monto,
			List<Acreditacion> acreditaciones, LocalDate hoy) {
		verificarRecibido(fecha, monto, acreditaciones, hoy);
		return new Efectivo(empresa, fecha, monto, hoy, BigDecimal.ZERO, acreditaciones);
	}

	/** El día en que se recibió (RF-022). */
	@Override
	protected LocalDate fechaDeEfecto() {
		return getFechaPago();
	}
}
