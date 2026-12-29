package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.Retencion;
import com.facturacion.backend.dominio.Transferencia;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Aplicado;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Deuda;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import org.dhatim.fastexcel.BorderStyle;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;

/**
 * Con el aspecto de las planillas que usaba la persona usuaria. Los totales van calculados y no como fórmulas, porque
 * Excel no las calcula en la vista protegida con que abre los archivos descargados.
 */
final class ReporteEnExcel {

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MM/yyyy");
	private static final String PESOS = "\"$\" #,##0.00";
	private static final String AZUL = "1F4E78";
	private static final String CELESTE = "D9E9F5";
	private static final String ROJO = "C00000";

	private ReporteEnExcel() {
	}

	/** Todos los completos entre esas fechas, con los cobros al día de hoy (RF-033). */
	static byte[] comprobantes(List<Registrado> registrados) {
		return crear(libro -> {
			Worksheet hoja = hoja(libro, "Facturas y recibos", 0, "TIPO", 10, "NÚMERO", 12, "FECHA", 12, "PERÍODO", 11,
					"EMPRESA", 34, "CUIT", 16, "DESCRIPCIÓN", 50, "NETO", 17, "IVA", 17, "TOTAL", 17, "COBRADO", 17,
					"RETENCIONES", 17, "DIF. ACEPTADA", 17, "SALDO", 17, "ESTADO", 12);
			BigDecimal[] sumas = new BigDecimal[7];
			int fila = 1;
			for (Registrado registrado : registrados) {
				FilaDeReporte datos = FilaDeReporte.de(registrado, LocalDate.now());
				Comprobante comprobante = datos.comprobante();
				texto(hoja, fila, 0, datos.neto() == null ? "Recibo" : "Factura");
				texto(hoja, fila, 1, comprobante.getNro());
				fecha(hoja, fila, 2, comprobante.getFechaEmision());
				texto(hoja, fila, 3, comprobante.getPeriodo() == null ? null : MES.format(comprobante.getPeriodo()));
				texto(hoja, fila, 4, comprobante.getNombreEmpresa());
				texto(hoja, fila, 5, comprobante.getCuitEmpresa());
				texto(hoja, fila, 6, comprobante.getDescripcion());
				hoja.style(fila, 6).wrapText(true).set();
				BigDecimal[] importes = {datos.neto(), datos.iva(), comprobante.getMontoTotal(), datos.cobrado(),
						datos.retenido(), comprobante.getDiferenciaAceptada(), datos.saldo()};
				for (int i = 0; i < importes.length; i++) {
					importe(hoja, fila, 7 + i, importes[i]);
					sumas[i] = sumar(sumas[i], importes[i]);
				}
				texto(hoja, fila, 14, switch (datos.estado()) {
					case PAGADO -> "Pagado";
					case VENCIDO -> "Vencido";
					case PENDIENTE -> "Pendiente";
				});
				if (datos.vencido()) {
					hoja.style(fila, 14).fontColor(ROJO).set();
				}
				fila++;
			}
			texto(hoja, fila, 0, "TOTAL");
			for (int i = 0; i < sumas.length; i++) {
				importe(hoja, fila, 7 + i, sumas[i]);
			}
			hoja.range(fila, 0, fila, 14).style().bold().fillColor(CELESTE).set();
			bordes(hoja, fila, 14);
		});
	}

	static byte[] deudas(List<Deuda> deudas, LocalDate cierre) {
		return crear(libro -> {
			resumen(libro, deudas, cierre);
			Set<String> usados = new HashSet<>(Set.of("RESUMEN"));
			deudas.forEach(deuda -> cuenta(libro, nombreDeHoja(deuda.empresa().getNombre(), usados), deuda, cierre));
		});
	}

	/** Excel rechaza el archivo si un nombre es largo, tiene esos signos o se repite, aunque cambien las mayúsculas. */
	private static String nombreDeHoja(String empresa, Set<String> usados) {
		String limpio = empresa.replaceAll("[\\p{Cntrl}/\\\\?*:'\\[\\]]", " ").strip();
		String nombre = limpio.substring(0, Math.min(limpio.length(), 31));
		for (int i = 2; nombre.isEmpty() || !usados.add(nombre.toUpperCase(Locale.ROOT)); i++) {
			nombre = (limpio.substring(0, Math.min(limpio.length(), 25)) + " (" + i + ")").strip();
		}
		return nombre;
	}

