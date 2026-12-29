package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.ArchivoPDF;
import com.facturacion.backend.dominio.Comprobante;
import java.util.List;
import java.util.Map;

/** El PDF de cada comprobante y a quién se le envió (RF-013 y RF-014). */
public interface GestionarEnvios {

	record Pdf(String nombre, byte[] contenido) {
	}

	/** Lo que hay que enviar. */
	record Preparado(ArchivoPDF archivo, byte[] contenido, String asunto, String texto) {
	}

	/** Si ya tenía uno lo reemplaza. */
	void adjuntarPdf(Long empresaId, Long id, Pdf pdf);

	/**
	 * Busca de qué comprobante es por el tipo, el número y el CUIT que figuran en el PDF, y se lo adjunta. No reemplaza
	 * uno anterior. Devuelve el comprobante.
	 */
	Comprobante asociarPdf(Pdf pdf);

	/** El actual. */
	Pdf abrirPdf(Long empresaId, Long id);

	/** Comprueba que se pueda enviar a esas direcciones. */
	Preparado preparar(Long empresaId, Long id, List<String> correos);

	/** @param fallos el motivo de cada dirección que falló */
	void registrar(Long empresaId, Long id, ArchivoPDF archivo, List<String> correos, Map<String, String> fallos);

	/** El correo es el de un envío fallido. Falta si no había fallos. */
	void marcarEnvioExterno(Long empresaId, Long id, String correo);

	void quitarEnvioExterno(Long empresaId, Long id, String correo);

	/** Corrige el contacto de la empresa y lo que tenga pendiente de envío en todos sus comprobantes. */
	void corregirCorreo(Long empresaId, String anterior, String nuevo);

	/** No acredita dinero (RN-131). */
	void marcarConstancia(Long empresaId, Long id, boolean recibida);
}
