package com.facturacion.backend.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ComprobanteTest {

	private static final LocalDate MARZO_31 = LocalDate.of(2026, 3, 31);
	private static final LocalDate ABRIL_2 = LocalDate.of(2026, 4, 2);
	private static final LocalDate ABRIL_5 = LocalDate.of(2026, 4, 5);

	private static final LocalDateTime AHORA = ABRIL_5.atTime(10, 0);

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

	@Test
	void elPagoParcialDejaPendienteElResto() { // RN-016, RN-017 y RN-063
		completar(recibo, "1", MARZO_31, null, "100000", ABRIL_2);
		List<Acreditacion> cobros = List.of(cobro(recibo, "60000"));
		assertEquals(new BigDecimal("40000.00"), recibo.saldo(cobros, ABRIL_5));
		assertEquals(Optional.of(EstadoComprobante.PENDIENTE), recibo.estado(cobros, ABRIL_5));
	}

	@Test
	void quedaPagadoAlCubrirElTotal() { // RN-018 y RN-019
		completar(recibo, "1", MARZO_31, null, "100000", ABRIL_2);
		List<Acreditacion> cobros = List.of(cobro(recibo, "60000"), cobro(recibo, "40000"));
		assertEquals(0, recibo.saldo(cobros, ABRIL_5).signum());
		assertEquals(Optional.of(EstadoComprobante.PAGADO), recibo.estado(cobros, LocalDate.of(2027, 1, 1)));
	}

	@Test
	void laRetencionYLaDiferenciaAceptadaReducenElSaldo() { // RN-052 y RF-024
		completar(recibo, "1", MARZO_31, null, "100000", ABRIL_2);
		recibo.getRetenciones().add(new Retencion(null, new BigDecimal("3000"), ABRIL_2));
		recibo.setDiferenciaAceptada(new BigDecimal("5"));
		assertEquals(0, recibo.saldo(List.of(cobro(recibo, "96995")), ABRIL_5).signum());
	}

	@Test
	void venceDespuesDeLosTreintaDias() { // RN-064 y RN-100: del 5 de abril al 5 de mayo
		assertEquals(Optional.empty(), factura.estado(List.of(), ABRIL_5));
		completar(factura, "1", MARZO_31, "100000", null, ABRIL_5);
		List<Acreditacion> cobros = List.of(cobro(factura, "50000"));
		assertEquals(Optional.of(EstadoComprobante.PENDIENTE), factura.estado(cobros, LocalDate.of(2026, 5, 5)));
		assertEquals(Optional.of(EstadoComprobante.VENCIDO), factura.estado(cobros, LocalDate.of(2026, 5, 6)));
	}

	@Test
	void noSeCobraMasQueElSaldoNiUnIncompleto() { // RF-007 y RN-016
		completar(recibo, "1", MARZO_31, null, null, ABRIL_2);
		assertThrows(ReglaDeNegocioException.class,
				() -> recibo.verificarCobro(empresa, new BigDecimal("1"), List.of(), ABRIL_5));
		completar(recibo, "1", MARZO_31, null, "100000", ABRIL_2);
		List<Acreditacion> cobros = List.of(cobro(recibo, "60000"));
		recibo.verificarCobro(empresa, new BigDecimal("40000"), cobros, ABRIL_5);
		assertThrows(ReglaDeNegocioException.class,
				() -> recibo.verificarCobro(empresa, new BigDecimal("40000.01"), cobros, ABRIL_5));
	}

	@Test
	void conPagosConservaLaDescripcion() { // RF-007 y RN-090
		completar(recibo, "1", MARZO_31, null, "120000", ABRIL_2);
		List<Acreditacion> cobros = List.of(cobro(recibo, "60000"));
		completar(recibo, "1", MARZO_31, null, "100000", ABRIL_5);
		recibo.verificarCorreccion(cobros);
		assertEquals(new BigDecimal("40000.00"), recibo.saldo(cobros, ABRIL_5));
		recibo.modificar(empresa, "1", MARZO_31, " ", null, new BigDecimal("100000"), ABRIL_5);
		recibo.verificarCorreccion(List.of());
		assertThrows(ReglaDeNegocioException.class, () -> recibo.verificarCorreccion(cobros));
	}

	@Test
	void laDeudaEmpiezaElDiaEnQueSeCompleta() { // RF-007
		completar(factura, "1", MARZO_31, "100000", null, ABRIL_2);
		assertEquals(Optional.empty(), factura.estado(List.of(), MARZO_31));
		assertEquals(Optional.of(EstadoComprobante.PENDIENTE), factura.estado(List.of(), ABRIL_2));
	}

	@Test
	void unCobroAnteriorAdelantaLaDeuda() { // RF-008
		completar(recibo, "1", MARZO_31, null, "100000", ABRIL_2);
		List<Acreditacion> cobros = List.of(cobro(recibo, "40000"));
		assertEquals(Optional.of(EstadoComprobante.PENDIENTE), recibo.estado(cobros, MARZO_31));
		assertEquals(new BigDecimal("60000.00"), recibo.saldo(cobros, MARZO_31));
	}

	@Test
	void laRetencionCuentaDesdeSuFecha() { // RN-139
		completar(recibo, "1", MARZO_31, null, "100000", MARZO_31);
		recibo.getRetenciones().add(new Retencion(null, new BigDecimal("3000"), ABRIL_2));
		assertEquals(new BigDecimal("100000.00"), recibo.saldo(List.of(), MARZO_31));
		assertEquals(new BigDecimal("97000.00"), recibo.saldo(List.of(), ABRIL_2));
	}

	@Test
	void laTransferenciaMasLaRetencionPaganLaFactura() { // RN-052: $97.000 + $3.000
		completar(recibo, "1", MARZO_31, null, "100000", MARZO_31);
		List<Acreditacion> cobros = List.of(cobro(recibo, "97000"));
		recibo.agregarRetencion(new Retencion(" ", new BigDecimal("3000"), ABRIL_2), cobros, ABRIL_2, false);
		assertEquals(Optional.of(EstadoComprobante.PAGADO), recibo.estado(cobros, ABRIL_2));
		assertNull(recibo.getRetenciones().getFirst().getNroCertificado());
	}

	@Test
	void elExcedenteDeLaRetencionCubreUnAumentoDelTotal() { // RF-023: $15.000 sobre $10.000 pendientes
		completar(recibo, "1", MARZO_31, null, "10000", MARZO_31);
		Retencion retencion = new Retencion("A1", new BigDecimal("15000"), ABRIL_2);
		assertTrue(assertThrows(ReglaDeNegocioException.class,
				() -> recibo.agregarRetencion(retencion, List.of(), ABRIL_2, false)).isConfirmable());
		recibo.agregarRetencion(retencion, List.of(), ABRIL_2, true);
		assertEquals(new BigDecimal("5000.00"), recibo.excedenteDeRetenciones(List.of(), ABRIL_2));
		completar(recibo, "1", MARZO_31, null, "13000", ABRIL_5);
		assertEquals(0, recibo.saldo(List.of(), ABRIL_5).signum());
		assertEquals(new BigDecimal("2000.00"), recibo.excedenteDeRetenciones(List.of(), ABRIL_5));
	}

	@Test
	void avisaSiLaRetencionPareceRepetida() { // RF-023
		completar(recibo, "1", MARZO_31, null, "100000", MARZO_31);
		recibo.agregarRetencion(retencion("A1", "100"), List.of(), ABRIL_2, false);
		recibo.agregarRetencion(retencion(null, "100"), List.of(), ABRIL_2, false);
		assertThrows(ReglaDeNegocioException.class,
				() -> recibo.agregarRetencion(retencion("a1", "200"), List.of(), ABRIL_2, false));
		assertThrows(ReglaDeNegocioException.class,
				() -> recibo.agregarRetencion(retencion(null, "100.00"), List.of(), ABRIL_2, false));
		recibo.agregarRetencion(retencion(null, "101"), List.of(), ABRIL_2, false);
		recibo.corregirRetencion(0, "A1", new BigDecimal("150"), List.of(), ABRIL_5, false);
		assertEquals(ABRIL_2, recibo.getRetenciones().getFirst().getFecha());
	}

	@Test
	void aceptaUnFaltanteDeHastaCincoPesos() { // RF-024
		completar(recibo, "1", MARZO_31, null, "100000", MARZO_31);
		assertThrows(ReglaDeNegocioException.class,
				() -> recibo.aceptarDiferencia(List.of(cobro(recibo, "99994.99")), ABRIL_5));
		List<Acreditacion> cobros = List.of(cobro(recibo, "99995"));
		assertEquals(new BigDecimal("5.00"), recibo.saldo(cobros, ABRIL_5));
		recibo.aceptarDiferencia(cobros, ABRIL_5);
		assertEquals(0, recibo.saldo(cobros, ABRIL_5).signum());
		assertEquals(new BigDecimal("100000.00"), recibo.saldo(List.of(), ABRIL_5));
		recibo.quitarDiferencia();
		assertEquals(new BigDecimal("5.00"), recibo.saldo(cobros, ABRIL_5));
	}

	@Test
	void bajarElTotalDejaUnExcedente() { // RN-091: $110.000 pagados y total de $100.000
		completar(recibo, "1", MARZO_31, null, "100000", MARZO_31);
		List<Acreditacion> cobros = List.of(cobro(recibo, "110000"));
		assertEquals(new BigDecimal("10000.00"), recibo.excedenteDeCobros(cobros));
		assertEquals(Optional.of(EstadoComprobante.PAGADO), recibo.estado(cobros, ABRIL_5));
	}

	@Test
	void laDiferenciaDeLaFacturaEsNeta() { // RN-159: $20.000 netos son $24.200 con IVA
		completar(factura, "1", MARZO_31, "100000", null, MARZO_31);
		BigDecimal diferencia = factura.diferenciaCon(new BigDecimal("120000"));
		assertEquals(new BigDecimal("20000"), diferencia);
		assertEquals(new BigDecimal("24200.00"), Factura.conIva(diferencia));
		completar(factura, "1", MARZO_31, "115000", null, ABRIL_2);
		assertEquals(new BigDecimal("5000"), factura.diferenciaCon(new BigDecimal("120000")));
	}

	@Test
	void elRedondeoDelReciboNoEsUnaDiferencia() { // RN-163 y RNF-08
		completar(recibo, "1", MARZO_31, null, "107501.08", MARZO_31);
		assertEquals(0, recibo.diferenciaCon(new BigDecimal("107501.075")).signum());
		assertEquals(new BigDecimal("2498.92"), recibo.diferenciaCon(new BigDecimal("110000")));
	}

	private static Retencion retencion(String nro, String importe) {
		return new Retencion(nro, new BigDecimal(importe), ABRIL_2);
	}

	private static Acreditacion cobro(Comprobante comprobante, String importe) {
		return new Acreditacion(comprobante, new BigDecimal(importe), ABRIL_5);
	}

	private void completar(Comprobante comprobante, String nro, LocalDate emision, String sinIva, String total,
			LocalDate hoy) {
		comprobante.modificar(empresa, nro, emision, "Limpieza", sinIva == null ? null : new BigDecimal(sinIva),
				total == null ? null : new BigDecimal(total), hoy);
	}

	@Test
	void quedaPendienteHastaResolverCadaDireccionQueFallo() { // RN-125 a RN-129
		prepararEnvio("a@ejemplo.com", "b@ejemplo.com");
		assertEquals(List.of("a@ejemplo.com", "b@ejemplo.com"), factura.destinatariosPropuestos(empresa));
		enviar("a@ejemplo.com", null);
		enviar("b@ejemplo.com", "Rechazada");
		assertFalse(factura.estaEnviado());
		assertEquals(List.of("b@ejemplo.com"), factura.destinatariosPropuestos(empresa));

		enviar("a@ejemplo.com", null);
		assertFalse(factura.estaEnviado());

		assertFalse(factura.corregirCorreo("a@ejemplo.com", "otra@ejemplo.com"));
		assertTrue(factura.corregirCorreo("b@ejemplo.com", "c@ejemplo.com"));
		empresa.setEmails(List.of("a@ejemplo.com", "c@ejemplo.com"));
		assertEquals(List.of("c@ejemplo.com"), factura.destinatariosPropuestos(empresa));
		enviar("c@ejemplo.com", null);
		assertTrue(factura.estaEnviado());
		assertThrows(ReglaDeNegocioException.class, () -> factura.verificarEnvio(empresa, List.of("a@ejemplo.com")));
	}

	@Test
	void reemplazarElPdfOCambiarDeEmpresaLoDejaPendiente() { // RF-013
		prepararEnvio("a@ejemplo.com");
		enviar("a@ejemplo.com", null);
		factura.adjuntarPdf("corregida.pdf", AHORA);
		assertFalse(factura.estaEnviado());
		assertEquals(List.of("a@ejemplo.com"), factura.destinatariosPropuestos(empresa));

		enviar("a@ejemplo.com", null);
		assertTrue(factura.estaEnviado());
		factura.reabrirEnvio(AHORA);
		assertFalse(factura.estaEnviado());
		assertEquals(2, factura.getEnviosPDF().stream().filter(EnvioPDF::isFueEnviado).count());
	}

	@Test
	void laMarcaExternaSePuedeQuitar() { // RN-143 y RF-013
		factura.marcarEnvioExterno(null, AHORA);
		assertTrue(factura.estaEnviado());
		factura.quitarEnvioExterno(null);
		assertFalse(factura.estaEnviado());

		prepararEnvio("a@ejemplo.com");
		enviar("a@ejemplo.com", "Rechazada");
		assertThrows(ReglaDeNegocioException.class, () -> factura.marcarEnvioExterno(null, AHORA));
		factura.marcarEnvioExterno("a@ejemplo.com", AHORA);
		assertTrue(factura.estaEnviado());
		factura.quitarEnvioExterno("a@ejemplo.com");
		assertEquals(List.of("a@ejemplo.com"), List.copyOf(factura.correosFallidos().keySet()));
	}

	private void prepararEnvio(String... correos) {
		empresa.setEmails(List.of(correos));
		factura.adjuntarPdf("factura.pdf", AHORA);
	}

	private void enviar(String correo, String motivoFallo) {
		factura.registrarEnvio(factura.pdfActual().orElseThrow(), correo, motivoFallo, AHORA);
	}
}
