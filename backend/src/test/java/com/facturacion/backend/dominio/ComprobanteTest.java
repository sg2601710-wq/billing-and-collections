package com.facturacion.backend.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ComprobanteTest {

	private static final LocalDate MARZO_31 = LocalDate.of(2026, 3, 31);
	private static final LocalDate ABRIL_2 = LocalDate.of(2026, 4, 2);
	private static final LocalDate ABRIL_5 = LocalDate.of(2026, 4, 5);

	private final Empresa empresa = new Empresa("Norte");
	private final Factura factura = new Factura();
	private final Recibo recibo = new Recibo();

	@BeforeEach
	void cargarCuit() {
		empresa.setCuit("30-71234567-1");
	}

	@Test
	void laFacturaSumaElIva() { // RN-156
		factura.cargarMonto(new BigDecimal("100000"));
		assertEquals(new BigDecimal("121000.00"), factura.getMontoTotal());
	}

	@Test
	void soloElTotalSeRedondeaConLaMitadHaciaArriba() { // RNF-08
		recibo.cargarMonto(new BigDecimal("107501.075"));
		assertEquals(new BigDecimal("107501.08"), recibo.getMontoTotal());
		factura.cargarMonto(new BigDecimal("107501.075"));
		assertEquals(new BigDecimal("107501.075"), factura.getMontoSinIva());
		assertEquals(new BigDecimal("130076.30"), factura.getMontoTotal());
	}

	@Test
	void prevaleceElTotalDeArca() { // RN-179
		completar(factura, "1", MARZO_31, "100001", "121001.20", ABRIL_2);
		assertEquals(new BigDecimal("121001.20"), factura.getMontoTotal());
		assertThrows(ReglaDeNegocioException.class,
				() -> completar(factura, "1", MARZO_31, "100000", "99999", ABRIL_2));
	}

	@Test
	void sumaDeudaDesdeQueQuedaCompleta() { // RN-098 y RF-007
		completar(factura, "1", MARZO_31, null, null, ABRIL_2);
		assertNull(factura.getFechaInicioDeuda());
		completar(factura, "1", MARZO_31, "100000", null, ABRIL_5);
		assertEquals(ABRIL_5, factura.getFechaInicioDeuda());
	}

	@Test
	void elPlazoDeLaFacturaEmpiezaAlCargarElNumero() { // RN-100
		completar(factura, "1", MARZO_31, null, null, ABRIL_2);
		completar(factura, "1", MARZO_31, "100000", null, ABRIL_5);
		assertEquals(ABRIL_2, factura.getFechaInicioPlazo());
	}

	@Test
	void elPlazoDelReciboEmpiezaAlCompletarlo() { // RN-101
		completar(recibo, "1", MARZO_31, null, null, ABRIL_2);
		assertNull(recibo.getFechaInicioPlazo());
		completar(recibo, "1", MARZO_31, null, "100000", ABRIL_5);
		assertEquals(ABRIL_5, recibo.getFechaInicioPlazo());
	}

	@Test
	void corregirElNumeroConservaElVencimiento() { // RF-007
		completar(factura, "6261", MARZO_31, "100000", null, ABRIL_2);
		completar(factura, "6262", MARZO_31, "100000", null, ABRIL_5);
		assertEquals(ABRIL_2, factura.getFechaInicioPlazo());
		assertEquals(ABRIL_2, factura.getFechaInicioDeuda());
	}

	@Test
	void corregirLaEmisionDespuesDeCompletarCambiaLaDeuda() { // RF-007
		completar(factura, "1", ABRIL_2, "100000", null, ABRIL_2);
		completar(factura, "1", MARZO_31, "100000", null, ABRIL_5);
		assertEquals(MARZO_31, factura.getFechaInicioDeuda());
		assertEquals(MARZO_31, factura.getFechaInicioPlazo());
	}

	@Test
	void quitarLaDescripcionConservaLaDeudaYElVencimiento() { // RF-007
		completar(factura, "1", MARZO_31, "100000", null, ABRIL_2);
		factura.modificar(empresa, "1", MARZO_31, " ", new BigDecimal("100000"), null, ABRIL_5);
		assertFalse(factura.datosFaltantes(empresa).isEmpty());
		assertEquals(ABRIL_2, factura.getFechaInicioDeuda());
		assertEquals(ABRIL_2, factura.getFechaInicioPlazo());
	}

	@Test
	void cargarElCuitQueFaltabaCompletaElComprobante() { // RF-006
		empresa.setCuit(null);
		completar(factura, "1", MARZO_31, "100000", null, ABRIL_2);
		assertNull(factura.getFechaInicioDeuda());
		assertTrue(factura.completarCuit("30-71234567-1", ABRIL_5));
		assertEquals(ABRIL_5, factura.getFechaInicioDeuda());
		assertEquals(ABRIL_2, factura.getFechaInicioPlazo());
	}

	private void completar(Comprobante comprobante, String nro, LocalDate emision, String sinIva, String total,
			LocalDate hoy) {
		comprobante.modificar(empresa, nro, emision, "Limpieza", sinIva == null ? null : new BigDecimal(sinIva),
				total == null ? null : new BigDecimal(total), hoy);
	}
}
