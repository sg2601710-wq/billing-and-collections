package com.facturacion.backend.dominio;

import java.time.YearMonth;
import lombok.Getter;

/** Sin último mes, se usa hasta que empieza a regir otra orden. */
@Getter
public class OrdenDeCompra {

	private final String numero;
	private final YearMonth periodoDesde;
	private final YearMonth periodoHasta;

	public OrdenDeCompra(String numero, YearMonth periodoDesde, YearMonth periodoHasta) {
		if (numero == null || numero.isBlank()) {
			throw new ReglaDeNegocioException("Ingresá el número de la orden de compra.");
		}
		if (periodoDesde == null) {
			throw new ReglaDeNegocioException("Indicá desde qué mes rige la orden de compra.");
		}
		Fechas.verificarAnio(periodoDesde.getYear());
		if (periodoHasta != null) {
			Fechas.verificarAnio(periodoHasta.getYear());
			if (periodoHasta.isBefore(periodoDesde)) {
				throw new ReglaDeNegocioException("El último mes de la orden no puede ser anterior al primero.");
			}
		}
		this.numero = numero.strip();
		this.periodoDesde = periodoDesde;
		this.periodoHasta = periodoHasta;
	}
}
