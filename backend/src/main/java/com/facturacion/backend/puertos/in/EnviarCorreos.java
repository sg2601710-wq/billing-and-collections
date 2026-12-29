package com.facturacion.backend.puertos.in;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface EnviarCorreos {

	/** La dirección desde la que se envía. Vacía si todavía no se configuró. */
	Optional<String> cuenta();

	void configurar(String cuenta, String clave);

	/** Deja de enviar desde la cuenta. La contraseña de aplicación sigue activa en Google. */
	void desvincular();

	/** Envía el PDF actual y registra el resultado. Devuelve el motivo de cada dirección que falló. */
	Map<String, String> enviar(Long empresaId, Long id, List<String> correos);
}
