package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import lombok.Getter;

/**
 * Honorario mensual de la factura o del recibo que rige desde una fecha.
 * Con porcentaje, el monto se calcula sobre el honorario anterior del mismo tipo.
 */
@Getter
public class HistoricoHonorario {

	private final TipoComprobante tipoComprobante;
	private final LocalDate fechaDesde;
	private final LocalDate fechaHasta;
	private final BigDecimal monto;
	private final BigDecimal porcentaje;
	private final LocalDate fechaRegistro;

	public HistoricoHonorario(TipoComprobante tipoComprobante, LocalDate fechaDesde, LocalDate fechaHasta,
			BigDecimal monto, BigDecimal porcentaje, LocalDate fechaRegistro) {
		if (tipoComprobante == null) {
			throw new ReglaDeNegocioException("Indicá si el honorario es de la factura o del recibo.");
		}
		if (fechaDesde == null) {
			throw new ReglaDeNegocioException("Indicá desde qué fecha rige el honorario.");
		}
		if (fechaRegistro == null) {
			throw new ReglaDeNegocioException("Indicá la fecha de registro del honorario.");
		}
		Fechas.verificarAnio(fechaDesde.getYear());
		Fechas.verificarAnio(fechaRegistro.getYear());
		if (monto == null && porcentaje == null) {
			throw new ReglaDeNegocioException("Ingresá el importe del honorario o el porcentaje de aumento.");
		}
		if (monto != null && monto.signum() <= 0) {
			throw new ReglaDeNegocioException("El honorario tiene que ser mayor que cero.");
		}
		if (porcentaje != null && porcentaje.signum() <= 0) {
			throw new ReglaDeNegocioException(
					"El porcentaje tiene que ser mayor que cero. Para bajar el honorario, ingresá el importe completo.");
		}
		this.tipoComprobante = tipoComprobante;
		this.fechaDesde = fechaDesde;
		this.fechaHasta = fechaHasta;
		this.monto = sinCerosSobrantes(monto);
		this.porcentaje = sinCerosSobrantes(porcentaje);
		this.fechaRegistro = fechaRegistro;
	}

	public static HistoricoHonorario conImporte(TipoComprobante tipo, LocalDate fechaDesde, BigDecimal monto,
			LocalDate fechaRegistro) {
		return new HistoricoHonorario(tipo, fechaDesde, null, monto, null, fechaRegistro);
	}

	/** El monto queda sin calcular hasta cargarlo en el servicio. */
	public static HistoricoHonorario conPorcentaje(TipoComprobante tipo, LocalDate fechaDesde, BigDecimal porcentaje,
			LocalDate fechaRegistro) {
		return new HistoricoHonorario(tipo, fechaDesde, null, null, porcentaje, fechaRegistro);
	}

	/** Se factura el mes completo al mismo valor, aunque empiece a regir a mitad de mes (RN-040). */
	public YearMonth mes() {
		return YearMonth.from(fechaDesde);
	}

	/** El mismo honorario ubicado después de otro, sin redondear el resultado (RN-048). */
	HistoricoHonorario despuesDe(HistoricoHonorario anterior, LocalDate fechaHasta) {
		if (porcentaje == null) {
			return new HistoricoHonorario(tipoComprobante, fechaDesde, fechaHasta, monto, null, fechaRegistro);
		}
		if (anterior == null) {
			throw new ReglaDeNegocioException("El honorario de " + Fechas.enPalabras(mes())
					+ " es un porcentaje y no tiene uno anterior sobre el que calcularse. Cargalo primero como importe.");
		}
		BigDecimal aumentado = anterior.monto.multiply(porcentaje.add(BigDecimal.valueOf(100))).movePointLeft(2);
		return new HistoricoHonorario(tipoComprobante, fechaDesde, fechaHasta, aumentado, porcentaje, fechaRegistro);
	}

	private static BigDecimal sinCerosSobrantes(BigDecimal valor) {
		if (valor == null) {
			return null;
		}
		BigDecimal corto = valor.stripTrailingZeros();
		return corto.scale() < 0 ? corto.setScale(0) : corto;
	}
}
