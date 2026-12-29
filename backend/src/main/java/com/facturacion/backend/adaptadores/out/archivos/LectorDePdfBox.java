package com.facturacion.backend.adaptadores.out.archivos;

import com.facturacion.backend.puertos.out.LectorDePdf;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

@Slf4j
@Component
class LectorDePdfBox implements LectorDePdf {

	@Override
	public String leer(byte[] contenido) {
		try (PDDocument documento = Loader.loadPDF(contenido)) {
			PDFTextStripper lector = new PDFTextStripper();
			// En el orden en que se ve, para que cada número quede junto a su etiqueta.
			lector.setSortByPosition(true);
			// ARCA repite la factura en el duplicado y el triplicado.
			lector.setEndPage(1);
			return lector.getText(documento);
		} catch (IOException error) {
			log.warn("No se pudo leer el texto de un PDF", error);
			return "";
		}
	}
}
