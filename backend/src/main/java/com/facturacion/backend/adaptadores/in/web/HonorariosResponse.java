package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.HistoricoHonorario;
import com.facturacion.backend.dominio.Servicio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Los importes van como texto, porque JavaScript perdería decimales al leerlos como números. */
record HonorariosResponse(String servicio, boolean esEventual, LocalDate proximoAjuste, List<Honorario> honorarios) {

	record Honorario(LocalDate fechaDesde, String anterior, String monto, String porcentaje, LocalDate fechaRegistro,
			boolean vigente) {
	}

	/** Del más reciente al más antiguo. */
	static HonorariosResponse de(Servicio servicio) {
		HistoricoHonorario vigente = servicio.honorarioDe(YearMonth.now()).orElse(null);
		List<Honorario> honorarios = new ArrayList<>();
		BigDecimal anterior = null;
		for (HistoricoHonorario honorario : servicio.getHistoricoHonorarios()) {
			honorarios.addFirst(new Honorario(honorario.getFechaDesde(), texto(anterior), texto(honorario.getMonto()),
					texto(honorario.getPorcentaje()), honorario.getFechaRegistro(), honorario == vigente));
			anterior = honorario.getMonto();
		}
		return new HonorariosResponse(servicio.getNombre(), servicio.isEsEventual(), servicio.getProximoAjuste(),
				honorarios);
	}

	static String texto(BigDecimal valor) {
		return valor == null ? null : valor.toPlainString();
	}
}
