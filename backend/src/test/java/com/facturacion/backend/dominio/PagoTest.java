package com.facturacion.backend.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PagoTest {

	@Test
	void admiteDistribuirTodoElMonto() {
		assertEquals(2, efectivo("100.00", "10.00", "60.00", "30.00").getAcreditaciones().size());
	}

	@Test
	void rechazaAplicarYDescartarMasDeLoRecibido() {
		assertThrows(IllegalArgumentException.class, () -> efectivo("100.00", "10.01", "60.00", "30.00"));
	}

	private static Efectivo efectivo(String monto, String descartado, String primera, String segunda) {
		LocalDate fecha = LocalDate.of(2026, 3, 31);
		return new Efectivo(new Empresa("Empresa"), fecha, new BigDecimal(monto), fecha, new BigDecimal(descartado), List.of(
				new Acreditacion(new Factura(), new BigDecimal(primera), fecha),
				new Acreditacion(new Recibo(), new BigDecimal(segunda), fecha)));
	}
}
