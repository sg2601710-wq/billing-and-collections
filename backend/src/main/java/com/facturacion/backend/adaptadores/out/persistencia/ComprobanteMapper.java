package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.ArchivoPDF;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Factura;
import com.facturacion.backend.dominio.Recibo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ComprobanteMapper {

	private ComprobanteMapper() {
	}

	static ComprobanteEntity aEntidad(Long id, Long servicioId, Comprobante comprobante,
			List<ArchivoPDFEntity> archivosGuardados) {
		ComprobanteEntity entidad = switch (comprobante) {
			case Factura factura -> new FacturaEntity(factura.getMontoSinIva());
			case Recibo recibo -> new ReciboEntity();
			default -> throw new IllegalArgumentException("Tipo de comprobante desconocido: " + comprobante.getClass());
		};
		entidad.setId(id);
		entidad.setServicioId(servicioId);
		entidad.setNro(comprobante.getNro());
		entidad.setMontoTotal(comprobante.getMontoTotal());
		entidad.setDescripcion(comprobante.getDescripcion());
		entidad.setFechaEmision(comprobante.getFechaEmision());
		entidad.setCuitEmpresa(comprobante.getCuitEmpresa());
		entidad.setNombreEmpresa(comprobante.getNombreEmpresa());
		entidad.setPeriodo(comprobante.getPeriodo());
		entidad.setFechaInicioDeuda(comprobante.getFechaInicioDeuda());
		entidad.setFechaInicioPlazo(comprobante.getFechaInicioPlazo());
		entidad.setObservacion(comprobante.getObservacion());
		entidad.setConstanciaRecibida(comprobante.isConstanciaRecibida());
		entidad.setExcluidoAvisoDiferencias(comprobante.isExcluidoAvisoDiferencias());
		entidad.setDiferenciaAceptada(comprobante.getDiferenciaAceptada());
		entidad.setRetenciones(new ArrayList<>(
				comprobante.getRetenciones().stream().map(RetencionMapper::aEntidad).toList()));

		// Cada envío tiene que apuntar a la misma fila que su archivo.
		Map<ArchivoPDF, ArchivoPDFEntity> filas = new LinkedHashMap<>();
		comprobante.getArchivosPDF()
				.forEach(archivo -> filas.put(archivo, ArchivoPDFMapper.aEntidad(archivo, archivosGuardados)));
		entidad.setArchivosPDF(new ArrayList<>(filas.values()));
		entidad.setEnviosPDF(new ArrayList<>(comprobante.getEnviosPDF().stream().map(envio -> {
			ArchivoPDFEntity archivo = filas.get(envio.getArchivoPDF());
			if (envio.getArchivoPDF() != null && archivo == null) {
				throw new IllegalArgumentException("El envío usa un PDF que no pertenece al comprobante");
			}
			return EnvioPDFMapper.aEntidad(envio, archivo);
		}).toList()));
		return entidad;
	}

	static Comprobante aDominio(ComprobanteEntity entidad) {
		Comprobante comprobante = switch (entidad) {
			case FacturaEntity fila -> {
				Factura factura = new Factura();
				factura.setMontoSinIva(fila.getMontoSinIva());
				yield factura;
			}
			case ReciboEntity fila -> new Recibo();
			default -> throw new IllegalArgumentException("Tipo de comprobante desconocido: " + entidad.getClass());
		};
		comprobante.setNro(entidad.getNro());
		comprobante.setMontoTotal(entidad.getMontoTotal());
		comprobante.setDescripcion(entidad.getDescripcion());
		comprobante.setFechaEmision(entidad.getFechaEmision());
		comprobante.setCuitEmpresa(entidad.getCuitEmpresa());
		comprobante.setNombreEmpresa(entidad.getNombreEmpresa());
		comprobante.setPeriodo(entidad.getPeriodo());
		comprobante.setFechaInicioDeuda(entidad.getFechaInicioDeuda());
		comprobante.setFechaInicioPlazo(entidad.getFechaInicioPlazo());
		comprobante.setObservacion(entidad.getObservacion());
		comprobante.setConstanciaRecibida(entidad.isConstanciaRecibida());
		comprobante.setExcluidoAvisoDiferencias(entidad.isExcluidoAvisoDiferencias());
		comprobante.setDiferenciaAceptada(entidad.getDiferenciaAceptada());
		comprobante.setRetenciones(new ArrayList<>(
				entidad.getRetenciones().stream().map(RetencionMapper::aDominio).toList()));

		Map<Long, ArchivoPDF> archivos = new LinkedHashMap<>();
		entidad.getArchivosPDF().forEach(fila -> archivos.put(fila.getId(), ArchivoPDFMapper.aDominio(fila)));
		comprobante.setArchivosPDF(new ArrayList<>(archivos.values()));
		comprobante.setEnviosPDF(new ArrayList<>(entidad.getEnviosPDF().stream()
				.map(fila -> EnvioPDFMapper.aDominio(fila,
						fila.archivoPDF() == null ? null : archivos.get(fila.archivoPDF().getId())))
				.toList()));
		return comprobante;
	}
}
