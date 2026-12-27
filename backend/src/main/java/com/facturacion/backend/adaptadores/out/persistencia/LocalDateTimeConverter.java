package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.LocalDateTime;

@Converter(autoApply = true)
class LocalDateTimeConverter implements AttributeConverter<LocalDateTime, String> {

	@Override
	public String convertToDatabaseColumn(LocalDateTime valor) {
		return valor == null ? null : valor.toString();
	}

	@Override
	public LocalDateTime convertToEntityAttribute(String texto) {
		return texto == null ? null : LocalDateTime.parse(texto);
	}
}
