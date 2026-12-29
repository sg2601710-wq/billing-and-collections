package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.puertos.in.EnviarCorreos;
import com.facturacion.backend.puertos.in.GestionarEnvios;
import com.facturacion.backend.puertos.out.Correo;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Sin transacción, para que un envío lento no bloquee otros guardados. Si el sistema se cierra antes de registrar el
 * resultado, el correo puede haber salido sin quedar anotado.
 */
@Service
@RequiredArgsConstructor
class CorreoService implements EnviarCorreos {

	private final GestionarEnvios envios;
	private final Correo correo;

	@Override
	public Optional<String> cuenta() {
		return correo.cuenta();
	}

	@Override
	public void configurar(String cuenta, String clave) {
		if (cuenta == null || cuenta.isBlank() || clave == null || clave.isBlank()) {
			throw new ReglaDeNegocioException("Ingresá la cuenta y la contraseña de aplicación.");
		}
		// Google la muestra en grupos de cuatro letras, pero los espacios no son parte de la clave.
		correo.configurar(cuenta.strip(), clave.replaceAll("\\s", ""));
	}

	@Override
	public void desvincular() {
		correo.desvincular();
	}

	@Override
	public Map<String, String> enviar(Long empresaId, Long id, List<String> correos) {
		List<String> elegidos = correos == null ? List.of() : correos.stream().distinct().toList();
		GestionarEnvios.Preparado preparado = envios.preparar(empresaId, id, elegidos);
		Map<String, String> fallos = correo.enviar(elegidos, preparado.asunto(), preparado.texto(),
				preparado.archivo().getNombre(), preparado.contenido());
		envios.registrar(empresaId, id, preparado.archivo(), elegidos, fallos);
		return fallos;
	}
}
