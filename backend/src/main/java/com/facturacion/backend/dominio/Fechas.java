package com.facturacion.backend.dominio;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Fechas {

	private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.of("es", "AR"));

	private Fechas() {
	}

	/** Por ejemplo, «agosto de 2026». */
	static String enPalabras(YearMonth mes) {
		return mes.format(MES);
	}

	/** Detecta años a medio escribir, como 0202. */
	static void verificarAnio(int anio) {
		if (anio < 2000 || anio > 2099) {
			throw new ReglaDeNegocioException("El año no es válido. Escribilo completo, por ejemplo 2026.");
		}
	}
}
