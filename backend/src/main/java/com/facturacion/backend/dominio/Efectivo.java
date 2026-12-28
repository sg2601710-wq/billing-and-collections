package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public class Efectivo extends Pago {

	public Efectivo(Empresa empresa, LocalDate fechaPago, BigDecimal monto, LocalDate fechaRegistro,
			BigDecimal montoDescartado, List<Acreditacion> acreditaciones) {
		super(empresa, fechaPago, monto, fechaRegistro, montoDescartado, acreditaciones);
	}

	/** Lo que no se aplica queda como anticipo de la empresa (RF-022). */
	public static Efectivo recibir(Empresa empresa, LocalDate fecha, BigDecimal monto,
			List<Acreditacion> acreditaciones, LocalDate hoy) {
		verificarRecibido(fecha, monto, acreditaciones, hoy);
		return new Efectivo(empresa, fecha, monto, hoy, BigDecimal.ZERO, acreditaciones);
	}

	/** El día en que se recibió (RF-022). */
	@Override
	protected LocalDate fechaDeEfecto() {
		return getFechaPago();
	}

	/** Lo que este cobro sumó al saldo en efectivo de la empresa. */
	public BigDecimal aporteAlAnticipo() {
		return getMonto().subtract(getMontoDescartado()).subtract(Acreditacion.sumar(
				getAcreditaciones().stream().filter(acreditacion -> !acreditacion.isEsAnticipo()).toList()));
	}

	/**
	 * Los cobros de la empresa que formaban su saldo en efectivo el día en que se aplicó. No incluye los posteriores ni
	 * los de un saldo que ya se había agotado un día anterior (RF-022).
	 */
	public static List<Efectivo> queFormabanElSaldo(List<Efectivo> cobros, LocalDate aplicacion) {
		LocalDate agotado = cobros.stream()
				.flatMap(cobro -> Stream.concat(Stream.of(cobro.fechaDeEfecto()),
						cobro.getAcreditaciones().stream().map(Acreditacion::getFecha)))
				.filter(fecha -> fecha.isBefore(aplicacion)
						&& cobros.stream().allMatch(cobro -> cobro.disponible(fecha).signum() == 0))
				.max(Comparator.naturalOrder()).orElse(LocalDate.MIN);
		return cobros.stream().filter(cobro -> cobro.fechaDeEfecto().isAfter(agotado)
				&& !cobro.fechaDeEfecto().isAfter(aplicacion) && cobro.aporteAlAnticipo().signum() > 0).toList();
	}
}
