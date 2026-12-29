package com.facturacion.backend.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.facturacion.backend.aplicacion.TextoDeComprobante.Identificado;
import com.facturacion.backend.dominio.TipoComprobante;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TextoDeComprobanteTest {

	@Test
	void reconoceLosDeArca() {
		assertEquals(factura("6261"), TextoDeComprobante.identificar(
				"ORIGINAL\nA FACTURA\nCOD. 01\nPunto de Venta: 00003 Comp. Nro: 00006261\nFecha de Emisión: 01/12/2026"));
		assertEquals(factura("6261"), TextoDeComprobante.identificar(
				"FACTURA\nPunto de Venta: Comp. Nro:\n00003 00006261\nCOD. 011"));
		assertEquals(recibo("45"), TextoDeComprobante.identificar(
				"C COD. 015 RECIBO Punto de Venta: 00001 Comp. Nro: 00000045 Factura 6261"));
		assertEquals(Optional.empty(), TextoDeComprobante.identificar(
				"NOTA DE CRÉDITO COD. 03 Punto de Venta: 00003 Comp. Nro: 00006261 Factura A 00003-00000012"));
	}

	@Test
	void reconoceLosHechosAMano() {
		assertEquals(recibo("45"), TextoDeComprobante.identificar("Recibo N° 0045\nFecha 01/12/2026\nCUIT 30-71234567-1"));
		assertEquals(recibo("45"), TextoDeComprobante.identificar("RECIBO Nº 0001-00000045"));
		assertEquals(factura("6261"), TextoDeComprobante.identificar("Factura A 0003-00006261 Total 121.000,00"));
	}

	@Test
	void anteLaDudaNoReconoce() {
		assertEquals(Optional.empty(), TextoDeComprobante.identificar("Recibo N° 45 por el pago de la Factura N° 6261"));
		assertEquals(Optional.empty(), TextoDeComprobante.identificar("Recibo 01/12/2026"));
		assertEquals(Optional.empty(), TextoDeComprobante.identificar("Recibo 30-71234567-1"));
		assertEquals(Optional.empty(), TextoDeComprobante.identificar("Recibo 1.500,00"));
		assertEquals(Optional.empty(), TextoDeComprobante.identificar(""));
	}

	@Test
	void buscaElCuitConOSinGuiones() {
		assertTrue(TextoDeComprobante.contieneCuit("CUIT: 30712345671", "30-71234567-1"));
		assertTrue(TextoDeComprobante.contieneCuit("CUIT 30-71234567-1", "30-71234567-1"));
		assertFalse(TextoDeComprobante.contieneCuit("CUIT 30-71234567-2", "30-71234567-1"));
	}

	private static Optional<Identificado> factura(String nro) {
		return Optional.of(new Identificado(TipoComprobante.FACTURA, nro));
	}

	private static Optional<Identificado> recibo(String nro) {
		return Optional.of(new Identificado(TipoComprobante.RECIBO, nro));
	}
}
