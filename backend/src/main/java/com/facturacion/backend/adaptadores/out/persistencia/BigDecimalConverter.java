package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.math.BigDecimal;

// Texto decimal sin notación científica (decisión 005).
@Converter(autoApply = true)
class BigDecimalConverter implements AttributeConverter<BigDecimal, String> {

	@Override
	public String convertToDatabaseColumn(BigDecimal valor) {
		return valor == null ? null : valor.toPlainString();
	}

	@Override
	public BigDecimal convertToEntityAttribute(String texto) {
		return texto == null ? null : new BigDecimal(texto);
	}
}
