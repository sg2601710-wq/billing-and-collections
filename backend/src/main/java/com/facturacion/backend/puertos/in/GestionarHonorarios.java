package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.CambioDeHonorario;
import com.facturacion.backend.dominio.HistoricoHonorario;
import com.facturacion.backend.dominio.TipoComprobante;
import java.time.LocalDate;
import java.time.YearMonth;

/** El historial se consulta en el servicio, con {@link GestionarServicios}. */
public interface GestionarHonorarios {

	/** Informa qué cambiaría al cargar el honorario, sin guardarlo. */
	CambioDeHonorario calcular(Long empresaId, Long servicioId, YearMonth corregido, HistoricoHonorario honorario);

	/** Carga un honorario nuevo, o corrige el del mismo tipo que empieza en el mes «corregido». */
	void cargar(Long empresaId, Long servicioId, YearMonth corregido, HistoricoHonorario honorario);

	void eliminar(Long empresaId, Long servicioId, TipoComprobante tipo, YearMonth mes);

	/** Sin fecha, el servicio queda sin ajuste previsto. */
	void definirProximoAjuste(Long empresaId, Long servicioId, LocalDate fecha);
}
