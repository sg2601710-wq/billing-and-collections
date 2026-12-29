package com.facturacion.backend.puertos.out;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** La cuenta desde la que se envían los correos (RNF-11). */
public interface Correo {

	/** La dirección. Vacía si todavía no se configuró. */
	Optional<String> cuenta();

	/** Comprueba que el servicio acepte la clave y la guarda cifrada. */
	void configurar(String cuenta, String clave);

	/** Borra la cuenta y la clave guardadas. */
	void desvincular();

	/** Manda un correo a cada dirección. Devuelve el motivo de las que fallaron. */
	Map<String, String> enviar(List<String> direcciones, String asunto, String texto, String nombreDelPdf, byte[] pdf);
}
