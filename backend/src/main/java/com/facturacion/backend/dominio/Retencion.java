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

	/** Mismo certificado, o igual importe si ninguna tiene número (RF-023). */
	boolean pareceRepetida(Retencion otra) {
		return nroCertificado == null
				? otra.nroCertificado == null && importe.compareTo(otra.importe) == 0
				: nroCertificado.equalsIgnoreCase(otra.nroCertificado);
	}
}
