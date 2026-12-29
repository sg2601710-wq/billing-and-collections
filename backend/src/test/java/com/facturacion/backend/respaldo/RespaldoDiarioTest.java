package com.facturacion.backend.respaldo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RespaldoDiarioTest {

	private static final LocalDate HOY = LocalDate.of(2026, 12, 28);

	@Test
	void conservaTreintaDiariasYUnaPorMes() { // RNF-15
		List<LocalDate> dosAnios = Stream.iterate(HOY, dia -> dia.minusDays(1)).limit(730).toList();
		List<LocalDate> vencidas = RespaldoDiario.vencidas(dosAnios, HOY);
		List<LocalDate> quedan = dosAnios.stream().filter(dia -> !vencidas.contains(dia)).toList();
		// Las 30 llegan al 29 de noviembre e incluyen la última de noviembre y la de diciembre.
		assertEquals(30 + 10, quedan.size());
		assertEquals(LocalDate.of(2026, 1, 31), quedan.getLast());
		assertTrue(quedan.contains(LocalDate.of(2026, 10, 31)));
	}

	@Test
	void siSeUsaPocoConservaLasUltimasTreinta() {
		List<LocalDate> semanales = Stream.iterate(HOY, dia -> dia.minusWeeks(1)).limit(30).toList();
		assertEquals(List.of(), RespaldoDiario.vencidas(semanales, HOY));
	}

	@Test
	void copiaLosPdfNuevosYLosQueCambiaron(@TempDir Path carpeta) throws IOException {
		Path origen = Files.createDirectory(carpeta.resolve("pdf"));
		Path destino = carpeta.resolve("copia");
		Files.writeString(origen.resolve("1.pdf"), "uno");
		Files.writeString(origen.resolve("2.pdf"), "dos");
		RespaldoDiario.copiarPdf(origen, destino);
		Files.delete(origen.resolve("1.pdf"));
		Files.writeString(origen.resolve("2.pdf"), "otro");
		RespaldoDiario.copiarPdf(origen, destino);
		assertEquals("uno", Files.readString(destino.resolve("1.pdf")));
		assertEquals("otro", Files.readString(destino.resolve("2.pdf")));
	}
}
