package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.time.LocalDate;

@Embeddable
record RetencionEmbeddable(String nroCertificado, BigDecimal importe, LocalDate fecha) {
}
