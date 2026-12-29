package com.facturacion.backend.adaptadores.out.correo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Cifra con la protección de datos de Windows (DPAPI), que solo deja descifrar al mismo usuario en la misma PC (RNF-11).
 * Usa PowerShell, que viene con Windows, para no sumar una dependencia.
 */
final class CifradoDeWindows {

	// shortcut: en otros sistemas la clave queda sin cifrar, porque solo se usan para desarrollar. Si se instala en uno,
	// hay que cifrarla con lo que ofrezca.
	static final boolean DISPONIBLE = System.getProperty("os.name").startsWith("Windows");

	private CifradoDeWindows() {
	}

	static String cifrar(String texto) throws IOException {
		if (!DISPONIBLE) {
			return texto;
		}
		return ejecutar("ConvertTo-SecureString ([Console]::In.ReadLine()) -AsPlainText -Force | ConvertFrom-SecureString",
				texto);
	}

	static String descifrar(String cifrado) throws IOException {
		if (!DISPONIBLE) {
			return cifrado;
		}
		return ejecutar("(New-Object System.Net.NetworkCredential('', "
				+ "(ConvertTo-SecureString ([Console]::In.ReadLine())))).Password", cifrado);
	}

	/** El texto va por la entrada y no en el comando, porque los comandos en ejecución se pueden ver desde Windows. */
	private static String ejecutar(String comando, String entrada) throws IOException {
		ProcessBuilder constructor = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
				"$ErrorActionPreference = 'Stop'; " + comando).redirectError(ProcessBuilder.Redirect.DISCARD);
		// Si el sistema se abre desde PowerShell 7, hereda una ruta de módulos que este no puede usar.
		constructor.environment().remove("PSModulePath");
		Process proceso = constructor.start();
		try (var escritura = proceso.outputWriter(StandardCharsets.US_ASCII)) {
			escritura.write(entrada + "\r\n");
		}
		String salida = new String(proceso.getInputStream().readAllBytes(), StandardCharsets.US_ASCII).strip();
		try {
			if (!proceso.waitFor(30, TimeUnit.SECONDS) || proceso.exitValue() != 0 || salida.isEmpty()) {
				throw new IOException("PowerShell no pudo cifrar o descifrar la clave");
			}
		} catch (InterruptedException error) {
			Thread.currentThread().interrupt();
			throw new IOException(error);
		}
		return salida;
	}
}
