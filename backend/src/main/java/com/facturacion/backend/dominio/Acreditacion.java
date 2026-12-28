package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Acreditacion {

	private final Comprobante comprobante;
	private final BigDecimal montoAplicado;
	/**
	 * Desde cuándo reduce la deuda: en efectivo, el día en que se recibió (RF-022). En transferencias y cheques, el día
	 * en que se registraron (RN-177 y RN-140).
	 */
	private final LocalDate fecha;

	static BigDecimal sumar(List<Acreditacion> acreditaciones) {
		return acreditaciones.stream().map(Acreditacion::getMontoAplicado).reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
