package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class Pago {

	private Empresa empresa;
	private LocalDate fechaPago;
	private final BigDecimal monto;
	private LocalDate fechaRegistro;
	private final BigDecimal montoDescartado;
	private final List<Acreditacion> acreditaciones;

	protected Pago(Empresa empresa, LocalDate fechaPago, BigDecimal monto, LocalDate fechaRegistro,
			BigDecimal montoDescartado, List<Acreditacion> acreditaciones) {
		if (Acreditacion.sumar(acreditaciones).add(montoDescartado).compareTo(monto) > 0) {
			throw new IllegalArgumentException("Lo aplicado más lo descartado supera el monto del pago");
		}
		this.empresa = empresa;
		this.fechaPago = fechaPago;
		this.monto = monto;
		this.fechaRegistro = fechaRegistro;
		this.montoDescartado = montoDescartado;
		this.acreditaciones = List.copyOf(acreditaciones);
	}

	/** Si cuenta al cierre de ese día. Uno rechazado o cancelado conserva sus acreditaciones, pero deja de contar. */
	public boolean estaVigente(LocalDate cierre) {
		return true;
	}

	/** Desde cuándo cuenta: el día en que se registró, salvo en efectivo. */
	protected LocalDate fechaDeEfecto() {
		return fechaRegistro;
	}

	/** Anticipo sin aplicar al cierre de ese día (RN-025). */
	public BigDecimal disponible(LocalDate cierre) {
		if (fechaDeEfecto().isAfter(cierre) || !estaVigente(cierre)) {
			return BigDecimal.ZERO;
		}
		return monto.subtract(montoDescartado).subtract(Acreditacion.sumar(
				acreditaciones.stream().filter(acreditacion -> !acreditacion.getFecha().isAfter(cierre)).toList()));
	}

	/** Propone cubrir cada saldo en el orden recibido, hasta donde alcance. Devuelve un importe por saldo (RN-021). */
	public static List<BigDecimal> proponerReparto(BigDecimal monto, List<BigDecimal> saldos) {
		List<BigDecimal> importes = new ArrayList<>();
		BigDecimal resto = monto.max(BigDecimal.ZERO);
		for (BigDecimal saldo : saldos) {
			BigDecimal importe = resto.min(saldo);
			importes.add(importe);
			resto = resto.subtract(importe);
		}
		return importes;
	}

	static void verificarRecibido(LocalDate fecha, BigDecimal monto, List<Acreditacion> acreditaciones, LocalDate hoy) {
		if (fecha != null && fecha.isAfter(hoy)) {
			throw new ReglaDeNegocioException("La fecha del cobro no puede ser posterior a hoy.");
		}
		verificarRecibido(fecha, monto, acreditaciones);
	}

	static void verificarRecibido(LocalDate fecha, BigDecimal monto, List<Acreditacion> acreditaciones) {
		if (fecha == null) {
			throw new ReglaDeNegocioException("Indicá la fecha del cobro.");
		}
		Fechas.verificarAnio(fecha.getYear());
		verificarImporte(monto);
		if (Acreditacion.sumar(acreditaciones).compareTo(monto) > 0) {
			throw new ReglaDeNegocioException("Lo aplicado supera el importe recibido. Revisá el reparto.");
		}
	}

	static void verificarImporte(BigDecimal importe) {
		if (importe == null || importe.signum() <= 0) {
			throw new ReglaDeNegocioException("El importe tiene que ser mayor que cero.");
		}
		if (importe.stripTrailingZeros().scale() > 2) {
			throw new ReglaDeNegocioException("El importe puede tener hasta dos decimales.");
		}
	}
}
