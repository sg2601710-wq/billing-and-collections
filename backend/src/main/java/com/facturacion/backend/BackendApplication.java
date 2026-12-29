package com.facturacion.backend;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import javax.swing.JOptionPane;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.scheduling.annotation.EnableScheduling;

@Slf4j
@EnableScheduling
@SpringBootApplication
public class BackendApplication {

	/** Lo define el programa que arma el instalador. Al desarrollar no hay que abrir el navegador ni mostrar ventanas. */
	private static final boolean INSTALADO = System.getProperty("jpackage.app-path") != null;
	private static final Duration ESPERA = Duration.ofMinutes(1);

	/** Queda abierto mientras funcione el sistema. Windows lo libera aunque se cierre de golpe. */
	private static FileChannel turno;

	public static void main(String[] args) {
		SpringApplication aplicacion = new SpringApplication(BackendApplication.class);
		aplicacion.setHeadless(false);
		// Antes de tocar la base, para que dos aperturas seguidas no la actualicen a la vez (RNF-04).
		aplicacion.addInitializers(contexto -> tomarElTurno(contexto.getEnvironment()));
		try {
			abrirNavegador(aplicacion.run(args).getEnvironment());
		} catch (RuntimeException error) {
			// El detalle ya quedó en el archivo de registro.
			avisar("No se pudo abrir el Sistema de Facturación.\n"
					+ "Tus datos no se borraron. Reiniciá la computadora y volvé a intentar.\n"
					+ "Si sigue sin abrir, avisá al responsable técnico.");
			System.exit(1);
		}
	}

	/** Si el sistema ya está abierto, muestra su pantalla y termina este proceso. */
	private static void tomarElTurno(ConfigurableEnvironment entorno) {
		Path carpeta = Path.of(entorno.getRequiredProperty("facturacion.carpeta-datos"));
		Instant limite = Instant.now().plus(ESPERA);
		try {
			Files.createDirectories(carpeta);
			turno = FileChannel.open(carpeta.resolve("en-uso.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
			// Se insiste porque el otro puede estar todavía abriéndose, o terminando de cerrarse.
			while (turno.tryLock() == null) {
				if (responde(entorno)) {
					log.info("El sistema ya estaba abierto");
					abrirNavegador(entorno);
					System.exit(0);
				}
				if (Instant.now().isAfter(limite)) {
					throw new IllegalStateException("Otro proceso tiene tomado el sistema y no responde");
				}
				Thread.sleep(500);
			}
		} catch (IOException error) {
			throw new IllegalStateException("No se pudo usar la carpeta de datos " + carpeta, error);
		} catch (InterruptedException error) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(error);
		}
	}

	private static boolean responde(ConfigurableEnvironment entorno) {
		try {
			HttpURLConnection conexion = (HttpURLConnection) direccion(entorno).toURL().openConnection();
			conexion.setConnectTimeout(1000);
			conexion.setReadTimeout(5000);
			return conexion.getResponseCode() == HttpURLConnection.HTTP_OK;
		} catch (IOException error) {
			return false;
		}
	}

	private static void abrirNavegador(ConfigurableEnvironment entorno) {
		if (!INSTALADO) {
			return;
		}
		try {
			Desktop.getDesktop().browse(direccion(entorno));
		} catch (IOException | UnsupportedOperationException error) {
			log.error("No se pudo abrir el navegador", error);
			avisar("El sistema está abierto, pero no se pudo mostrar.\n"
					+ "Abrí el navegador y escribí esta dirección: " + direccion(entorno));
		}
	}

	private static void avisar(String mensaje) {
		if (INSTALADO && !GraphicsEnvironment.isHeadless()) {
			JOptionPane.showMessageDialog(null, mensaje, "Sistema de Facturación", JOptionPane.WARNING_MESSAGE);
		}
	}

	private static URI direccion(ConfigurableEnvironment entorno) {
		return URI.create("http://127.0.0.1:" + entorno.getRequiredProperty("server.port") + "/");
	}
}
