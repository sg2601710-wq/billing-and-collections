package com.facturacion.backend.adaptadores.out.persistencia;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
			flyway.migrate();
		};
	}
}
