package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Aplicado;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Deuda;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.core.io.ClassPathResource;

/** La deuda de cada empresa, para enviársela. Cada una empieza en una página nueva (RF-034). */
final class ReporteEnPdf {

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final Locale ARGENTINA = Locale.forLanguageTag("es-AR");
	private static final Color AZUL = new Color(0x1F4E78);
	private static final Color ROJO = new Color(0xC00000);
	private static final Color GRIS = new Color(0x505050);

	private static final float MARGEN = 36;
	private static final float RENGLON = 12;
	private static final String[] TITULOS = {"Comprobante", "Emisión", "Vencimiento", "Descripción", "Total", "Cobrado",
			"Retenciones", "Saldo"};
	/** Suman el ancho de una hoja A4 apaisada sin los márgenes. Los importes son las últimas cuatro columnas. */
	private static final float[] ANCHOS = {92, 62, 68, 228, 80, 80, 80, 80};
	private static final int PRIMER_IMPORTE = 4;

	private final PDFont normal = new PDType1Font(FontName.HELVETICA);
	private final PDFont negrita = new PDType1Font(FontName.HELVETICA_BOLD);
	/** Las letras que tienen esas fuentes, que vienen con todos los lectores de PDF. */
	private final CharsetEncoder letras = Charset.forName("windows-1252").newEncoder();
	private final PDDocument documento;
	private final LocalDate cierre;
	private PDPageContentStream hoja;
	private float y;

	private ReporteEnPdf(PDDocument documento, LocalDate cierre) {
		this.documento = documento;
		this.cierre = cierre;
	}

	static byte[] deudas(List<Deuda> deudas, LocalDate cierre) {
		try (PDDocument documento = new PDDocument()) {
			documento.getDocumentInformation().setTitle("Deuda al " + FECHA.format(cierre));
			PDImageXObject firma = PDImageXObject.createFromByteArray(documento,
					new ClassPathResource("correo/firma.jpg").getContentAsByteArray(), "firma");
			ReporteEnPdf reporte = new ReporteEnPdf(documento, cierre);
			for (Deuda deuda : deudas) {
				reporte.empresa(deuda, firma);
			}
			ByteArrayOutputStream salida = new ByteArrayOutputStream();
			documento.save(salida);
			return salida.toByteArray();
		} catch (IOException error) {
			throw new IllegalStateException(error);
		}
	}

	private void empresa(Deuda deuda, PDImageXObject firma) throws IOException {
		int primera = documento.getNumberOfPages();
		abrirPagina();
		float ancho = 330;
		float alto = ancho * firma.getHeight() / firma.getWidth();
		hoja.drawImage(firma, MARGEN, y - alto, ancho, alto);
		y -= alto + 26;
		String cuit = deuda.empresa().getCuit();
		escribir(negrita, 15, Color.BLACK, MARGEN, "Detalle de deuda al " + FECHA.format(cierre));
		y -= 18;
		escribir(normal, 11, Color.BLACK, MARGEN, deuda.empresa().getNombre() + (cuit == null ? "" : ", CUIT " + cuit));
		y -= 20;
		titulos();

		for (FilaDeReporte fila : FilaDeReporte.deudas(deuda, cierre)) {
			comprobante(fila);
		}
		totales(deuda);
		hoja.close();
		numerar(primera);
	}

	private void comprobante(FilaDeReporte fila) throws IOException {
		Comprobante comprobante = fila.comprobante();
		List<String> descripcion = renglones(comprobante.getDescripcion(), ANCHOS[3] - 8);
		List<String> cobros = new ArrayList<>();
		for (Aplicado aplicado : fila.registrado().aplicados(cierre).toList()) {
			cobros.add((aplicado.acreditacion().isEsAnticipo() ? "Anticipo, " : "")
					+ ComprobanteResponse.medio(aplicado.pago(), cierre) + ", " + FECHA.format(aplicado.fecha()) + ": "
					+ pesos(aplicado.acreditacion().getMontoAplicado()));
		}
		comprobante.getRetenciones().stream().filter(retencion -> !retencion.getFecha().isAfter(cierre))
				.forEach(retencion -> cobros.add("Retención, " + FECHA.format(retencion.getFecha()) + ": "
						+ pesos(retencion.getImporte())));

		// Que el primer renglón no quede solo al final de la página.
		lugar(RENGLON * Math.min(descripcion.size() + cobros.size(), 4) + 6);
		y -= RENGLON;
		String[] datos = {fila.titulo(), FECHA.format(comprobante.getFechaEmision()),
				FECHA.format(comprobante.vencimiento()), "", pesos(comprobante.getMontoTotal()), pesos(fila.cobrado()),
				pesos(fila.retenido()), pesos(fila.saldo())};
		for (int i = 0; i < datos.length; i++) {
			celda(i, i == datos.length - 1 ? negrita : normal, i == 2 && fila.vencido() ? ROJO : Color.BLACK, datos[i]);
		}
		for (int i = 0; i < descripcion.size(); i++) {
			if (i > 0) {
				bajar();
			}
			celda(3, normal, Color.BLACK, descripcion.get(i));
			if (i == 1 && fila.vencido()) {
				celda(2, normal, ROJO, "Vencido");
			}
		}
		if (descripcion.size() == 1 && fila.vencido()) {
			bajar();
			celda(2, normal, ROJO, "Vencido");
		}
		for (String cobro : cobros) {
			for (String renglon : renglones(cobro, ANCHOS[3] - 8)) {
				bajar();
				celda(3, normal, GRIS, renglon);
			}
		}
		y -= 5;
		linea(0.5f);
	}

