package com.facturacion.backend.dominio;

import static com.facturacion.backend.dominio.TipoComprobante.FACTURA;
import static com.facturacion.backend.dominio.TipoComprobante.RECIBO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

class ServicioTest {

	private static final YearMonth MARZO = YearMonth.of(2026, 3);
	private static final YearMonth ABRIL = YearMonth.of(2026, 4);
	private static final YearMonth MAYO = YearMonth.of(2026, 5);
	private static final YearMonth JUNIO = YearMonth.of(2026, 6);

	private final Servicio servicio = new Servicio("Limpieza");

	// Honorarios

	@Test
	void elAumentoPorcentualNoSeRedondea() { // RN-048
		cargar(FACTURA, "2026-03-01", "100001");
		aumentar(FACTURA, "2026-04-01", "7.5");
		assertEquals(new BigDecimal("107501.075"), honorario(FACTURA, ABRIL));
	}

	@Test
	void elMesDefineElHonorario() { // RN-040 y RN-041
		cargar(FACTURA, "2026-03-01", "100000");
		cargar(FACTURA, "2026-04-15", "120000");
		assertEquals(new BigDecimal("100000"), honorario(FACTURA, MARZO));
		assertEquals(new BigDecimal("120000"), honorario(FACTURA, ABRIL));
	}

	@Test
	void otraCargaDelMismoMesReemplazaALaAnterior() { // RN-042
		cargar(FACTURA, "2026-03-01", "100000");
		aumentar(FACTURA, "2026-04-01", "10");
		aumentar(FACTURA, "2026-04-10", "20");
		assertEquals(new BigDecimal("120000"), honorario(FACTURA, ABRIL));
		assertEquals(2, servicio.honorariosDe(FACTURA).size());
	}

	@Test
	void corregirUnHonorarioRecalculaSoloLosPorcentajesPosteriores() { // RF-012
		cargar(FACTURA, "2026-03-01", "100000");
		aumentar(FACTURA, "2026-04-01", "10");
		cargar(FACTURA, "2026-05-01", "150000");
		cargar(FACTURA, "2026-03-01", "200000");
		assertEquals(new BigDecimal("220000"), honorario(FACTURA, ABRIL));
		assertEquals(new BigDecimal("150000"), honorario(FACTURA, MAYO));
	}

	@Test
	void facturaYReciboTienenHonorariosSeparados() { // RN-038
		cargar(FACTURA, "2026-03-01", "100000");
		cargar(RECIBO, "2026-03-01", "50000");
		aumentar(FACTURA, "2026-04-01", "10");
		assertEquals(new BigDecimal("50000"), honorario(RECIBO, ABRIL));
	}

	// Meses pendientes

	@Test
	void quedanPendientesLosMesesHastaElActual() { // RN-075, RN-080 y RN-083
		servicio.hacerPermanente(List.of(new VigenciaServicio(MARZO, null, FACTURA)));
		assertEquals(List.of(MARZO, ABRIL, MAYO), pendientes("2026-05-10"));
		servicio.hacerPermanente(List.of(new VigenciaServicio(MARZO, ABRIL, FACTURA)));
		assertEquals(List.of(MARZO, ABRIL), pendientes("2026-05-10"));
	}

	@Test
	void noSeRecuerdanLosMesesSuspendidos() { // RN-085 y RN-088
		servicio.hacerPermanente(
				List.of(new VigenciaServicio(MARZO, MARZO, FACTURA), new VigenciaServicio(MAYO, null, FACTURA)));
		assertEquals(List.of(MARZO, MAYO, JUNIO), pendientes("2026-06-10"));
	}

	@Test
	void generarUnTipoNoCubreElOtro() { // RN-074
		servicio.hacerPermanente(
				List.of(new VigenciaServicio(ABRIL, null, FACTURA), new VigenciaServicio(ABRIL, null, RECIBO)));
		agregar(servicio.generar(RECIBO, ABRIL, LocalDate.parse("2026-04-30"), null, false,
				LocalDate.parse("2026-04-30")));
		List<ComprobantePendiente> pendientes = servicio.pendientesDeGenerar(LocalDate.parse("2026-04-30"));
		assertEquals(1, pendientes.size());
		assertEquals(FACTURA, pendientes.getFirst().tipo());
	}

	@Test
	void proponeLaFechaYAvisaElPlazoVencido() { // RN-078 y RN-079
		servicio.hacerPermanente(List.of(new VigenciaServicio(ABRIL, null, FACTURA)));
		List<ComprobantePendiente> elDia4 = servicio.pendientesDeGenerar(LocalDate.parse("2026-05-04"));
		assertEquals(LocalDate.parse("2026-04-30"), elDia4.getFirst().fechaPropuesta());
		assertEquals(LocalDate.parse("2026-05-04"), elDia4.getLast().fechaPropuesta());
		assertFalse(elDia4.getFirst().plazoVencido());
		assertTrue(servicio.pendientesDeGenerar(LocalDate.parse("2026-05-05")).getFirst().plazoVencido());
	}

