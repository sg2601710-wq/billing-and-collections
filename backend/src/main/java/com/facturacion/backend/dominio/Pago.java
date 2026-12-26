package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class Pago {

	private Empresa empresa;
	private LocalDate fechaPago;
	private final BigDecimal monto;
	private LocalDate fechaRegistro;
	private final BigDecimal montoDescartado;
	private final List<Acreditacion> acreditaciones;

	protected Pago(Empresa empresa, LocalDate fechaPago, BigDecimal monto, LocalDate fechaRegistro,
			BigDecimal montoDescartado, List<Acreditacion> acreditaciones) {
		BigDecimal aplicado = acreditaciones.stream()
				.map(Acreditacion::getMontoAplicado)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		if (aplicado.add(montoDescartado).compareTo(monto) > 0) {
			throw new IllegalArgumentException("Lo aplicado más lo descartado supera el monto del pago");
		}
		this.empresa = empresa;
		this.fechaPago = fechaPago;
		this.monto = monto;
		this.fechaRegistro = fechaRegistro;
		this.montoDescartado = montoDescartado;
		this.acreditaciones = List.copyOf(acreditaciones);
	}
}
