package com.facturacion.backend.puertos.out;

import java.util.Optional;

/** Guarda los archivos PDF fuera de la base, cada uno con el id de sus datos. */
public interface AlmacenDePdf {

	void guardar(Long id, byte[] contenido);

	/** Vacío si el archivo no está en la carpeta. */
	Optional<byte[]> leer(Long id);

	/** Recién se borra cuando se confirma la transacción, para no perderlo si se deshace. */
	void eliminar(Long id);
}
