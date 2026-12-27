package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.LocalDate;

@Converter(autoApply = true)
class LocalDateConverter implements AttributeConverter<LocalDate, String> {

	@Override
	public String convertToDatabaseColumn(LocalDate valor) {
		return valor == null ? null : valor.toString();
	}

	@Override
	public LocalDate convertToEntityAttribute(String texto) {
		return texto == null ? null : LocalDate.parse(texto);
	}
}
