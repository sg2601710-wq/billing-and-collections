package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.ArchivoPDF;
import java.util.List;

final class ArchivoPDFMapper {

	private ArchivoPDFMapper() {
	}

	/** Conserva el id si el archivo ya estaba guardado. Se reconoce por nombre y fecha de carga, que no se editan. */
	static ArchivoPDFEntity aEntidad(ArchivoPDF archivo, List<ArchivoPDFEntity> guardados) {
		Long id = guardados.stream()
				.filter(guardado -> guardado.getNombre().equals(archivo.getNombre())
						&& guardado.getFechaCarga().equals(archivo.getFechaCarga()))
				.map(ArchivoPDFEntity::getId)
				.findFirst().orElse(null);
		return new ArchivoPDFEntity(id, archivo.getNombre(), archivo.getFechaCarga());
	}

	static ArchivoPDF aDominio(ArchivoPDFEntity entidad) {
		return new ArchivoPDF(entidad.getNombre(), entidad.getFechaCarga());
	}
}
