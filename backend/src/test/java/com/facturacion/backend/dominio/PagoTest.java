package com.facturacion.backend.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PagoTest {

	private static final LocalDate MARZO_31 = LocalDate.of(2026, 3, 31);

	@Test
	void admiteDistribuirTodoElMonto() {
		assertEquals(2, efectivo("100.00", "10.00", "60.00", "30.00").getAcreditaciones().size());
	}

	@Test
	void rechazaAplicarYDescartarMasDeLoRecibido() {
		assertThrows(IllegalArgumentException.class, () -> efectivo("100.00", "10.01", "60.00", "30.00"));
	}

	@Test
	void elEfectivoSinAplicarQuedaDisponible() { // RN-025 y RF-022
		Efectivo cobro = recibir("120000", "100000", MARZO_31);
		assertEquals(new BigDecimal("120000"), cobro.getMonto());
		assertEquals(1, cobro.getAcreditaciones().size());
	}

	@Test
	void rechazaUnEfectivoMalCargado() { // RF-022
		assertThrows(ReglaDeNegocioException.class, () -> recibir("99999.99", "100000", MARZO_31));
		assertThrows(ReglaDeNegocioException.class, () -> recibir("0", "0", MARZO_31));
		assertThrows(ReglaDeNegocioException.class, () -> recibir("100.001", "100", MARZO_31));
		assertThrows(ReglaDeNegocioException.class, () -> recibir("100", "100", MARZO_31.plusDays(1)));
	}

	@Test
	void bloqueaLaTransferenciaRepetidaSalvoQueEsteCancelada() { // RF-016
		Transferencia primera = transferencia("123", "Macro", "150000");
		assertTrue(transferencia(" 123 ", "MACRO", "10").seRepiteCon(primera));
		assertFalse(transferencia("124", "Macro", "150000").seRepiteCon(primera));
		assertFalse(transferencia("123", "Nación", "150000").seRepiteCon(primera));
		primera.setFechaCancelacion(MARZO_31);
		assertFalse(transferencia("123", "Macro", "150000").seRepiteCon(primera));
	}

	@Test
	void cubreLosSaldosEnOrden() { // RN-020, RN-021 y RN-025
		assertEquals(importes("100000", "50000"), proponer("150000", "100000", "50000"));
		assertEquals(importes("100000", "20000", "0"), proponer("120000", "100000", "50000", "10000"));
		assertEquals(importes("100000"), proponer("120000", "100000"));
		assertEquals(importes("0"), proponer("-1", "100000"));
	}

	@Test
	void empiezaPorLaEmisionMasAntigua() { // RF-016
		Comprobante recibo = comprobante(new Recibo(), "1", 10);
		Comprobante facturaMayor = comprobante(new Factura(), "1000", 10);
		Comprobante facturaMenor = comprobante(new Factura(), "999", 10);
		Comprobante antigua = comprobante(new Factura(), "2000", 9);
		assertEquals(List.of(antigua, facturaMenor, facturaMayor, recibo),
				Stream.of(recibo, facturaMayor, facturaMenor, antigua).sorted(Comprobante.PRIORIDAD_DE_COBRO).toList());
	}

	private static Comprobante comprobante(Comprobante comprobante, String nro, int dia) {
		comprobante.setNro(nro);
		comprobante.setFechaEmision(LocalDate.of(2026, 3, dia));
		return comprobante;
	}

	private static List<BigDecimal> proponer(String monto, String... saldos) {
		return Pago.proponerReparto(new BigDecimal(monto), importes(saldos));
	}

	private static List<BigDecimal> importes(String... importes) {
		return Stream.of(importes).map(BigDecimal::new).toList();
	}

	@Test
	void elChequePuedeSerDeUnTerceroYCobrarseDespues() { // RN-030 y RN-060
		Cheque cheque = cheque();
		assertEquals("20-12345678-3", cheque.getCuitEmisor());
		assertEquals(MARZO_31.plusDays(10), cheque.getFechaPago());
		assertTrue(cheque.estaVigente(MARZO_31));
	}

	@Test
	void elRechazoDejaDeContarUnaSolaVez() { // RN-029
		Cheque cheque = cheque();
		cheque.entregar("Proveedor", "Pago de insumos");
		cheque.rechazar(MARZO_31);
		assertFalse(cheque.estaVigente(MARZO_31));
		assertNull(cheque.getDestinatario());
		assertEquals(1, cheque.getAcreditaciones().size());
		assertThrows(ReglaDeNegocioException.class, () -> cheque.rechazar(MARZO_31));
		cheque.devolver("Empresa");
		assertEquals(EstadoCheque.RECHAZADO, cheque.getEstadoCheque());
	}

	@Test
	void alQuitarElRechazoVuelveDondeEstaba() { // RF-019
		Cheque cheque = cheque();
		cheque.depositar(new Banco("Macro"));
		cheque.rechazar(MARZO_31);
		Cheque corregido = cheque.sinRechazo(List.of());
		assertTrue(corregido.estaVigente(MARZO_31));
		assertEquals(EstadoCheque.DEPOSITADO, corregido.getEstadoCheque());
		assertNull(corregido.getFechaRechazo());
	}

	@Test
	void deshacerLaEntregaQuitaElDestinatario() { // RF-019
		Cheque cheque = cheque();
		cheque.entregar("Proveedor", "Pago de insumos");
		assertThrows(ReglaDeNegocioException.class, () -> cheque.depositar(new Banco("Macro")));
		cheque.volverAPendiente();
		assertNull(cheque.getDestinatario());
		assertNull(cheque.getMotivoEntrega());
		assertEquals(EstadoCheque.PENDIENTE_DE_LIQUIDACION, cheque.getEstadoCheque());
	}

	@Test
	void elRechazoNoCambiaLosDiasAnteriores() { // RN-139
		Cheque cheque = cheque();
		cheque.rechazar(MARZO_31.plusDays(5));
		assertTrue(cheque.estaVigente(MARZO_31.plusDays(4)));
		assertFalse(cheque.estaVigente(MARZO_31.plusDays(5)));
	}

	@Test
	void avisaALosVeinteDiasDeLaFechaDeCobro() { // RN-033: del 1 al 21 de marzo
		Cheque cheque = cheque();
		cheque.setFechaPago(LocalDate.of(2026, 3, 1));
		assertFalse(cheque.estaDemorado(LocalDate.of(2026, 3, 20)));
		assertTrue(cheque.estaDemorado(LocalDate.of(2026, 3, 21)));
		cheque.depositar(new Banco("Macro"));
		assertFalse(cheque.estaDemorado(LocalDate.of(2026, 3, 21)));
	}

	@Test
	void elAnticipoCuentaDesdeQueSeRecibeElPago() { // RN-025, RF-022 y RN-177
		Efectivo efectivo = Efectivo.recibir(new Empresa("Empresa"), MARZO_31.minusDays(3), new BigDecimal("120"),
				List.of(new Acreditacion(new Recibo(), new BigDecimal("100"), MARZO_31.minusDays(3))), MARZO_31);
		assertEquals(0, efectivo.disponible(MARZO_31.minusDays(4)).signum());
		assertEquals(new BigDecimal("20"), efectivo.disponible(MARZO_31.minusDays(3)));
		Transferencia transferencia = transferencia("1", "Macro", "50");
		transferencia.setFechaPago(MARZO_31.minusDays(3));
		assertEquals(0, transferencia.disponible(MARZO_31.minusDays(1)).signum());
		assertEquals(new BigDecimal("50"), transferencia.disponible(MARZO_31));
	}

	@Test
	void aplicarParteDeUnAnticipoConservaElResto() { // RN-027, RN-150 y RN-178
		Transferencia pago = transferencia("1", "Macro", "50000");
		Recibo recibo = new Recibo();
		pago.aplicar(recibo, new BigDecimal("20000"), MARZO_31.plusDays(14), true);
		assertEquals(new BigDecimal("30000"), pago.disponible());
		assertEquals(new BigDecimal("50000"), pago.disponible(MARZO_31.plusDays(13)));
		assertThrows(ReglaDeNegocioException.class,
				() -> pago.aplicar(recibo, new BigDecimal("30000.01"), MARZO_31.plusDays(15), true));
		assertEquals(new BigDecimal("20000"), pago.quitarAplicacion(recibo, MARZO_31.plusDays(14), true));
		assertEquals(new BigDecimal("50000"), pago.disponible());
	}

	@Test
	void descartarConservaLoRecibido() { // RF-024: $90.000 recibidos y $5.000 descartados
		Transferencia pago = transferencia("1", "Macro", "90000");
		pago.aplicar(new Recibo(), new BigDecimal("85000"), MARZO_31, false);
		assertThrows(ReglaDeNegocioException.class, () -> pago.descartar(new BigDecimal("5000.01")));
		pago.descartar(new BigDecimal("5000"));
		assertEquals(new BigDecimal("90000"), pago.getMonto());
		assertEquals(0, pago.disponible().signum());
		pago.descartar(BigDecimal.ZERO);
		assertEquals(new BigDecimal("5000"), pago.disponible());
	}

	@Test
	void elSaldoEnEfectivoSoloIncluyeLosCobrosQueLoFormaban() { // RF-022
		Recibo recibo = new Recibo();
		Efectivo agotado = enEfectivo("100", 1);
		agotado.aplicar(recibo, new BigDecimal("100"), MARZO_31.minusDays(20), true);
		Efectivo primero = enEfectivo("50", 12);
		Efectivo segundo = enEfectivo("30", 14);
		Efectivo posterior = enEfectivo("10", 20);
		primero.aplicar(recibo, new BigDecimal("50"), MARZO_31.minusDays(16), true);
		assertEquals(List.of(primero, segundo), Efectivo.queFormabanElSaldo(
				List.of(agotado, primero, segundo, posterior), MARZO_31.minusDays(15)));
	}

	private static Efectivo enEfectivo(String monto, int dia) {
		return Efectivo.recibir(new Empresa("Empresa"), LocalDate.of(2026, 3, dia), new BigDecimal(monto), List.of(),
				MARZO_31);
	}

	@Test
	void reducirUnaTransferenciaRestituyeLoQueNoAlcanza() { // RF-010: de $100.000 a $70.000 con $80.000 aplicados
		Transferencia pago = transferencia("1", "Macro", "100000");
		pago.aplicar(recibo("1", MARZO_31), new BigDecimal("80000"), MARZO_31, false);
		pago.corregir(MARZO_31, new BigDecimal("70000"), List.of(new BigDecimal("80000")), MARZO_31, false);
		assertEquals(0, pago.disponible().signum());
		assertEquals(new BigDecimal("70000"), pago.getAcreditaciones().getFirst().getMontoAplicado());
	}

	@Test
	void conVariosComprobantesSeEligeDeDondeSacar() { // RF-010
		Transferencia pago = transferencia("1", "Macro", "100");
		pago.aplicar(recibo("1", MARZO_31), new BigDecimal("50"), MARZO_31, false);
		pago.aplicar(recibo("2", MARZO_31), new BigDecimal("30"), MARZO_31, false);
		pago.descartar(new BigDecimal("15"));
		assertThrows(ReglaDeNegocioException.class, () -> pago.corregir(MARZO_31, new BigDecimal("70"),
				List.of(new BigDecimal("50"), new BigDecimal("30")), MARZO_31, false));
		pago.corregir(MARZO_31, new BigDecimal("70"), List.of(new BigDecimal("50"), new BigDecimal("15")), MARZO_31, false);
		assertEquals(new BigDecimal("5"), pago.getMontoDescartado());
		assertEquals(0, pago.disponible().signum());
	}

	@Test
	void corregirLaFechaCambiaDesdeCuandoCuenta() { // RF-008
		LocalDate marzo30 = MARZO_31.minusDays(1);
		LocalDate abril2 = MARZO_31.plusDays(2);
		Transferencia pago = Transferencia.recibir(new Empresa("Empresa"), abril2, new BigDecimal("50"),
				List.of(new Acreditacion(recibo("1", MARZO_31), new BigDecimal("40"), abril2)), abril2, "1",
				new Banco("Macro"), new Banco("Macro"), TipoCuenta.CUENTA_AHORRO);
		pago.aplicar(recibo("2", MARZO_31), new BigDecimal("4"), abril2, true);
		List<BigDecimal> iguales = List.of(new BigDecimal("40"), new BigDecimal("4"));
		assertTrue(assertThrows(ReglaDeNegocioException.class,
				() -> pago.corregir(marzo30, new BigDecimal("50"), iguales, abril2, false)).isConfirmable());
		pago.corregir(marzo30, new BigDecimal("50"), iguales, abril2, true);
		assertEquals(marzo30, pago.getAcreditaciones().getFirst().getFecha());
		assertEquals(abril2, pago.getAcreditaciones().getLast().getFecha());
		assertEquals(new BigDecimal("10"), pago.disponible(marzo30));
	}

	@Test
	void laFechaDeCobroFuturaDeUnChequeNoDemoraElPago() { // RN-028
		Cheque cheque = cheque();
		cheque.corregir(MARZO_31.plusDays(20), new BigDecimal("40000"), List.of(new BigDecimal("40000")), MARZO_31, true);
		assertEquals(MARZO_31.plusDays(20), cheque.getFechaPago());
		assertEquals(MARZO_31, cheque.getAcreditaciones().getFirst().getFecha());
	}

	@Test
	void unaTransferenciaCanceladaDejaDeContarDesdeEseDia() { // RN-171 y RN-172
		Transferencia pago = transferencia("1", "Macro", "150");
		pago.aplicar(recibo("1", MARZO_31), new BigDecimal("100"), MARZO_31, false);
		pago.cancelar(MARZO_31.plusDays(3));
		assertTrue(pago.estaVigente(MARZO_31.plusDays(2)));
		assertEquals(0, pago.disponible(MARZO_31.plusDays(3)).signum());
		assertThrows(ReglaDeNegocioException.class, () -> pago.cancelar(MARZO_31.plusDays(4)));
	}

	private static Recibo recibo(String nro, LocalDate emision) {
		Recibo recibo = new Recibo();
		recibo.setNro(nro);
		recibo.setFechaEmision(emision);
		return recibo;
	}

	private static Cheque cheque() {
		return Cheque.recibir(new Empresa("Empresa"), MARZO_31.plusDays(10), new BigDecimal("40000"),
				List.of(new Acreditacion(recibo("9", MARZO_31), new BigDecimal("40000"), MARZO_31)), MARZO_31, "55", "20123456783",
				new Banco("Macro"));
	}

	private static Transferencia transferencia(String nro, String banco, String monto) {
		return Transferencia.recibir(new Empresa("Empresa"), MARZO_31, new BigDecimal(monto), List.of(), MARZO_31, nro,
				new Banco(banco), new Banco("Macro"), TipoCuenta.CUENTA_AHORRO);
	}

	private static Efectivo recibir(String monto, String aplicado, LocalDate fecha) {
		return Efectivo.recibir(new Empresa("Empresa"), fecha, new BigDecimal(monto),
				List.of(new Acreditacion(new Recibo(), new BigDecimal(aplicado), fecha)), MARZO_31);
	}

	private static Efectivo efectivo(String monto, String descartado, String primera, String segunda) {
		LocalDate fecha = LocalDate.of(2026, 3, 31);
		return new Efectivo(new Empresa("Empresa"), fecha, new BigDecimal(monto), fecha, new BigDecimal(descartado), List.of(
				new Acreditacion(new Factura(), new BigDecimal(primera), fecha),
				new Acreditacion(new Recibo(), new BigDecimal(segunda), fecha)));
	}
}
