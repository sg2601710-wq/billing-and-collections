package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class HistoricoHonorario {

	private LocalDate fechaDesde;
	private LocalDate fechaHasta;
	private BigDecimal monto;
	private BigDecimal porcentaje;
	private LocalDate fechaRegistro;
}
