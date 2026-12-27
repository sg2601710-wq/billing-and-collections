package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.time.LocalDate;

@Embeddable
record HistoricoHonorarioEmbeddable(LocalDate fechaDesde, LocalDate fechaHasta, BigDecimal monto, BigDecimal porcentaje,
		LocalDate fechaRegistro) {
}
