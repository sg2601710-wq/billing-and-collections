package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class Efectivo extends Pago {

	public Efectivo(Empresa empresa, LocalDate fechaPago, BigDecimal monto, LocalDate fechaRegistro,
			BigDecimal montoDescartado, List<Acreditacion> acreditaciones) {
		super(empresa, fechaPago, monto, fechaRegistro, montoDescartado, acreditaciones);
	}
}
