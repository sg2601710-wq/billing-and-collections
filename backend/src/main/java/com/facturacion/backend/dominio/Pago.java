package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class Pago {

	private Empresa empresa;
	private LocalDate fechaPago;
	@Setter(AccessLevel.NONE)
	private BigDecimal monto;
	/** Desde cuándo cuenta. Si después se corrige la fecha del pago, pasa a ser la corregida (RF-008). */
	private LocalDate fechaRegistro;
	@Setter(AccessLevel.NONE)
	private BigDecimal montoDescartado;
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
		this.acreditaciones = new ArrayList<>(acreditaciones);
	}

	/** De solo lectura: se cambian con los métodos del pago, que controlan los límites (decisión 004). */
	public List<Acreditacion> getAcreditaciones() {
		return Collections.unmodifiableList(acreditaciones);
	}

	/** Suma a lo que ya se le hubiera aplicado ese día al mismo comprobante. */
	public void aplicar(Comprobante comprobante, BigDecimal importe, LocalDate fecha, boolean esAnticipo) {
		verificarImporte(importe);
		if (fechaDeEfecto().isAfter(fecha) || importe.compareTo(disponible()) > 0) {
			throw new ReglaDeNegocioException("El importe supera lo que queda disponible del pago. Revisalo.");
		}
		BigDecimal anterior = quitarAplicacion(comprobante, fecha, esAnticipo);
		acreditaciones.add(new Acreditacion(comprobante, anterior.add(importe), fecha, esAnticipo));
	}

	/** Lo quitado vuelve a quedar disponible. Devuelve cuánto era. */
	public BigDecimal quitarAplicacion(Comprobante comprobante, LocalDate fecha, boolean esAnticipo) {
		List<Acreditacion> quitadas = acreditaciones.stream()
				.filter(acreditacion -> acreditacion.getFecha().equals(fecha) && acreditacion.isEsAnticipo() == esAnticipo
						&& acreditacion.cubreA(comprobante))
				.toList();
		acreditaciones.removeAll(quitadas);
		return Acreditacion.sumar(quitadas);
	}

	/** Libera todo lo que cubría del comprobante, que se va a eliminar (RF-009). */
	public void quitarAplicaciones(Comprobante comprobante) {
		acreditaciones.removeIf(acreditacion -> acreditacion.cubreA(comprobante));
	}

	/** Si no cubre ningún otro comprobante ni le queda nada a favor. */
	public boolean esExclusivoDe(Comprobante comprobante) {
		return acreditaciones.stream().allMatch(acreditacion -> acreditacion.cubreA(comprobante))
				&& disponible().signum() == 0;
	}

	/**
	 * Corrige la fecha y el importe. Sin confirmar, avisa si la fecha es anterior a la emisión de algún comprobante.
	 *
	 * @param importes lo que sigue cubriendo de cada acreditación, en el orden de la lista
	 */
	public void corregir(LocalDate fecha, BigDecimal monto, List<BigDecimal> importes, LocalDate hoy,
			boolean confirmada) {
		if (!estaVigente(hoy)) {
			throw new ReglaDeNegocioException("El pago está rechazado o cancelado. Para corregirlo, primero quitá esa marca.");
		}
		if (admiteFechaFutura()) {
			verificarRecibido(fecha, monto, List.of());
		} else {
			verificarRecibido(fecha, monto, List.of(), hoy);
		}
		if (!confirmada && !fecha.equals(fechaPago)) {
			List<String> posteriores = acreditaciones.stream().map(Acreditacion::getComprobante)
					.filter(comprobante -> fecha.isBefore(comprobante.getFechaEmision()))
					.map(comprobante -> comprobante.identificacion() + ", del " + Fechas.enNumeros(comprobante.getFechaEmision()))
					.distinct().toList();
			if (!posteriores.isEmpty()) {
				throw new ReglaDeNegocioException("La fecha es anterior a la emisión de lo que cubre: "
						+ String.join("; ", posteriores) + ". Si la guardás, el pago cuenta desde antes de emitirlo.", true);
			}
		}
		corregirMonto(monto, importes);
		corregirFecha(fecha, hoy);
	}

	/** Primero baja lo disponible, después lo descartado y por último lo aplicado (RF-010). */
	private void corregirMonto(BigDecimal nuevo, List<BigDecimal> importes) {
		if (importes.size() != acreditaciones.size()) {
			throw new ReglaDeNegocioException("Lo que cubre el pago cambió. Actualizá la pantalla y volvé a intentar.");
		}
		List<Acreditacion> corregidas = new ArrayList<>();
		for (int i = 0; i < importes.size(); i++) {
			Acreditacion anterior = acreditaciones.get(i);
			// Con un solo comprobante no hay nada que elegir.
			BigDecimal importe = importes.size() == 1 ? importes.get(i).min(nuevo) : importes.get(i);
			if (importe.signum() < 0 || importe.compareTo(anterior.getMontoAplicado()) > 0) {
				throw new ReglaDeNegocioException("Al corregir el pago solo se puede bajar lo que cubre de cada comprobante.");
			}
			if (importe.signum() > 0) {
				verificarImporte(importe);
				corregidas.add(new Acreditacion(anterior.getComprobante(), importe, anterior.getFecha(),
						anterior.isEsAnticipo()));
			}
		}
		BigDecimal aplicado = Acreditacion.sumar(corregidas);
		if (aplicado.compareTo(nuevo) > 0) {
			throw new ReglaDeNegocioException(
					"El importe nuevo no alcanza para todo lo que cubría. Bajá lo aplicado a los comprobantes que elijas.");
		}
		monto = nuevo;
		montoDescartado = montoDescartado.min(nuevo.subtract(aplicado));
		acreditaciones.clear();
		acreditaciones.addAll(corregidas);
	}

	/** Todo lo que cubrió al registrarse pasa a contar desde la fecha nueva. Un anticipo no puede quedar antes (RF-008). */
	private void corregirFecha(LocalDate nueva, LocalDate hoy) {
		if (nueva.equals(fechaPago)) {
			return;
		}
		fechaPago = nueva;
		// Un cheque con fecha de cobro futura ya cuenta desde que se recibió (RN-028).
		if (nueva.isAfter(hoy)) {
			return;
		}
		fechaRegistro = nueva;
		List<Acreditacion> anteriores = List.copyOf(acreditaciones);
		acreditaciones.clear();
		anteriores.forEach(anterior -> {
			LocalDate fecha = anterior.isEsAnticipo() && anterior.getFecha().isAfter(nueva) ? anterior.getFecha() : nueva;
			aplicar(anterior.getComprobante(), anterior.getMontoAplicado(), fecha, anterior.isEsAnticipo());
		});
	}

	protected boolean admiteFechaFutura() {
		return false;
	}

	/** Reemplaza lo descartado antes. Con cero vuelve a quedar todo disponible (RF-024). */
	public void descartar(BigDecimal importe) {
		if (importe == null || importe.signum() != 0) {
			verificarImporte(importe);
		}
		if (importe.compareTo(disponible().add(montoDescartado)) > 0) {
			throw new ReglaDeNegocioException("No se puede descartar más de lo que queda disponible del pago.");
		}
		montoDescartado = importe;
	}

	/** Si cuenta al cierre de ese día. Uno rechazado o cancelado conserva sus acreditaciones, pero deja de contar. */
	public boolean estaVigente(LocalDate cierre) {
		return true;
	}

	/** Desde cuándo cuenta: el día en que se registró, salvo en efectivo. */
	protected LocalDate fechaDeEfecto() {
		return fechaRegistro;
	}

	/** Lo que queda sin aplicar ni descartar. */
	public BigDecimal disponible() {
		return disponible(LocalDate.MAX);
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
