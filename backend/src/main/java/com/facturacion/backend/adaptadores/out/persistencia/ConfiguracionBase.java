package com.facturacion.backend.adaptadores.out.persistencia;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ConfiguracionBase {

	// SQLite crea el archivo de la base, pero no la carpeta que lo contiene.
	@Bean
	FlywayMigrationStrategy crearCarpetaYMigrar(@Value("${facturacion.carpeta-datos}") String carpeta) {
		return flyway -> {
			try {
				Files.createDirectories(Path.of(carpeta));
			} catch (IOException e) {
				throw new UncheckedIOException("No se pudo crear la carpeta de datos " + carpeta, e);
			}
			if (flyway.info().current() != null && flyway.info().pending().length > 0) {
				copiarBase(flyway, Path.of(carpeta));
			}
			flyway.migrate();
		};
	}

	// Antes de cambiar la estructura (decisión 007). VACUUM INTO deja una copia consistente aunque la base esté en uso.
	private static void copiarBase(Flyway flyway, Path carpeta) {
		String momento = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss"));
		Path copia = carpeta.resolve("facturacion-antes-de-actualizar-" + momento + ".db");
		try (Connection conexion = flyway.getConfiguration().getDataSource().getConnection();
				PreparedStatement sentencia = conexion.prepareStatement("VACUUM INTO ?")) {
			sentencia.setString(1, copia.toString());
			sentencia.execute();
		} catch (SQLException e) {
			throw new IllegalStateException("No se pudo copiar la base antes de actualizarla en " + copia, e);
		}
	}
}