	private void totales(Deuda deuda) throws IOException {
		// Sin repetir los títulos, porque ya no siguen comprobantes.
		if (y - 18 - 3 * 16 < MARGEN) {
			abrirPagina();
		}
		y -= 18;
		total("Total adeudado", deuda.saldo(), negrita, Color.BLACK);
		if (deuda.vencido().signum() > 0) {
			total("De ese total, está vencido", deuda.vencido(), normal, ROJO);
		}
		if (deuda.anticipo().signum() > 0) {
			total("Anticipo a favor, sin descontar", deuda.anticipo(), normal, Color.BLACK);
		}
	}

	private void total(String nombre, BigDecimal importe, PDFont fuente, Color color) throws IOException {
		String texto = nombre + ": " + pesos(importe);
		escribir(fuente, 11, color, PDRectangle.A4.getHeight() - MARGEN - 4 - ancho(fuente, 11, texto), texto);
		y -= 16;
	}

	private void titulos() throws IOException {
		hoja.setNonStrokingColor(AZUL);
		hoja.addRect(MARGEN, y - 5, PDRectangle.A4.getHeight() - 2 * MARGEN, 17);
		hoja.fill();
		for (int i = 0; i < TITULOS.length; i++) {
			celda(i, negrita, Color.WHITE, TITULOS[i]);
		}
		y -= 6;
	}

	private void abrirPagina() throws IOException {
		if (hoja != null) {
			hoja.close();
		}
		PDPage pagina = new PDPage(new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()));
		documento.addPage(pagina);
		hoja = new PDPageContentStream(documento, pagina);
		y = PDRectangle.A4.getWidth() - MARGEN;
	}

	/** Pasa de página si no entra. */
	private void lugar(float alto) throws IOException {
		if (y - alto < MARGEN + 14) {
			abrirPagina();
			y -= 14;
			titulos();
		}
	}

	private void bajar() throws IOException {
		lugar(RENGLON);
		y -= RENGLON;
	}

	private void linea(float grosor) throws IOException {
		hoja.setStrokingColor(new Color(0xBFBFBF));
		hoja.setLineWidth(grosor);
		hoja.moveTo(MARGEN, y);
		hoja.lineTo(PDRectangle.A4.getHeight() - MARGEN, y);
		hoja.stroke();
	}

	private void celda(int columna, PDFont fuente, Color color, String texto) throws IOException {
		float x = MARGEN;
		for (int i = 0; i < columna; i++) {
			x += ANCHOS[i];
		}
		// Un número muy largo se achica en lugar de pisar la columna de al lado.
		float tamanio = Math.min(9, 9 * (ANCHOS[columna] - 8) / Math.max(1, ancho(fuente, 9, texto)));
		x += columna < PRIMER_IMPORTE ? 4 : ANCHOS[columna] - 4 - ancho(fuente, tamanio, texto);
		escribir(fuente, tamanio, color, x, texto);
	}

	private void escribir(PDFont fuente, float tamanio, Color color, float x, String texto) throws IOException {
		hoja.beginText();
		hoja.setFont(fuente, tamanio);
		hoja.setNonStrokingColor(color);
		hoja.newLineAtOffset(x, y);
		hoja.showText(legible(texto));
		hoja.endText();
	}

	private float ancho(PDFont fuente, float tamanio, String texto) throws IOException {
		return fuente.getStringWidth(legible(texto)) / 1000 * tamanio;
	}

	/** Reemplaza lo que la fuente no tiene, como los emojis, porque si no el reporte fallaría. */
	private String legible(String texto) {
		StringBuilder resultado = new StringBuilder();
		texto.replaceAll("\\s+", " ").codePoints().filter(letra -> !Character.isISOControl(letra))
				.forEach(letra -> resultado.append(letras.canEncode(Character.toString(letra)) ? Character.toString(letra) : "?"));
		return resultado.toString();
	}

	private List<String> renglones(String texto, float anchoMaximo) throws IOException {
		List<String> renglones = new ArrayList<>();
		String actual = "";
		for (String palabra : texto.strip().split("\\s+")) {
			String junto = actual.isEmpty() ? palabra : actual + " " + palabra;
			if (!actual.isEmpty() && ancho(normal, 9, junto) > anchoMaximo) {
				renglones.add(actual);
				actual = palabra;
			} else {
				actual = junto;
			}
		}
		renglones.add(actual);
		return renglones;
	}

	/** Al terminar cada empresa, porque recién ahí se sabe cuántas páginas ocupa. */
	private void numerar(int primera) throws IOException {
		int total = documento.getNumberOfPages() - primera;
		for (int i = 0; i < total; i++) {
			hoja = new PDPageContentStream(documento, documento.getPage(primera + i),
					PDPageContentStream.AppendMode.APPEND, true);
			y = MARGEN - 10;
			escribir(normal, 8, GRIS, MARGEN, "Página " + (i + 1) + " de " + total);
			hoja.close();
		}
		hoja = null;
	}

	private static String pesos(BigDecimal importe) {
		return "$ " + String.format(ARGENTINA, "%,.2f", importe);
	}
}
