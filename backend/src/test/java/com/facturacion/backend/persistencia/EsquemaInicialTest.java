package com.facturacion.backend.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EsquemaInicialTest {

	@TempDir
	Path carpeta;
	private Connection conexion;

	@BeforeEach
	void migrar() throws SQLException {
		String url = "jdbc:sqlite:" + carpeta.resolve("prueba.db") + "?foreign_keys=true";
		Flyway.configure().dataSource(url, null, null).load().migrate();
		conexion = DriverManager.getConnection(url);
		ejecutar("INSERT INTO empresa (id, nombre) VALUES (1, 'NORTE')");
		ejecutar("INSERT INTO empresa_email VALUES (1, 'a@ejemplo.com')");
		ejecutar("INSERT INTO servicio (id, empresa_id, nombre) VALUES (1, 1, 'Limpieza')");
		ejecutar("INSERT INTO historico_honorario (servicio_id, fecha_desde, monto, fecha_registro) VALUES (1, '2026-04-01', '100', '2026-04-01')");
		ejecutar("INSERT INTO comprobante (id, servicio_id, tipo, nro, periodo, fecha_emision) VALUES (1, 1, 'FACTURA', '125', '2026-04', '2026-04-30')");
		ejecutar("INSERT INTO factura VALUES (1, '100')");
		ejecutar("INSERT INTO archivo_pdf (id, comprobante_id, nombre, fecha_carga) VALUES (1, 1, 'f.pdf', '2026-04-30T10:00:00')");
		ejecutar("INSERT INTO envio_pdf (comprobante_id, archivo_pdf_id, fue_enviado, fecha_envio) VALUES (1, 1, 1, '2026-04-30T10:00:00')");
		ejecutar("INSERT INTO banco VALUES (1, 'Macro')");
		transferencia(1);
		ejecutar("INSERT INTO acreditacion (pago_id, comprobante_id, monto_aplicado, fecha) VALUES (1, 1, '121', '2026-05-02')");
	}

	@AfterEach
	void cerrar() throws SQLException {
		conexion.close();
	}

	@Test
	void bloqueaDuplicados() throws SQLException {
		rechaza("INSERT INTO empresa (nombre) VALUES (' norte ')");
		rechaza("INSERT INTO servicio (empresa_id, nombre) VALUES (1, 'LIMPIEZA ')");
		rechaza("INSERT INTO historico_honorario (servicio_id, fecha_desde, monto, fecha_registro) VALUES (1, '2026-04-15', '110', '2026-04-15')");
		rechaza("INSERT INTO comprobante (servicio_id, tipo, nro, fecha_emision) VALUES (1, 'FACTURA', '125', '2026-05-01')");
		rechaza("INSERT INTO comprobante (servicio_id, tipo, periodo, fecha_emision) VALUES (1, 'FACTURA', '2026-04', '2026-05-01')");
		ejecutar("INSERT INTO comprobante (servicio_id, tipo, nro, periodo, fecha_emision) VALUES (1, 'RECIBO', '125', '2026-04', '2026-04-30')");
	}

	@Test
	void unaTransferenciaCanceladaNoBloqueaOtraIgual() throws SQLException {
		assertThrows(SQLException.class, () -> transferencia(2));
		ejecutar("UPDATE transferencia SET fecha_cancelacion = '2026-05-03' WHERE id = 1");
		transferencia(3);
	}

	@Test
	void bloqueaBorrarLoQueTieneHistorial() {
		rechaza("DELETE FROM empresa");
		rechaza("DELETE FROM servicio");
		rechaza("DELETE FROM banco");
		rechaza("DELETE FROM comprobante");
	}

	@Test
	void borraLoQueDependeDeCadaRegistro() throws SQLException {
		ejecutar("DELETE FROM pago");
		assertEquals(0, contar("transferencia") + contar("acreditacion"));
		ejecutar("DELETE FROM comprobante");
		assertEquals(0, contar("factura") + contar("archivo_pdf") + contar("envio_pdf"));
		ejecutar("DELETE FROM servicio");
		assertEquals(0, contar("historico_honorario"));
		ejecutar("DELETE FROM empresa");
		assertEquals(0, contar("empresa_email"));
	}

	@Test
	void noReutilizaElIdDeUnPdf() throws SQLException {
		ejecutar("DELETE FROM envio_pdf");
		ejecutar("DELETE FROM archivo_pdf");
		ejecutar("INSERT INTO archivo_pdf (comprobante_id, nombre, fecha_carga) VALUES (1, 'g.pdf', '2026-05-01T10:00:00')");
		assertEquals(2, numero("SELECT id FROM archivo_pdf"));
	}

	private void transferencia(int id) throws SQLException {
		ejecutar("INSERT INTO pago (id, empresa_id, fecha_pago, fecha_registro, monto) VALUES (" + id + ", 1, '2026-05-02', '2026-05-02', '121')");
		ejecutar("INSERT INTO transferencia (id, nro_operacion, banco_origen_id, banco_destino_id, tipo_cuenta) VALUES (" + id + ", '9', 1, 1, 'CUENTA_CORRIENTE')");
	}

	private void rechaza(String sql) {
		assertThrows(SQLException.class, () -> ejecutar(sql), sql);
	}

	private int contar(String tabla) throws SQLException {
		return numero("SELECT count(*) FROM " + tabla);
	}

	private int numero(String sql) throws SQLException {
		try (var sentencia = conexion.createStatement(); var filas = sentencia.executeQuery(sql)) {
			return filas.getInt(1);
		}
	}

	private void ejecutar(String sql) throws SQLException {
		try (var sentencia = conexion.createStatement()) {
			sentencia.executeUpdate(sql);
		}
	}
}
