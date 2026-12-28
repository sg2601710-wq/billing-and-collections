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

	/** Genera todos los pedidos o, si alguno no se puede, ninguno. */
	void generar(List<Pedido> pedidos);

	/** Deja de recordar los comprobantes pendientes de ese mes del servicio, que se pueden restaurar. */
	void quitarRecordatorio(Long servicioId, YearMonth periodo);

	void restaurarRecordatorio(Long servicioId, YearMonth periodo);
}