	private static void resumen(Workbook libro, List<Deuda> deudas, LocalDate cierre) {
		Worksheet hoja = hoja(libro, "Resumen", 1, "EMPRESA", 40, "CUIT", 16, "COMPROBANTES", 17, "DEUDA", 19, "VENCIDO",
				19, "ANTICIPO A FAVOR", 21);
		titulo(hoja, "DEUDA DE LAS EMPRESAS AL " + FECHA.format(cierre), 5);
		int fila = 2;
		int cantidad = 0;
		BigDecimal deuda = BigDecimal.ZERO;
		BigDecimal vencido = BigDecimal.ZERO;
		BigDecimal anticipo = BigDecimal.ZERO;
		for (Deuda empresa : deudas) {
			int suyos = FilaDeReporte.deudas(empresa, cierre).size();
			renglonDelResumen(hoja, fila++, empresa.empresa().getNombre(), empresa.empresa().getCuit(), suyos,
					empresa.saldo(), empresa.vencido(), empresa.anticipo());
			cantidad += suyos;
			deuda = deuda.add(empresa.saldo());
			vencido = vencido.add(empresa.vencido());
			anticipo = anticipo.add(empresa.anticipo());
		}
		renglonDelResumen(hoja, fila, "TOTAL", null, cantidad, deuda, vencido, anticipo);
		hoja.range(fila, 0, fila, 5).style().bold().fillColor(CELESTE).set();
		texto(hoja, fila + 2, 0, "El anticipo a favor no está descontado de la deuda.");
		bordes(hoja, fila, 5);
	}

	private static void renglonDelResumen(Worksheet hoja, int fila, String nombre, String cuit, int cantidad,
			BigDecimal deuda, BigDecimal vencido, BigDecimal anticipo) {
		texto(hoja, fila, 0, nombre);
		texto(hoja, fila, 1, cuit);
		hoja.value(fila, 2, cantidad);
		importe(hoja, fila, 3, deuda);
		importe(hoja, fila, 4, vencido);
		importe(hoja, fila, 5, anticipo);
	}

	/** La cuenta corriente: cada comprobante, debajo lo que se cobró de él, y el saldo acumulado. */
	private static void cuenta(Workbook libro, String nombre, Deuda deuda, LocalDate cierre) {
		Worksheet hoja = hoja(libro, nombre, 1, "FECHA", 12, "COMPROBANTE", 24, "DEBE", 17, "IVA", 17,
				"N° TRANSACCIÓN", 18, "HABER", 17, "RETENCIONES", 17, "SALDO", 18, "VENCIMIENTO", 15, "DESCRIPCIÓN", 60);
		String cuit = deuda.empresa().getCuit();
		titulo(hoja, deuda.empresa().getNombre() + (cuit == null ? "" : ", CUIT " + cuit) + ". Deuda al "
				+ FECHA.format(cierre), 9);
		int fila = 2;
		BigDecimal saldo = BigDecimal.ZERO;
		for (FilaDeReporte datos : FilaDeReporte.deudas(deuda, cierre)) {
			Comprobante comprobante = datos.comprobante();
			saldo = saldo.add(comprobante.getMontoTotal());
			fecha(hoja, fila, 0, comprobante.getFechaEmision());
			texto(hoja, fila, 1, datos.titulo());
			importe(hoja, fila, 2, datos.neto() == null ? comprobante.getMontoTotal() : datos.neto());
			importe(hoja, fila, 3, datos.iva());
			importe(hoja, fila, 7, saldo);
			fecha(hoja, fila, 8, comprobante.vencimiento());
			if (datos.vencido()) {
				hoja.style(fila, 8).fontColor(ROJO).bold().format("dd/mm/yyyy").set();
			}
			texto(hoja, fila, 9, comprobante.getDescripcion());
			hoja.style(fila, 9).wrapText(true).set();
			fila++;
			for (Aplicado aplicado : datos.registrado().aplicados(cierre).toList()) {
				saldo = saldo.subtract(aplicado.acreditacion().getMontoAplicado());
				fecha(hoja, fila, 0, aplicado.fecha());
				texto(hoja, fila, 1, (aplicado.acreditacion().isEsAnticipo() ? "Anticipo, " : "") + medio(aplicado.pago()));
				texto(hoja, fila, 4, numero(aplicado.pago()));
				importe(hoja, fila, 5, aplicado.acreditacion().getMontoAplicado());
				importe(hoja, fila, 7, saldo);
				fila++;
			}
			for (Retencion retencion : comprobante.getRetenciones()) {
				if (!retencion.getFecha().isAfter(cierre)) {
					saldo = saldo.subtract(retencion.getImporte());
					fecha(hoja, fila, 0, retencion.getFecha());
					texto(hoja, fila, 1, "Retención");
					texto(hoja, fila, 4, retencion.getNroCertificado());
					importe(hoja, fila, 6, retencion.getImporte());
					importe(hoja, fila, 7, saldo);
					fila++;
				}
			}
		}
		texto(hoja, fila, 0, "TOTAL");
		importe(hoja, fila, 7, saldo);
		hoja.range(fila, 0, fila, 9).style().bold().fillColor(CELESTE).set();
		if (deuda.anticipo().signum() > 0) {
			texto(hoja, fila + 2, 0, "Tiene un anticipo a favor, sin descontar, de:");
			importe(hoja, fila + 2, 5, deuda.anticipo());
		}
		bordes(hoja, fila, 9);
	}

