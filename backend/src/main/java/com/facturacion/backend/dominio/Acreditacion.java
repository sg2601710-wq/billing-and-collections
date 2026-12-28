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
	 * en que se registraron (RN-177 y RN-140). En un anticipo, el día en que se aplicó (RN-153).
	 */
	private final LocalDate fecha;
	/** Si se aplicó después de registrar el pago, desde lo que había quedado a favor (RF-018). */
	private final boolean esAnticipo;

	/** Lo que el pago cubre al registrarse. */
	public Acreditacion(Comprobante comprobante, BigDecimal montoAplicado, LocalDate fecha) {
		this(comprobante, montoAplicado, fecha, false);
	}

	/** El dominio no tiene ids: cada comprobante se reconoce por su tipo y número. */
	boolean cubreA(Comprobante otro) {
		return comprobante.identificacion().equals(otro.identificacion());
	}

	static BigDecimal sumar(List<Acreditacion> acreditaciones) {
		return acreditaciones.stream().map(Acreditacion::getMontoAplicado).reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
