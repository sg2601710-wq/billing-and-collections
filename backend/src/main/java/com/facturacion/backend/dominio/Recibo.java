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
}