	@Test
	void sePuedeQuitarYRestaurarElRecordatorio() { // RF-006
		LocalDate hoy = LocalDate.parse("2026-05-10");
		servicio.hacerPermanente(List.of(new VigenciaServicio(ABRIL, null, FACTURA)));
		servicio.quitarRecordatorio(ABRIL, hoy);
		assertTrue(servicio.pendientesDeGenerar(hoy).getFirst().sinRecordatorio());
		assertFalse(servicio.pendientesDeGenerar(hoy).getLast().sinRecordatorio());
		servicio.restaurarRecordatorio(ABRIL);
		assertFalse(servicio.pendientesDeGenerar(hoy).getFirst().sinRecordatorio());
	}

	@Test
	void informaLosComprobantesPosterioresAlUltimoMes() { // RF-002
		servicio.hacerPermanente(
				List.of(new VigenciaServicio(MARZO, null, FACTURA), new VigenciaServicio(MARZO, null, RECIBO)));
		LocalDate hoy = LocalDate.parse("2026-05-10");
		agregar(servicio.generar(FACTURA, ABRIL, hoy, null, false, hoy));
		agregar(servicio.generar(FACTURA, MAYO, hoy, null, false, hoy));
		agregar(servicio.generar(RECIBO, MAYO, hoy, null, false, hoy));
		assertTrue(servicio.comprobantesPosteriores().isEmpty());
		servicio.hacerPermanente(
				List.of(new VigenciaServicio(MARZO, ABRIL, FACTURA), new VigenciaServicio(MARZO, null, RECIBO)));
		assertEquals(List.of(servicio.getComprobantes().get(1)), servicio.comprobantesPosteriores());
	}

	// Importe de los comprobantes mensuales

	@Test
	void elTotalPropuestoEsElDelComprobanteGenerado() { // RNF-08
		LocalDate hoy = LocalDate.parse("2026-04-10");
		servicio.hacerPermanente(
				List.of(new VigenciaServicio(ABRIL, null, FACTURA), new VigenciaServicio(ABRIL, null, RECIBO)));
		cargar(FACTURA, "2026-04-01", "107501.075");
		cargar(RECIBO, "2026-04-01", "107501.075");
		for (ComprobantePendiente pendiente : servicio.pendientesDeGenerar(hoy)) {
			String total = pendiente.tipo() == FACTURA ? "130076.30" : "107501.08";
			assertEquals(new BigDecimal(total), pendiente.total());
			assertEquals(new BigDecimal(total),
					servicio.generar(pendiente.tipo(), ABRIL, hoy, pendiente.monto(), false, hoy).getMontoTotal());
		}
	}

	@Test
	void soloSeCorrigeElImporteDelPrimerMes() { // RN-081 y RN-082
		LocalDate hoy = LocalDate.parse("2026-05-10");
		servicio.hacerPermanente(List.of(new VigenciaServicio(ABRIL, null, RECIBO)));
		cargar(RECIBO, "2026-04-01", "100000");
		BigDecimal parcial = new BigDecimal("40000");
		assertEquals(new BigDecimal("40000.00"),
				servicio.generar(RECIBO, ABRIL, hoy, parcial, false, hoy).getMontoTotal());
		assertThrows(ReglaDeNegocioException.class, () -> servicio.generar(RECIBO, MAYO, hoy, parcial, false, hoy));
		assertEquals(new BigDecimal("100000"), honorario(RECIBO, MAYO));
	}

	@Test
	void conUnAjustePendienteHayQueDecidir() { // RN-044 y RN-045
		LocalDate hoy = LocalDate.parse("2026-05-10");
		servicio.hacerPermanente(List.of(new VigenciaServicio(MARZO, null, RECIBO)));
		cargar(RECIBO, "2026-03-01", "100000");
		servicio.definirProximoAjuste(LocalDate.parse("2026-04-01"));
		BigDecimal monto = new BigDecimal("100000");
		assertEquals(List.of(false, true, true), servicio.pendientesDeGenerar(hoy).stream()
				.map(ComprobantePendiente::ajustePendiente).toList());
		assertThrows(ReglaDeNegocioException.class, () -> servicio.generar(RECIBO, ABRIL, hoy, monto, false, hoy));
		agregar(servicio.generar(RECIBO, ABRIL, hoy, monto, true, hoy));
		assertTrue(servicio.pendientesDeGenerar(hoy).getLast().ajustePendiente());
		aumentar(RECIBO, "2026-04-01", "10");
		assertNull(servicio.getProximoAjuste());
	}

	private void cargar(TipoComprobante tipo, String desde, String monto) {
		LocalDate fecha = LocalDate.parse(desde);
		servicio.cargarHonorario(null, HistoricoHonorario.conImporte(tipo, fecha, new BigDecimal(monto), fecha));
	}

	private void aumentar(TipoComprobante tipo, String desde, String porcentaje) {
		LocalDate fecha = LocalDate.parse(desde);
		servicio.cargarHonorario(null,
				HistoricoHonorario.conPorcentaje(tipo, fecha, new BigDecimal(porcentaje), fecha));
	}

	private void agregar(Comprobante comprobante) {
		servicio.getComprobantes().add(comprobante);
	}

	private BigDecimal honorario(TipoComprobante tipo, YearMonth mes) {
		return servicio.honorarioDe(tipo, mes).orElseThrow().getMonto();
	}

	private List<YearMonth> pendientes(String hoy) {
		return servicio.pendientesDeGenerar(LocalDate.parse(hoy)).stream().map(ComprobantePendiente::periodo).toList();
	}
}
