package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.CambioDeHonorario;
import com.facturacion.backend.dominio.HistoricoHonorario;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** El historial se consulta en el servicio, con {@link GestionarServicios}. */
public interface GestionarHonorarios {

	/** Informa qué cambiaría al cargar el honorario, sin guardarlo. */
	CambioDeHonorario calcular(Long empresaId, Long servicioId, YearMonth corregido, HistoricoHonorario honorario);

	/**
	 * Carga un honorario nuevo, o corrige el del mismo tipo que empieza en el mes «corregido». Un ajuste nuevo devuelve
	 * las diferencias con lo que el servicio ya tenía generado. Una corrección no avisa (RN-036 y RN-043).
	 */
	List<Diferencia> cargar(Long empresaId, Long servicioId, YearMonth corregido, HistoricoHonorario honorario);

	void eliminar(Long empresaId, Long servicioId, TipoComprobante tipo, YearMonth mes);

	/** Sin fecha, el servicio queda sin ajuste previsto. */
	void definirProximoAjuste(Long empresaId, Long servicioId, LocalDate fecha);

	/**
	 * Comprobante con deuda generado a un honorario que después cambió (RF-030).
	 *
	 * @param honorario el que rige en su mes
	 * @param importe lo que falta para llegar al honorario, sin IVA en las facturas. No descuenta los pagos
	 * @param quitada se quitó del aviso
	 */
	record Diferencia(Registrado registrado, BigDecimal honorario, BigDecimal importe, boolean quitada) {
	}

	/** Las de todas las empresas, por fecha de emisión. Incluye las quitadas. */
	List<Diferencia> listarDiferencias();
}
