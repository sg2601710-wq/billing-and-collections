package com.facturacion.backend.dominio;

import java.math.BigDecimal;

public class Recibo extends Comprobante {

	@Override
	public TipoComprobante tipo() {
		return TipoComprobante.RECIBO;
	}

	@Override
	public void cargarMonto(BigDecimal total) {
		setMontoTotal(total);
	}

	@Override
	protected void cargarMontos(BigDecimal sinIva, BigDecimal total) {
		cargarMonto(total);
	}

	@Override
	public BigDecimal diferenciaCon(BigDecimal honorario) {
		return getMontoTotal() == null ? BigDecimal.ZERO : aCentavos(honorario).subtract(getMontoTotal());
	}
}
