package com.facturacion.backend.dominio;

import java.time.YearMonth;
import lombok.Getter;

/** Meses en que se factura el servicio y con qué comprobante. Sin último mes, sigue vigente. */
@Getter
public class VigenciaServicio {

	private final YearMonth periodoDesde;
	private final YearMonth periodoHasta;
	private final TipoComprobante tipoComprobante;

	public VigenciaServicio(YearMonth periodoDesde, YearMonth periodoHasta, TipoComprobante tipoComprobante) {
		verificarAnio(periodoDesde);
		verificarAnio(periodoHasta);
		if (periodoHasta != null && periodoDesde == null) {
			throw new ReglaDeNegocioException("Indicaste el último mes de un período. Indicá también el primero.");
		}
		if (periodoHasta != null && periodoHasta.isBefore(periodoDesde)) {
			throw new ReglaDeNegocioException("El último mes de un período no puede ser anterior al primero.");
		}
		this.periodoDesde = periodoDesde;
		this.periodoHasta = periodoHasta;
		this.tipoComprobante = tipoComprobante;
	}

	private static void verificarAnio(YearMonth periodo) {
		if (periodo != null && (periodo.getYear() < 2000 || periodo.getYear() > 2099)) {
			throw new ReglaDeNegocioException("El año de un período no es válido. Escribilo completo, por ejemplo 2026.");
		}
	}
}
