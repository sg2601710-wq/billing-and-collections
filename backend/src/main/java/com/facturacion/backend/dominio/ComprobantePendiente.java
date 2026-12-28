package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Comprobante mensual que falta generar.
 *
 * @param monto neto de la factura o total del recibo según el honorario de ese mes; null si no hay honorario
 * @param montoEditable es el primer mes facturable, que puede haber sido incompleto (RN-081)
 * @param plazoVencido pasó el día 4 del mes siguiente (RN-079)
 * @param ajustePendiente hay que decidir si se mantiene el honorario (RN-044)
 * @param sinRecordatorio la persona usuaria quitó el recordatorio de ese mes, por ejemplo por una suspensión parcial
 */
public record ComprobantePendiente(TipoComprobante tipo, YearMonth periodo, BigDecimal monto, boolean montoEditable,
		LocalDate fechaPropuesta, boolean plazoVencido, boolean ajustePendiente, boolean sinRecordatorio) {

	/** Con el que se generaría. Null si no hay honorario. */
	public BigDecimal total() {
		if (monto == null) {
			return null;
		}
		return tipo == TipoComprobante.FACTURA ? Factura.conIva(monto) : Comprobante.aCentavos(monto);
	}
}
