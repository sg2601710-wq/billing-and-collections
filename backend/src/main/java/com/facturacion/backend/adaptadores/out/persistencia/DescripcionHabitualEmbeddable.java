package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.Embeddable;
import java.time.YearMonth;

@Embeddable
record DescripcionHabitualEmbeddable(String texto, YearMonth periodoDesde) {
}
