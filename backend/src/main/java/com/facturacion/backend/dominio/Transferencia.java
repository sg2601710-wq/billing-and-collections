package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Transferencia extends Pago {

	private String nroOperacion;
	private Banco bancoOrigen;
	private Banco bancoDestino;
	private TipoCuenta tipoCuenta;
	private LocalDate fechaCancelacion;

	public Transferencia(Empresa empresa, LocalDate fechaPago, BigDecimal monto, LocalDate fechaRegistro,
			BigDecimal montoDescartado, List<Acreditacion> acreditaciones,
			String nroOperacion, Banco bancoOrigen, Banco bancoDestino, TipoCuenta tipoCuenta) {
		super(empresa, fechaPago, monto, fechaRegistro, montoDescartado, acreditaciones);
		this.nroOperacion = nroOperacion;
		this.bancoOrigen = bancoOrigen;
		this.bancoDestino = bancoDestino;
		this.tipoCuenta = tipoCuenta;
	}

	/** Lo que no se aplica queda como anticipo de la empresa (RN-025). */
	public static Transferencia recibir(Empresa empresa, LocalDate fecha, BigDecimal monto,
			List<Acreditacion> acreditaciones, LocalDate hoy, String nroOperacion, Banco bancoOrigen, Banco bancoDestino,
			TipoCuenta tipoCuenta) {
		verificarRecibido(fecha, monto, acreditaciones, hoy);
		Transferencia transferencia = new Transferencia(empresa, fecha, monto, hoy, BigDecimal.ZERO, acreditaciones,
				nroOperacion, bancoOrigen, bancoDestino, tipoCuenta);
		transferencia.cargarDatos(nroOperacion, bancoOrigen, bancoDestino, tipoCuenta);
		return transferencia;
	}

	public void cargarDatos(String nroOperacion, Banco bancoOrigen, Banco bancoDestino, TipoCuenta tipoCuenta) {
		if (nroOperacion == null || nroOperacion.isBlank()) {
			throw new ReglaDeNegocioException("Ingresá el número de operación.");
		}
		if (bancoOrigen == null || bancoDestino == null) {
			throw new ReglaDeNegocioException("Elegí el banco de origen y el de destino.");
		}
		if (tipoCuenta == null) {
			throw new ReglaDeNegocioException("Elegí el tipo de cuenta de destino.");
		}
		this.nroOperacion = nroOperacion.strip();
		this.bancoOrigen = bancoOrigen;
		this.bancoDestino = bancoDestino;
		this.tipoCuenta = tipoCuenta;
	}

	/** El banco la revirtió. Conserva las acreditaciones, que dejan de contar desde ese día (RN-170 a RN-173). */
	public void cancelar(LocalDate hoy) {
		if (fechaCancelacion != null) {
			throw new ReglaDeNegocioException("La transferencia ya está cancelada. Actualizá la pantalla.");
		}
		fechaCancelacion = hoy;
	}

	/** Corrige una cancelación errónea. Vuelve a contar con las acreditaciones indicadas; el resto queda como anticipo. */
	public Transferencia sinCancelacion(List<Acreditacion> acreditaciones) {
		if (fechaCancelacion == null) {
			throw new ReglaDeNegocioException("La transferencia no está cancelada. Actualizá la pantalla.");
		}
		return new Transferencia(getEmpresa(), getFechaPago(), getMonto(), getFechaRegistro(), getMontoDescartado(),
				acreditaciones, nroOperacion, bancoOrigen, bancoDestino, tipoCuenta);
	}

	@Override
	public boolean estaVigente(LocalDate cierre) {
		return fechaCancelacion == null || fechaCancelacion.isAfter(cierre);
	}

	/** Mismo banco de origen y número que otra vigente. Una cancelada no cuenta (RF-016). */
	public boolean seRepiteCon(Transferencia otra) {
		return otra.fechaCancelacion == null && bancoOrigen.esElMismoQue(otra.bancoOrigen)
				&& nroOperacion.equalsIgnoreCase(otra.nroOperacion);
	}
}
