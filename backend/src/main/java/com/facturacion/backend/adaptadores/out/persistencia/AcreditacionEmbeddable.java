package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDate;

@Embeddable
record AcreditacionEmbeddable(
		@ManyToOne @JoinColumn(name = "comprobante_id", columnDefinition = "integer") ComprobanteEntity comprobante,
		BigDecimal montoAplicado,
		LocalDate fecha,
		@Column(columnDefinition = "integer") boolean esAnticipo) {
}
