package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.ComprobantePendiente;
import com.facturacion.backend.dominio.TipoComprobante;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface GenerarComprobantes {

	record Pendiente(Long empresaId, String empresa, Long servicioId, String servicio, LocalDate proximoAjuste,
			ComprobantePendiente comprobante) {
	}

	/** El monto es el que se le mostró a la persona usuaria o el que escribió. */
	record Pedido(Long servicioId, TipoComprobante tipo, YearMonth periodo, LocalDate fechaEmision, BigDecimal monto,
			boolean mantenerHonorario) {
	}

	/**
	 * Los de todas las empresas hasta el mes en curso, del mes más antiguo al más reciente. Incluye los que no tienen
	 * recordatorio.
	 */
	List<Pendiente> pendientes();

	/** @param soloFactura la empresa es eventual (RN-013) */
	record Trabajo(Long empresaId, String empresa, String cuit, Long servicioId, String servicio,
			boolean soloFactura) {
	}

	/** Los trabajos eventuales registrados que todavía no tienen comprobante, por empresa (RF-004). */
	List<Trabajo> trabajosSinComprobante();

	/** Cada uno es una transacción, así que si uno falla se conservan los ya generados (RNF-07). */
	void generar(Pedido pedido);

	/** Deja de recordar los comprobantes pendientes de ese mes del servicio, que se pueden restaurar. */
	void quitarRecordatorio(Long servicioId, YearMonth periodo);

	void restaurarRecordatorio(Long servicioId, YearMonth periodo);
}
