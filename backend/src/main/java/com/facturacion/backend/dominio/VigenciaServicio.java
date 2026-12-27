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

	public boolean incluye(YearMonth mes) {
		return (periodoDesde == null || !mes.isBefore(periodoDesde))
				&& (periodoHasta == null || !mes.isAfter(periodoHasta));
	}

	boolean comparteMesesCon(VigenciaServicio otra) {
		return incluye(otra.periodoDesde) || otra.incluye(periodoDesde);
	}

	private static void verificarAnio(YearMonth periodo) {
		if (periodo != null) {
			Fechas.verificarAnio(periodo.getYear());
		}
	}
}
