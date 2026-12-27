package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Factura extends Comprobante {

	private static final BigDecimal UNO_MAS_IVA = new BigDecimal("1.21");

	private BigDecimal montoSinIva;

	/** Sin redondear (RN-049 y RN-156). */
	public static BigDecimal conIva(BigDecimal neto) {
		return neto.multiply(UNO_MAS_IVA);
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
}
