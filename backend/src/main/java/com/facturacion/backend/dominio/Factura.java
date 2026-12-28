package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Factura extends Comprobante {

	private static final BigDecimal UNO_MAS_IVA = new BigDecimal("1.21");

	private BigDecimal montoSinIva;

	/** El neto queda exacto y el total se redondea a centavos (RN-156 y RNF-08). */
	public static BigDecimal conIva(BigDecimal neto) {
		return aCentavos(neto.multiply(UNO_MAS_IVA));
	}

	@Override
	public TipoComprobante tipo() {
		return TipoComprobante.FACTURA;
	}

	@Override
	public void cargarMonto(BigDecimal neto) {
		montoSinIva = neto;
		setMontoTotal(neto == null ? null : conIva(neto));
	}

	/** El total de ARCA reemplaza al calculado (RN-179). */
	@Override
	protected void cargarMontos(BigDecimal sinIva, BigDecimal total) {
		cargarMonto(sinIva);
		if (total == null) {
			return;
		}
		if (sinIva == null) {
			throw new ReglaDeNegocioException("Ingresá también el importe sin IVA.");
		}
		if (total.compareTo(sinIva) < 0) {
			throw new ReglaDeNegocioException("El total con IVA no puede ser menor que el importe sin IVA.");
		}
		setMontoTotal(total);
	}

	@Override
	public BigDecimal diferenciaCon(BigDecimal honorario) {
		return montoSinIva == null ? BigDecimal.ZERO : honorario.subtract(montoSinIva);
	}
}
