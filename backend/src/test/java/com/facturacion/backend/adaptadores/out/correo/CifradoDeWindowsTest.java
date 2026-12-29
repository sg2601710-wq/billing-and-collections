package com.facturacion.backend.adaptadores.out.correo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

/** Solo corre al armar el instalador, que se hace en Windows. */
@EnabledOnOs(OS.WINDOWS)
class CifradoDeWindowsTest {

	@Test
	void guardaLaClaveCifradaYLaRecupera() throws Exception {
		String cifrada = CifradoDeWindows.cifrar("abcdefghijklmnop");
		assertFalse(cifrada.contains("abcdefghijklmnop"));
		assertEquals("abcdefghijklmnop", CifradoDeWindows.descifrar(cifrada));
	}
}
