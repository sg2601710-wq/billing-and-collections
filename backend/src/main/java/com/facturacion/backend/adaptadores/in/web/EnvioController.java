package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.ArchivoPDF;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.EnvioPDF;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.EnviarCorreos;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import com.facturacion.backend.puertos.in.GestionarEnvios;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class EnvioController {

	private static final String COMPROBANTE = "/api/empresas/{empresaId}/comprobantes/{id}";

	private final GestionarComprobantes comprobantes;
	private final GestionarEnvios envios;
	private final EnviarCorreos correos;

	/**
	 * @param contacto si sigue entre los correos de la empresa
	 * @param fallo motivo del envío que falta resolver; falta si no hay
	 * @param propuesto si conviene elegirlo de entrada
	 */
	record DestinatarioResponse(String correo, boolean contacto, String fallo, boolean propuesto) {
	}

	/**
	 * @param correo falta si se marcó como enviado por fuera sin una dirección
	 * @param pdf falta si se marcó sin tener un PDF
	 * @param quitable si es una marca que se puede quitar
	 */
	record RealizadoResponse(LocalDateTime fecha, String correo, String pdf, boolean actual, boolean externo,
			boolean quitable) {
	}

	/** @param historial solo los que salieron bien, del más reciente al más viejo */
	record EnviosResponse(String pdf, LocalDateTime cargado, boolean enviado, boolean constanciaRecibida,
			List<DestinatarioResponse> destinatarios, List<RealizadoResponse> historial) {

		static EnviosResponse de(Registrado registrado) {
			Comprobante comprobante = registrado.comprobante();
			ArchivoPDF actual = comprobante.pdfActual().orElse(null);
			List<String> contactos = registrado.empresa().getEmails();
			List<String> propuestos = comprobante.destinatariosPropuestos(registrado.empresa());
			Map<String, String> fallidos = comprobante.correosFallidos();
			Set<String> todos = new LinkedHashSet<>(contactos);
			todos.addAll(fallidos.keySet());
			List<EnvioPDF> vigentes = comprobante.enviosVigentes();
			return new EnviosResponse(actual == null ? null : actual.getNombre(),
					actual == null ? null : actual.getFechaCarga(), comprobante.estaEnviado(),
					comprobante.isConstanciaRecibida(),
					todos.stream().map(correo -> new DestinatarioResponse(correo, contactos.contains(correo),
							fallidos.get(correo), propuestos.contains(correo))).toList(),
					comprobante.getEnviosPDF().reversed().stream().filter(EnvioPDF::isFueEnviado)
							.map(envio -> new RealizadoResponse(envio.getFechaEnvio(), envio.getEmail(),
									envio.getArchivoPDF() == null ? null : envio.getArchivoPDF().getNombre(),
									envio.getArchivoPDF() == actual, envio.isEsExterno(),
									envio.isEsExterno() && vigentes.contains(envio)))
							.toList());
		}
	}

	@GetMapping(COMPROBANTE + "/envios")
	EnviosResponse consultar(@PathVariable Long empresaId, @PathVariable Long id) {
		return EnviosResponse.de(comprobantes.buscar(empresaId, id));
	}

	/**
	 * @param correos a los que conviene enviarlo; vacío si la empresa no tiene o si hay que corregir uno que falló
	 * @param fallo motivo del último intento; falta si no falló
	 */
	record PorEnviarResponse(Long empresaId, Long id, TipoComprobante tipo, String nro, String empresa, String servicio,
			LocalDate fechaEmision, String pdf, List<String> correos, String fallo) {

		static PorEnviarResponse de(Registrado registrado) {
			Comprobante comprobante = registrado.comprobante();
			return new PorEnviarResponse(registrado.empresaId(), registrado.id(), comprobante.tipo(), comprobante.getNro(),
					comprobante.getNombreEmpresa(), registrado.servicio(), comprobante.getFechaEmision(),
					comprobante.pdfActual().orElseThrow().getNombre(),
					comprobante.destinatariosPropuestos(registrado.empresa()),
					comprobante.correosFallidos().values().stream().findFirst().orElse(null));
		}
	}

	/** Los que tienen todo para enviarse desde el sistema, del más reciente al más viejo. */
	@GetMapping("/api/comprobantes/por-enviar")
	List<PorEnviarResponse> listarPorEnviar() {
		return comprobantes.listar().reversed().stream().filter(registrado -> {
			Comprobante comprobante = registrado.comprobante();
			return comprobante.pdfActual().isPresent() && !comprobante.estaEnviado()
					&& comprobante.datosFaltantes(registrado.empresa()).isEmpty();
		}).map(PorEnviarResponse::de).toList();
	}

	@PutMapping(path = COMPROBANTE + "/pdf", consumes = MediaType.APPLICATION_PDF_VALUE)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void adjuntarPdf(@PathVariable Long empresaId, @PathVariable Long id, @RequestParam String nombre,
			@RequestBody byte[] contenido) {
		envios.adjuntarPdf(empresaId, id, new GestionarEnvios.Pdf(nombre, contenido));
	}

	/** Se abre en el navegador. Sin caché, para que después de reemplazarlo no se vea el anterior. */
	@GetMapping(COMPROBANTE + "/pdf")
	ResponseEntity<byte[]> abrirPdf(@PathVariable Long empresaId, @PathVariable Long id) {
		GestionarEnvios.Pdf pdf = envios.abrirPdf(empresaId, id);
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.inline().filename(pdf.nombre(), StandardCharsets.UTF_8).build().toString())
				.body(pdf.contenido());
	}

	record EnvioRequest(List<String> correos) {
	}

	/** Devuelve el motivo de cada dirección que falló. */
	@PostMapping(COMPROBANTE + "/envios")
	Map<String, String> enviar(@PathVariable Long empresaId, @PathVariable Long id, @RequestBody EnvioRequest envio) {
		return correos.enviar(empresaId, id, envio.correos());
	}

	@PutMapping(COMPROBANTE + "/envio-externo")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void marcarEnvioExterno(@PathVariable Long empresaId, @PathVariable Long id,
			@RequestParam(required = false) String correo) {
		envios.marcarEnvioExterno(empresaId, id, correo);
	}

	@DeleteMapping(COMPROBANTE + "/envio-externo")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void quitarEnvioExterno(@PathVariable Long empresaId, @PathVariable Long id,
			@RequestParam(required = false) String correo) {
		envios.quitarEnvioExterno(empresaId, id, correo);
	}

	record CorreccionRequest(String anterior, String nuevo) {
	}

	@PutMapping("/api/empresas/{empresaId}/correos")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void corregirCorreo(@PathVariable Long empresaId, @RequestBody CorreccionRequest correccion) {
		envios.corregirCorreo(empresaId, correccion.anterior(), correccion.nuevo());
	}

	@PutMapping(COMPROBANTE + "/constancia")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void marcarConstancia(@PathVariable Long empresaId, @PathVariable Long id) {
		envios.marcarConstancia(empresaId, id, true);
	}

	@DeleteMapping(COMPROBANTE + "/constancia")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void quitarConstancia(@PathVariable Long empresaId, @PathVariable Long id) {
		envios.marcarConstancia(empresaId, id, false);
	}

	/** Nunca incluye la clave (RNF-11). */
	record CuentaResponse(String cuenta) {
	}

	record CuentaRequest(String cuenta, String clave) {
	}

	@GetMapping("/api/cuenta-de-correo")
	CuentaResponse cuenta() {
		return new CuentaResponse(correos.cuenta().orElse(null));
	}

	@PutMapping("/api/cuenta-de-correo")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void configurarCuenta(@RequestBody CuentaRequest datos) {
		correos.configurar(datos.cuenta(), datos.clave());
	}

	@DeleteMapping("/api/cuenta-de-correo")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void desvincularCuenta() {
		correos.desvincular();
	}

	record AsociadoResponse(TipoComprobante tipo, String nro, String empresa) {
	}

	/** Reconoce de qué comprobante es. De a uno, para mostrar el avance cuando se cargan muchos. */
	@PostMapping(path = "/api/pdf", consumes = MediaType.APPLICATION_PDF_VALUE)
	AsociadoResponse asociarPdf(@RequestParam String nombre, @RequestBody byte[] contenido) {
		Comprobante comprobante = envios.asociarPdf(new GestionarEnvios.Pdf(nombre, contenido));
		return new AsociadoResponse(comprobante.tipo(), comprobante.getNro(), comprobante.getNombreEmpresa());
	}
}
