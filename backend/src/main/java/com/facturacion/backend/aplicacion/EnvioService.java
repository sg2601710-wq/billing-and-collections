package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.ArchivoPDF;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import com.facturacion.backend.puertos.in.GestionarEmpresas;
import com.facturacion.backend.puertos.in.GestionarEnvios;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.AlmacenDePdf;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import com.facturacion.backend.puertos.out.LectorDePdf;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class EnvioService implements GestionarEnvios {

	/** Gmail admite 25 MB por correo, y al enviarlo el archivo ocupa un tercio más. */
	private static final int TAMANIO_MAXIMO = 18 * 1024 * 1024;

	private final GestionarComprobantes registrados;
	private final GestionarEmpresas empresas;
	private final ComprobanteRepository comprobantes;
	private final AlmacenDePdf archivos;
	private final LectorDePdf lector;

	@Override
	public void adjuntarPdf(Long empresaId, Long id, Pdf pdf) {
		verificar(pdf.contenido());
		adjuntar(id, registrados.buscar(empresaId, id).comprobante(), pdf);
	}

	private void adjuntar(Long id, Comprobante comprobante, Pdf pdf) {
		comprobante.adjuntarPdf(pdf.nombre(), LocalDateTime.now());
		comprobantes.actualizar(id, comprobante);
		archivos.guardar(comprobantes.idsDePdf(id).getLast(), pdf.contenido());
	}

	private static void verificar(byte[] contenido) {
		if (!new String(contenido, 0, Math.min(contenido.length, 1024), StandardCharsets.ISO_8859_1).contains("%PDF-")) {
			throw new ReglaDeNegocioException("El archivo no es un PDF. Elegí otro.");
		}
		if (contenido.length > TAMANIO_MAXIMO) {
			throw new ReglaDeNegocioException("El PDF pesa más de 18 MB y no se podría enviar por correo. Elegí otro.");
		}
	}

	@Override
	public Comprobante asociarPdf(Pdf pdf) {
		verificar(pdf.contenido());
		String texto = lector.leer(pdf.contenido());
		if (texto.isBlank()) {
			throw new ReglaDeNegocioException("No tiene texto que se pueda leer. Puede ser una imagen escaneada.");
		}
		TextoDeComprobante.Identificado buscado = TextoDeComprobante.identificar(texto)
				.orElseThrow(() -> new ReglaDeNegocioException("No se pudo reconocer si es factura o recibo, o su número."));
		Map.Entry<Long, Comprobante> encontrado = comprobantes.listarPorNumero(buscado.nro()).entrySet().stream()
				.filter(otro -> otro.getValue().tipo() == buscado.tipo()).findFirst()
				.orElseThrow(() -> new ReglaDeNegocioException("Parece "
						+ (buscado.tipo() == TipoComprobante.FACTURA ? "la factura " : "el recibo ") + buscado.nro()
						+ ", pero no hay ningún comprobante cargado con ese número."));
		Comprobante comprobante = encontrado.getValue();
		String nombre = comprobante.identificacion() + ", de «" + comprobante.getNombreEmpresa() + "»";
		// Sin esto, un número mal cargado haría que se envíe a un cliente la factura de otro.
		if (comprobante.getCuitEmpresa() == null
				|| !TextoDeComprobante.contieneCuit(texto, comprobante.getCuitEmpresa())) {
			throw new ReglaDeNegocioException("Parece " + nombre + ", pero el CUIT de esa empresa no figura en el PDF.");
		}
		if (comprobante.pdfActual().isPresent()) {
			throw new ReglaDeNegocioException("Es " + nombre + ", que ya tiene un PDF.");
		}
		adjuntar(encontrado.getKey(), comprobante, pdf);
		return comprobante;
	}

	@Override
	@Transactional(readOnly = true)
	public Pdf abrirPdf(Long empresaId, Long id) {
		ArchivoPDF archivo = registrados.buscar(empresaId, id).comprobante().pdfActual()
				.orElseThrow(() -> new NoEncontradoException("El comprobante no tiene un PDF adjunto."));
		return new Pdf(archivo.getNombre(), leerActual(id));
	}

	private byte[] leerActual(Long id) {
		return archivos.leer(comprobantes.idsDePdf(id).getLast()).orElseThrow(() -> new NoEncontradoException(
				"No se encontró el archivo del PDF. Volvé a adjuntarlo o avisá al responsable técnico."));
	}

	@Override
	@Transactional(readOnly = true)
	public Preparado preparar(Long empresaId, Long id, List<String> correos) {
		Registrado registrado = registrados.buscar(empresaId, id);
		Comprobante comprobante = registrado.comprobante();
		comprobante.verificarEnvio(registrado.empresa(), correos);
		boolean esFactura = comprobante.tipo() == TipoComprobante.FACTURA;
		return new Preparado(comprobante.pdfActual().orElseThrow(), leerActual(id),
				esFactura ? "Factura de servicios" : "Recibo de servicios",
				"Buenos días, en el archivo adjunto envío " + (esFactura ? "la factura" : "el recibo")
						+ " de los servicios prestados.\nPor favor confirmar la recepción " + (esFactura ? "de la misma" : "del mismo")
						+ " y dar aviso cuando se encuentre disponible el pago.\nSaludos y buena jornada.");
	}

	@Override
	public void registrar(Long empresaId, Long id, ArchivoPDF archivo, List<String> correos,
			Map<String, String> fallos) {
		cambiar(empresaId, id, comprobante -> {
			// Se vuelve a leer, porque mientras se enviaba se pudo reemplazar.
			ArchivoPDF enviado = comprobante.getArchivosPDF().stream()
					.filter(otro -> otro.getNombre().equals(archivo.getNombre())
							&& otro.getFechaCarga().equals(archivo.getFechaCarga()))
					.findFirst().orElseThrow();
			correos.forEach(correo -> comprobante.registrarEnvio(enviado, correo, fallos.get(correo), LocalDateTime.now()));
		});
	}

	@Override
	public void marcarEnvioExterno(Long empresaId, Long id, String correo) {
		cambiar(empresaId, id, comprobante -> comprobante.marcarEnvioExterno(correo, LocalDateTime.now()));
	}

	@Override
	public void quitarEnvioExterno(Long empresaId, Long id, String correo) {
		cambiar(empresaId, id, comprobante -> comprobante.quitarEnvioExterno(correo));
	}

	@Override
	public void corregirCorreo(Long empresaId, String anterior, String nuevo) {
		if (nuevo == null || nuevo.isBlank()) {
			throw new ReglaDeNegocioException("Ingresá el correo corregido.");
		}
		Empresa empresa = empresas.buscar(empresaId);
		List<String> correos = new ArrayList<>(empresa.getEmails());
		// Puede faltar si ya se cambió desde Empresas.
		if (!Collections.replaceAll(correos, anterior, nuevo.strip())) {
			correos.add(nuevo.strip());
		}
		empresa.setEmails(correos);
		empresas.modificar(empresaId, empresa);
		registrados.listar(empresaId).forEach(registrado -> {
			if (registrado.comprobante().corregirCorreo(anterior, nuevo.strip())) {
				comprobantes.actualizar(registrado.id(), registrado.comprobante());
			}
		});
	}

	@Override
	public void marcarConstancia(Long empresaId, Long id, boolean recibida) {
		cambiar(empresaId, id, comprobante -> comprobante.setConstanciaRecibida(recibida));
	}

	private void cambiar(Long empresaId, Long id, Consumer<Comprobante> cambio) {
		Comprobante comprobante = registrados.buscar(empresaId, id).comprobante();
		cambio.accept(comprobante);
		comprobantes.actualizar(id, comprobante);
	}
}
