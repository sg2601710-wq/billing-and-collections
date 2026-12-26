package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Factura extends Comprobante {

	private BigDecimal montoSinIva;
}
