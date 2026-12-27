package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.Embeddable;
import java.time.YearMonth;

@Embeddable
record OrdenDeCompraEmbeddable(String numero, YearMonth periodoDesde, YearMonth periodoHasta) {
}
