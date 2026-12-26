package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class Acreditacion {

	private final Comprobante comprobante;
	private final BigDecimal montoAplicado;
	private final LocalDate fecha;
}
