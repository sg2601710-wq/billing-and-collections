package com.facturacion.backend.dominio;

import java.time.YearMonth;
import lombok.Getter;

/** Texto que llevan los comprobantes del servicio desde un mes, hasta que empieza a regir otro. */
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
