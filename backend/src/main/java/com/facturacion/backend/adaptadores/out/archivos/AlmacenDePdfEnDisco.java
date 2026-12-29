package com.facturacion.backend.adaptadores.out.archivos;

import com.facturacion.backend.puertos.out.AlmacenDePdf;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** En la carpeta de datos, para que una actualización no los toque (RNF-13). */
@Slf4j
@Component
class AlmacenDePdfEnDisco implements AlmacenDePdf {

	private final Path carpeta;

	AlmacenDePdfEnDisco(@Value("${facturacion.carpeta-datos}") Path carpetaDeDatos) {
		carpeta = carpetaDeDatos.resolve("pdf");
	}

	@Override
	public void guardar(Long id, byte[] contenido) {
		try {
			Files.createDirectories(carpeta);
			Path temporal = carpeta.resolve(id + ".tmp");
			// SYNC: que esté en el disco antes de confirmar la transacción.
			Files.write(temporal, contenido, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
					StandardOpenOption.WRITE, StandardOpenOption.SYNC);
			Files.move(temporal, archivo(id), StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException error) {
			throw new UncheckedIOException(error);
		}
	}

	@Override
	public Optional<byte[]> leer(Long id) {
		if (Files.notExists(archivo(id))) {
			return Optional.empty();
		}
		try {
			return Optional.of(Files.readAllBytes(archivo(id)));
		} catch (IOException error) {
			throw new UncheckedIOException(error);
		}
	}

	@Override
	public void eliminar(Long id) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

			@Override
			public void afterCommit() {
				try {
					Files.deleteIfExists(archivo(id));
				} catch (IOException error) {
					// El comprobante ya se eliminó. Que sobre el archivo no afecta nada.
					log.warn("No se pudo borrar el PDF {}", id, error);
				}
			}
		});
	}

	private Path archivo(Long id) {
		return carpeta.resolve(id + ".pdf");
	}
}
