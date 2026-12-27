package com.facturacion.backend.adaptadores.in.web;

import static com.facturacion.backend.adaptadores.in.web.HonorariosResponse.texto;

import com.facturacion.backend.dominio.CambioDeHonorario;
import java.time.LocalDate;
import java.util.List;

record CambioDeHonorarioResponse(String anterior, String nuevo, List<Reemplazado> reemplazados,
		List<Recalculado> recalculados) {

	record Reemplazado(LocalDate fechaDesde, String monto) {
	}

	record Recalculado(LocalDate fechaDesde, String anterior, String nuevo) {
	}

	static CambioDeHonorarioResponse de(CambioDeHonorario cambio) {
		return new CambioDeHonorarioResponse(texto(cambio.anterior()), texto(cambio.nuevo().getMonto()),
				cambio.reemplazados().stream()
						.map(honorario -> new Reemplazado(honorario.getFechaDesde(), texto(honorario.getMonto()))).toList(),
				cambio.recalculados().stream().map(recalculado -> new Recalculado(recalculado.fechaDesde(),
						texto(recalculado.anterior()), texto(recalculado.nuevo()))).toList());
	}
}
