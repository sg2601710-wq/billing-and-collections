package com.facturacion.backend.adaptadores.out.correo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Cifra con la protección de datos de Windows (DPAPI), que solo deja descifrar al mismo usuario en la misma PC (RNF-11).
 * Usa PowerShell, que viene con Windows, para no sumar una dependencia. Llama directo a .NET y no a sus comandos, porque
 * los módulos que los traen pueden no cargar, como pasó en la máquina de GitHub.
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
		return ejecutar("[Convert]::ToBase64String([Security.Cryptography.ProtectedData]::Protect("
				+ "[Text.Encoding]::UTF8.GetBytes([Console]::In.ReadLine()), $null, 'CurrentUser'))", texto);
	}

	static String descifrar(String cifrado) throws IOException {
		if (!DISPONIBLE) {
			return cifrado;
		}
		return ejecutar("[Text.Encoding]::UTF8.GetString([Security.Cryptography.ProtectedData]::Unprotect("
				+ "[Convert]::FromBase64String([Console]::In.ReadLine()), $null, 'CurrentUser'))", cifrado);
	}

	/** El texto va por la entrada y no en el comando, porque los comandos en ejecución se pueden ver desde Windows. */
	private static String ejecutar(String expresion, String entrada) throws IOException {
		ProcessBuilder constructor = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
				"$ErrorActionPreference = 'Stop'; [void][Reflection.Assembly]::LoadWithPartialName('System.Security'); "
						+ "[Console]::Out.Write(" + expresion + ")");
		// Si el sistema se abre desde PowerShell 7, hereda una ruta de módulos que este no puede usar.
		constructor.environment().remove("PSModulePath");
		Process proceso = constructor.start();
		try (var escritura = proceso.outputWriter(StandardCharsets.US_ASCII)) {
			escritura.write(entrada + "\r\n");
		}
		String salida = new String(proceso.getInputStream().readAllBytes(), StandardCharsets.US_ASCII).strip();
		// El mensaje de error muestra el comando, que no incluye la clave.
		String error = new String(proceso.getErrorStream().readAllBytes(), StandardCharsets.US_ASCII).strip();
		try {
			if (!proceso.waitFor(30, TimeUnit.SECONDS) || proceso.exitValue() != 0 || salida.isEmpty()) {
				throw new IOException("PowerShell no pudo cifrar o descifrar la clave: " + error);
			}
		} catch (InterruptedException interrupcion) {
			Thread.currentThread().interrupt();
			throw new IOException(interrupcion);
		}
		return salida;
	}
}
