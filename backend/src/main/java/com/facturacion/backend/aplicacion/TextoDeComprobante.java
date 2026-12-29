package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.TipoComprobante;
import java.text.Normalizer;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reconoce de qué comprobante es un PDF por su texto. Ante la duda no reconoce nada, para no asociarlo mal. */
final class TextoDeComprobante {

	/** @param nro sin ceros a la izquierda ni punto de venta */
	record Identificado(TipoComprobante tipo, String nro) {
	}

	/** En los PDF de ARCA. Según cómo se lea, los dos números pueden quedar después de las dos etiquetas. */
	private static final Pattern NUMERO_DE_ARCA = Pattern.compile(
			"PUNTO DE VENTA ?: ?COMP\\. ?NRO\\.? ?: ?\\d{4,5} (?<junto>\\d{8})\\b|COMP\\. ?NRO\\.? ?: ?(?<solo>\\d{1,8})\\b");
	private static final Pattern CODIGO_DE_ARCA = Pattern.compile("\\bCOD\\. ?(\\d{1,3})\\b");
	private static final Set<Integer> FACTURAS = Set.of(1, 6, 11, 19, 51, 201, 206, 211);
	private static final Set<Integer> RECIBOS = Set.of(4, 9, 15, 54);

	/** Por ejemplo, «Recibo N° 45» o «Factura A 0001-00006261». No confunde fechas, CUIT ni importes. */
	private static final Pattern TITULO = Pattern.compile("\\b(FACTURA|RECIBO)\\b(?: [ABCEMX]\\b)? ?:? ?"
			+ "(?:N ?[°º]|NRO\\b\\.?|NUMERO\\b)? ?:? ?(?:\\d{1,5} ?- ?)?(\\d{1,8})(?![\\d]|[-/.,]\\d)");
	private static final Pattern NOTA = Pattern.compile("\\bNOTA DE (CREDITO|DEBITO)\\b");

	private TextoDeComprobante() {
	}

	static Optional<Identificado> identificar(String texto) {
		String limpio = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
				.toUpperCase(Locale.ROOT).replaceAll("[\\s\\u00a0]+", " ");
		Set<Identificado> encontrados = new HashSet<>();
		Matcher deArca = NUMERO_DE_ARCA.matcher(limpio);
		if (deArca.find()) {
			String numero = deArca.group("junto") == null ? deArca.group("solo") : deArca.group("junto");
			tipoDeArca(limpio).ifPresent(tipo -> agregar(encontrados, tipo, numero));
		} else if (!NOTA.matcher(limpio).find()) {
			TITULO.matcher(limpio).results()
					.forEach(titulo -> agregar(encontrados, TipoComprobante.valueOf(titulo.group(1)), titulo.group(2)));
		}
		// Un recibo que nombra a la factura que cobra puede ser de cualquiera de los dos.
		return encontrados.size() == 1 ? Optional.of(encontrados.iterator().next()) : Optional.empty();
	}

	/** El código también distingue las notas de crédito y de débito, que no se cargan en el sistema. */
	private static Optional<TipoComprobante> tipoDeArca(String texto) {
		Matcher codigo = CODIGO_DE_ARCA.matcher(texto);
		if (!codigo.find()) {
			return Optional.empty();
		}
		int numero = Integer.parseInt(codigo.group(1));
		return FACTURAS.contains(numero) ? Optional.of(TipoComprobante.FACTURA)
				: RECIBOS.contains(numero) ? Optional.of(TipoComprobante.RECIBO) : Optional.empty();
	}

	private static void agregar(Set<Identificado> encontrados, TipoComprobante tipo, String numero) {
		String nro = numero.replaceFirst("^0+", "");
		if (!nro.isEmpty()) {
			encontrados.add(new Identificado(tipo, nro));
		}
	}

	/** Con o sin guiones. */
	static boolean contieneCuit(String texto, String cuit) {
		return texto.replaceAll("(?<=\\d)[- ](?=\\d)", "").contains(cuit.replaceAll("\\D", ""));
	}
}
