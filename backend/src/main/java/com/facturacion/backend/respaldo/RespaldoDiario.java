package com.facturacion.backend.respaldo;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Copia la base una vez por día y los PDF nuevos en la carpeta de OneDrive, que los sube a la nube (RNF-15). */
@Slf4j
@RestController
class RespaldoDiario {

	private static final int DIARIAS = 30;
	private static final int MESES = 12;
	private static final String NOMBRE = "facturacion-\\d{4}-\\d{2}-\\d{2}\\.db";

	private final DataSource base;
	private final Path pdf;
	private final String carpetaDeOneDrive;
	private volatile String problema;

	RespaldoDiario(DataSource base, @Value("${facturacion.carpeta-datos}") Path carpetaDeDatos,
			@Value("${facturacion.carpeta-copias}") String carpetaDeOneDrive) {
		this.base = base;
		this.pdf = carpetaDeDatos.resolve("pdf");
		this.carpetaDeOneDrive = carpetaDeOneDrive;
	}

	/** @param problema mensaje para la persona usuaria; falta si la copia de hoy está hecha */
	record Estado(String problema) {
	}

	@GetMapping("/api/respaldo")
	Estado estado() {
		return new Estado(problema);
	}

	/** Se revisa seguido porque el sistema puede quedar encendido varios días, y para reintentar si falló. */
	@Scheduled(fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
	void copiarSiFaltaLaDeHoy() {
		if (carpetaDeOneDrive.isBlank() || !Files.isDirectory(Path.of(carpetaDeOneDrive))) {
			informar("No se encontró la carpeta de OneDrive, así que no se están haciendo copias de seguridad."
					+ " Avisá al responsable técnico.", null);
			return;
		}
		Path carpeta = Path.of(carpetaDeOneDrive, "SistemaFacturacion", "copias");
		LocalDate hoy = LocalDate.now();
		try {
			Files.createDirectories(carpeta);
			if (Files.notExists(copia(carpeta, hoy))) {
				copiar(base, copia(carpeta, hoy));
			}
			copiarPdf(pdf, carpeta.resolve("pdf"));
			problema = null;
		} catch (IOException | SQLException error) {
			informar("No se pudo hacer la copia de seguridad de hoy. Se vuelve a intentar solo. Si el aviso sigue,"
					+ " avisá al responsable técnico.", error);
			return;
		}
		borrarViejas(carpeta, hoy);
	}

	/** Con otro nombre hasta terminar, para que una copia interrumpida no parezca completa. OneDrive no sube los .tmp. */
	private static void copiar(DataSource base, Path destino) throws IOException, SQLException {
		Path temporal = destino.resolveSibling(destino.getFileName() + ".tmp");
		Files.deleteIfExists(temporal);
		// VACUUM INTO deja una copia consistente aunque la base esté en uso.
		try (Connection conexion = base.getConnection();
				PreparedStatement sentencia = conexion.prepareStatement("VACUUM INTO ?")) {
			sentencia.setString(1, temporal.toString());
			sentencia.execute();
		}
		// SQLite no espera a que esta copia llegue al disco.
		try (FileChannel archivo = FileChannel.open(temporal, StandardOpenOption.WRITE)) {
			archivo.force(true);
		}
		Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE);
	}

	/**
	 * Los que faltan o cambiaron. Después de recuperar una copia vieja, un número de archivo se puede volver a usar para
	 * otro PDF. Los borrados se conservan, porque una copia anterior de la base los puede necesitar.
	 */
	static void copiarPdf(Path origen, Path destino) throws IOException {
		if (Files.notExists(origen)) {
			return;
		}
		Files.createDirectories(destino);
		List<Path> archivos;
		try (Stream<Path> todos = Files.list(origen)) {
			archivos = todos.filter(archivo -> archivo.toString().endsWith(".pdf")).toList();
		}
		for (Path archivo : archivos) {
			Path copia = destino.resolve(archivo.getFileName());
			if (Files.notExists(copia) || Files.size(copia) != Files.size(archivo)
					|| !Files.getLastModifiedTime(copia).equals(Files.getLastModifiedTime(archivo))) {
				Path temporal = destino.resolve(archivo.getFileName() + ".tmp");
				Files.copy(archivo, temporal, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
				Files.move(temporal, copia, StandardCopyOption.ATOMIC_MOVE);
			}
		}
	}

	private static void borrarViejas(Path carpeta, LocalDate hoy) {
		try (Stream<Path> archivos = Files.list(carpeta)) {
			List<LocalDate> fechas = archivos.map(archivo -> archivo.getFileName().toString())
					.filter(nombre -> nombre.matches(NOMBRE))
					.map(nombre -> LocalDate.parse(nombre.substring("facturacion-".length(), nombre.length() - ".db".length())))
					.toList();
			for (LocalDate fecha : vencidas(fechas, hoy)) {
				Files.delete(copia(carpeta, fecha));
			}
		} catch (IOException error) {
			// OneDrive puede tener el archivo en uso. Se vuelve a intentar en la próxima revisión.
			log.warn("No se pudieron borrar las copias viejas", error);
		}
	}

	/** Las que no están entre las 30 más recientes ni son la última de alguno de los 12 meses más recientes. */
	static List<LocalDate> vencidas(List<LocalDate> fechas, LocalDate hoy) {
		List<LocalDate> recientes = fechas.stream().sorted(Comparator.reverseOrder()).toList();
		Set<YearMonth> meses = new HashSet<>();
		return recientes.stream().filter(fecha -> {
			boolean ultimaDelMes = meses.add(YearMonth.from(fecha));
			return !(ultimaDelMes && YearMonth.from(fecha).isAfter(YearMonth.from(hoy).minusMonths(MESES)));
		}).filter(fecha -> recientes.indexOf(fecha) >= DIARIAS).toList();
	}

	private static Path copia(Path carpeta, LocalDate fecha) {
		return carpeta.resolve("facturacion-" + fecha + ".db");
	}

	private void informar(String mensaje, Exception error) {
		// Una vez por problema, para no llenar el registro.
		if (!mensaje.equals(problema)) {
			log.error(mensaje, error);
		}
		problema = mensaje;
	}
}
