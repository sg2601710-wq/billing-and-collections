package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.HistoricoHonorario;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.dominio.TipoComprobante;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Los importes van como texto, porque JavaScript perdería decimales al leerlos como números. */
record HonorariosResponse(String servicio, boolean esEventual, LocalDate proximoAjuste, List<Historial> historiales) {

	/** Honorarios de la factura o del recibo, del más reciente al más antiguo. */
	record Historial(TipoComprobante tipoComprobante, List<Honorario> honorarios) {
	}

	record Honorario(LocalDate fechaDesde, String anterior, String monto, String porcentaje, LocalDate fechaRegistro,
			boolean vigente) {
	}

	/** Lleva los tipos que usa el servicio o, si todavía no se definió ninguno, los dos. */
	static HonorariosResponse de(Servicio servicio) {
		List<TipoComprobante> usados = Arrays.stream(TipoComprobante.values())
				.filter(tipo -> !servicio.honorariosDe(tipo).isEmpty()
						|| servicio.getVigencias().stream().anyMatch(vigencia -> vigencia.getTipoComprobante() == tipo))
				.toList();
		List<TipoComprobante> tipos = usados.isEmpty() ? List.of(TipoComprobante.values()) : usados;
		return new HonorariosResponse(servicio.getNombre(), servicio.isEsEventual(), servicio.getProximoAjuste(),
				tipos.stream().map(tipo -> new Historial(tipo, honorarios(servicio, tipo))).toList());
	}

	private static List<Honorario> honorarios(Servicio servicio, TipoComprobante tipo) {
		HistoricoHonorario vigente = servicio.honorarioDe(tipo, YearMonth.now()).orElse(null);
		List<Honorario> honorarios = new ArrayList<>();
		BigDecimal anterior = null;
		for (HistoricoHonorario honorario : servicio.honorariosDe(tipo)) {
			honorarios.addFirst(new Honorario(honorario.getFechaDesde(), texto(anterior), texto(honorario.getMonto()),
					texto(honorario.getPorcentaje()), honorario.getFechaRegistro(), honorario == vigente));
			anterior = honorario.getMonto();
		}
		return honorarios;
	}

	static String texto(BigDecimal valor) {
		return valor == null ? null : valor.toPlainString();
	}
}
