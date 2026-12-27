package com.facturacion.backend.dominio;

import java.time.YearMonth;
import lombok.Getter;

/**
 * Texto que reemplaza al nombre del servicio en la descripción de sus comprobantes desde un mes, hasta que empieza a
 * regir otro. No incluye el período ni la orden de compra, que cambian en cada comprobante.
 */
@Getter
public class DescripcionHabitual {

	private final String texto;
	private final YearMonth periodoDesde;

	public DescripcionHabitual(String texto, YearMonth periodoDesde) {
		if (texto == null || texto.isBlank()) {
			throw new ReglaDeNegocioException("Escribí la descripción.");
		}
		if (periodoDesde == null) {
			throw new ReglaDeNegocioException("Indicá desde qué mes rige la descripción.");
		}
		Fechas.verificarAnio(periodoDesde.getYear());
		this.texto = texto.strip();
		this.periodoDesde = periodoDesde;
	}
}
