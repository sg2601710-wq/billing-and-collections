package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.TipoComprobante;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.time.LocalDate;

@Embeddable
record HistoricoHonorarioEmbeddable(@Enumerated(EnumType.STRING) TipoComprobante tipoComprobante,
		LocalDate fechaDesde, LocalDate fechaHasta, BigDecimal monto, BigDecimal porcentaje, LocalDate fechaRegistro) {
}
