package com.facturacion.backend.adaptadores.out.correo;

import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.puertos.out.Correo;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;
import jakarta.mail.internet.MimeMessage;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/** La cuenta se guarda en un archivo y no en la base, para que la clave no llegue a las copias de seguridad (RNF-11). */
@Slf4j
@Component
class CorreoDeGoogle implements Correo {

	private static final String CLAVE_RECHAZADA = "Google no aceptó la cuenta o la contraseña de aplicación.";

	/** La imagen va dentro del correo, para que se vea sin descargar nada de internet. */
	private static final String FIRMA = "<br><br><img src=\"cid:firma\" width=\"648\" style=\"max-width:100%%;height:auto\""
			+ " alt=\"%s\">";

	private final JavaMailSenderImpl servidor;
	private final String nombreDelRemitente;
	private final Resource firma;
	private final Path archivo;

	CorreoDeGoogle(JavaMailSenderImpl servidor, @Value("${facturacion.nombre-remitente}") String nombreDelRemitente,
			@Value("${facturacion.firma}") Resource firma, @Value("${facturacion.carpeta-datos}") Path carpetaDeDatos) {
		this.servidor = servidor;
		this.nombreDelRemitente = nombreDelRemitente;
		this.firma = firma;
		archivo = carpetaDeDatos.resolve("correo.properties");
	}

	@Override
	public Optional<String> cuenta() {
		return Optional.ofNullable(guardado().getProperty("cuenta"));
	}

	private Properties guardado() {
		Properties datos = new Properties();
		if (Files.exists(archivo)) {
			try (Reader lectura = Files.newBufferedReader(archivo)) {
				datos.load(lectura);
			} catch (IOException error) {
				throw new UncheckedIOException(error);
			}
		}
		return datos;
	}

	@Override
	public synchronized void configurar(String cuenta, String clave) {
		servidor.setUsername(cuenta);
		servidor.setPassword(clave);
		try {
			servidor.testConnection();
		} catch (AuthenticationFailedException error) {
			log.warn("Google rechazó la cuenta de correo", error);
			throw new ReglaDeNegocioException(CLAVE_RECHAZADA
					+ " Revisá las dos. La clave no es la que usás para entrar a Gmail: es una de 16 letras.");
		} catch (MessagingException error) {
			log.warn("No se pudo comprobar la cuenta de correo", error);
			throw new ReglaDeNegocioException(
					"No se pudo comprobar la cuenta con Google. Revisá la conexión a internet y volvé a intentar.");
		}
		Properties datos = new Properties();
		datos.setProperty("cuenta", cuenta);
		try {
			datos.setProperty("clave", CifradoDeWindows.cifrar(clave));
			if (!CifradoDeWindows.DISPONIBLE) {
				log.warn("La clave de correo se guarda sin cifrar en {}, porque esto no es Windows", archivo);
				Files.deleteIfExists(archivo);
				Files.createFile(archivo, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
			}
			try (Writer escritura = Files.newBufferedWriter(archivo)) {
				datos.store(escritura, null);
			}
		} catch (IOException error) {
			log.error("No se pudo guardar la cuenta de correo", error);
			throw new ReglaDeNegocioException("No se pudo guardar la clave cifrada, así que no se guardó nada."
					+ " El detalle está en el archivo de registro.");
		}
	}

	@Override
	public synchronized void desvincular() {
		try {
			Files.deleteIfExists(archivo);
		} catch (IOException error) {
			throw new UncheckedIOException(error);
		}
		servidor.setPassword(null);
	}

	@Override
	public synchronized Map<String, String> enviar(List<String> direcciones, String asunto, String texto,
			String nombreDelPdf, byte[] pdf) {
		Properties datos = guardado();
		if (datos.getProperty("cuenta") == null) {
			throw new ReglaDeNegocioException("Falta configurar la cuenta de correo. Cargala en «Cuenta de correo».");
		}
		servidor.setUsername(datos.getProperty("cuenta"));
		try {
			servidor.setPassword(CifradoDeWindows.descifrar(datos.getProperty("clave")));
		} catch (IOException error) {
			log.error("No se pudo descifrar la clave de correo", error);
			throw new ReglaDeNegocioException("No se pudo leer la clave guardada, por ejemplo porque cambió la PC."
					+ " Volvé a cargarla en «Cuenta de correo».");
		}
		Map<String, MimeMessage> mensajes = new LinkedHashMap<>();
		direcciones.forEach(direccion -> mensajes.put(direccion, mensaje(direccion, asunto, texto, nombreDelPdf, pdf)));
		return enviar(mensajes);
	}

	private MimeMessage mensaje(String direccion, String asunto, String texto, String nombreDelPdf, byte[] pdf) {
		MimeMessage mensaje = servidor.createMimeMessage();
		try {
			MimeMessageHelper datos = new MimeMessageHelper(mensaje, true, StandardCharsets.UTF_8.name());
			datos.setFrom(servidor.getUsername(), nombreDelRemitente);
			datos.setTo(direccion);
			datos.setSubject(asunto);
			// La versión sin formato es para los programas que no muestran HTML.
			datos.setText(texto, HtmlUtils.htmlEscape(texto, "UTF-8").replace("\n", "<br>")
					+ FIRMA.formatted(HtmlUtils.htmlEscape(nombreDelRemitente, "UTF-8")));
			datos.addInline("firma", "firma.jpg", firma, "image/jpeg");
			datos.addAttachment(nombreDelPdf, new ByteArrayResource(pdf), "application/pdf");
		} catch (MessagingException | UnsupportedEncodingException error) {
			throw new IllegalStateException(error);
		}
		return mensaje;
	}

	/** Usa una sola conexión. Que falle una dirección no frena a las demás. */
	private Map<String, String> enviar(Map<String, MimeMessage> mensajes) {
		Map<String, String> fallos = new HashMap<>();
		try {
			servidor.send(mensajes.values().toArray(MimeMessage[]::new));
		} catch (MailAuthenticationException error) {
			log.warn("Google rechazó la cuenta de correo", error);
			mensajes.keySet().forEach(direccion -> fallos.put(direccion,
					CLAVE_RECHAZADA + " Avisá al responsable técnico."));
		} catch (MailSendException error) {
			mensajes.forEach((direccion, mensaje) -> {
				Exception motivo = error.getFailedMessages().get(mensaje);
				if (motivo != null) {
					log.warn("Falló un envío de correo", motivo);
					fallos.put(direccion, explicar(motivo));
				}
			});
			if (fallos.isEmpty()) {
				// Salieron todos y lo que falló fue cerrar la conexión.
				log.warn("El servicio de correo cerró mal la conexión", error);
			}
		}
		return fallos;
	}

	private static String explicar(Exception motivo) {
		if (!(motivo instanceof SendFailedException rechazo)) {
			return "No se pudo conectar con el servicio de correo. Revisá la conexión a internet.";
		}
		return rechazo.getInvalidAddresses() != null && rechazo.getInvalidAddresses().length > 0
				? "El servicio de correo rechazó la dirección. Revisá que esté bien escrita."
				: "Google rechazó el envío. Probá más tarde y, si sigue fallando, avisá al responsable técnico.";
	}
}
