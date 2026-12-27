package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Efecto de cargar un honorario, para mostrarlo antes de guardar (RF-012).
 *
 * @param anterior monto que regía antes, o null si es el primero
 * @param reemplazados honorarios que dejan de existir
 * @param recalculados aumentos porcentuales posteriores que cambian de monto
 */
public record CambioDeHonorario(BigDecimal anterior, HistoricoHonorario nuevo, List<HistoricoHonorario> reemplazados,
		List<Recalculado> recalculados) {

	public record Recalculado(LocalDate fechaDesde, BigDecimal anterior, BigDecimal nuevo) {
	}
}
