package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.TipoComprobante;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.YearMonth;

@Embeddable
record VigenciaServicioEmbeddable(YearMonth periodoDesde, YearMonth periodoHasta,
		@Enumerated(EnumType.STRING) TipoComprobante tipoComprobante) {
}
