package com.facturacion.backend.dominio;

import java.time.YearMonth;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class VigenciaServicio {

	private YearMonth periodoDesde;
	private YearMonth periodoHasta;
	private TipoComprobante tipoComprobante;
}
