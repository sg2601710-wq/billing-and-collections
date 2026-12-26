package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class Retencion {

	private String nroCertificado;
	private BigDecimal importe;
	private LocalDate fecha;
}
