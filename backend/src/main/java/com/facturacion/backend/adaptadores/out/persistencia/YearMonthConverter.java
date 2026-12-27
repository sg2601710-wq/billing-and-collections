package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.YearMonth;

@Converter(autoApply = true)
class YearMonthConverter implements AttributeConverter<YearMonth, String> {

	@Override
	public String convertToDatabaseColumn(YearMonth valor) {
		return valor == null ? null : valor.toString();
	}

	@Override
	public YearMonth convertToEntityAttribute(String texto) {
		return texto == null ? null : YearMonth.parse(texto);
	}
}