	private static String medio(Pago pago) {
		return switch (pago) {
			case Transferencia transferencia -> "Transferencia";
			case Cheque cheque -> "Cheque";
			default -> "Efectivo";
		};
	}

	private static String numero(Pago pago) {
		return switch (pago) {
			case Transferencia transferencia -> transferencia.getNroOperacion();
			case Cheque cheque -> cheque.getNroCheque();
			default -> null;
		};
	}

	private static byte[] crear(Consumer<Workbook> contenido) {
		ByteArrayOutputStream salida = new ByteArrayOutputStream();
		try (Workbook libro = new Workbook(salida, "Sistema de Facturación", "1.0")) {
			contenido.accept(libro);
		} catch (IOException error) {
			throw new IllegalStateException(error);
		}
		return salida.toByteArray();
	}

	/** @param columnas el título de cada una y su ancho */
	private static Worksheet hoja(Workbook libro, String nombre, int filaDeTitulos, Object... columnas) {
		Worksheet hoja = libro.newWorksheet(nombre);
		int cantidad = columnas.length / 2;
		for (int i = 0; i < cantidad; i++) {
			hoja.value(filaDeTitulos, i, (String) columnas[2 * i]);
			hoja.width(i, (Integer) columnas[2 * i + 1]);
		}
		hoja.range(filaDeTitulos, 0, filaDeTitulos, cantidad - 1).style().bold().fontColor("FFFFFF").fillColor(AZUL)
				.horizontalAlignment("center").set();
		hoja.freezePane(0, filaDeTitulos + 1);
		hoja.repeatRows(filaDeTitulos);
		// Para que al imprimir entren todas las columnas.
		hoja.pageOrientation("landscape");
		hoja.fitToWidth((short) 1);
		hoja.fitToHeight((short) 0);
		return hoja;
	}

	private static void titulo(Worksheet hoja, String texto, int ultimaColumna) {
		hoja.value(0, 0, texto);
		hoja.range(0, 0, 0, ultimaColumna).merge();
		hoja.rowHeight(0, 22);
		hoja.style(0, 0).verticalAlignment("center").bold().fontSize(13).horizontalAlignment("center").set();
	}

	private static void bordes(Worksheet hoja, int ultimaFila, int ultimaColumna) {
		hoja.range(0, 0, ultimaFila, ultimaColumna).style().borderStyle(BorderStyle.THIN).set();
	}

	private static void texto(Worksheet hoja, int fila, int columna, String texto) {
		if (texto != null) {
			// Excel no admite caracteres de control.
			hoja.value(fila, columna, texto.replaceAll("[\\p{Cntrl}&&[^\n\t]]", ""));
		}
	}

	private static void importe(Worksheet hoja, int fila, int columna, BigDecimal importe) {
		if (importe != null) {
			hoja.value(fila, columna, importe);
			hoja.style(fila, columna).format(PESOS).set();
		}
	}

	private static void fecha(Worksheet hoja, int fila, int columna, LocalDate fecha) {
		hoja.value(fila, columna, fecha);
		hoja.style(fila, columna).format("dd/mm/yyyy").set();
	}

	private static BigDecimal sumar(BigDecimal suma, BigDecimal importe) {
		BigDecimal anterior = suma == null ? BigDecimal.ZERO : suma;
		return importe == null ? anterior : anterior.add(importe);
	}
}
