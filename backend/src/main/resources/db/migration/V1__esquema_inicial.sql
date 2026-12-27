-- Convenciones y motivos de cada tabla: docs/diagramas/modelo-de-datos.dbml
-- Sin ON DELETE, el borrado se bloquea mientras existan filas que dependan.

-- Empresas y servicios

CREATE TABLE empresa (
	id INTEGER PRIMARY KEY,
	nombre TEXT NOT NULL,
	cuit TEXT,
	es_eventual INTEGER NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX uq_empresa_nombre_cuit ON empresa (lower(trim(nombre)), cuit);
CREATE UNIQUE INDEX uq_empresa_nombre_sin_cuit ON empresa (lower(trim(nombre))) WHERE cuit IS NULL;

CREATE TABLE empresa_email (
	empresa_id INTEGER NOT NULL REFERENCES empresa (id) ON DELETE CASCADE,
	email TEXT NOT NULL,
	PRIMARY KEY (empresa_id, email)
);

CREATE TABLE servicio (
	id INTEGER PRIMARY KEY,
	empresa_id INTEGER NOT NULL REFERENCES empresa (id),
	nombre TEXT NOT NULL,
	es_eventual INTEGER NOT NULL DEFAULT 0,
	proximo_ajuste TEXT
);
CREATE UNIQUE INDEX uq_servicio_nombre ON servicio (empresa_id, lower(trim(nombre)));

CREATE TABLE servicio_periodo_sin_recordatorio (
	servicio_id INTEGER NOT NULL REFERENCES servicio (id) ON DELETE CASCADE,
	periodo TEXT NOT NULL,
	PRIMARY KEY (servicio_id, periodo)
);

CREATE TABLE vigencia_servicio (
	id INTEGER PRIMARY KEY,
	servicio_id INTEGER NOT NULL REFERENCES servicio (id) ON DELETE CASCADE,
	periodo_desde TEXT,
	periodo_hasta TEXT,
	tipo_comprobante TEXT
);

CREATE TABLE historico_honorario (
	id INTEGER PRIMARY KEY,
	servicio_id INTEGER NOT NULL REFERENCES servicio (id) ON DELETE CASCADE,
	fecha_desde TEXT NOT NULL,
	fecha_hasta TEXT,
	monto TEXT NOT NULL,
	porcentaje TEXT,
	fecha_registro TEXT NOT NULL
);
CREATE UNIQUE INDEX uq_historico_honorario_mes ON historico_honorario (servicio_id, substr(fecha_desde, 1, 7));

CREATE TABLE orden_de_compra (
	id INTEGER PRIMARY KEY,
	servicio_id INTEGER NOT NULL REFERENCES servicio (id) ON DELETE CASCADE,
	periodo_desde TEXT NOT NULL,
	periodo_hasta TEXT,
	numero TEXT NOT NULL,
	UNIQUE (servicio_id, periodo_desde)
);

CREATE TABLE descripcion_habitual (
	id INTEGER PRIMARY KEY,
	servicio_id INTEGER NOT NULL REFERENCES servicio (id) ON DELETE CASCADE,
	periodo_desde TEXT NOT NULL,
	texto TEXT NOT NULL,
	UNIQUE (servicio_id, periodo_desde)
);

-- Comprobantes

CREATE TABLE comprobante (
	id INTEGER PRIMARY KEY,
	servicio_id INTEGER NOT NULL REFERENCES servicio (id),
	tipo TEXT NOT NULL,
	nro TEXT,
	periodo TEXT,
	fecha_emision TEXT NOT NULL,
	cuit_empresa TEXT,
	nombre_empresa TEXT,
	descripcion TEXT,
	monto_total TEXT,
	diferencia_aceptada TEXT NOT NULL DEFAULT '0',
	fecha_inicio_deuda TEXT,
	fecha_inicio_plazo TEXT,
	observacion TEXT,
	constancia_recibida INTEGER NOT NULL DEFAULT 0,
	excluido_aviso_diferencias INTEGER NOT NULL DEFAULT 0,
	UNIQUE (tipo, nro),
	UNIQUE (servicio_id, periodo, tipo)
);

CREATE TABLE factura (
	id INTEGER PRIMARY KEY REFERENCES comprobante (id) ON DELETE CASCADE,
	monto_sin_iva TEXT
);

CREATE TABLE recibo (
	id INTEGER PRIMARY KEY REFERENCES comprobante (id) ON DELETE CASCADE
);

CREATE TABLE retencion (
	id INTEGER PRIMARY KEY,
	comprobante_id INTEGER NOT NULL REFERENCES comprobante (id) ON DELETE CASCADE,
	nro_certificado TEXT,
	importe TEXT NOT NULL,
	fecha TEXT NOT NULL
);

-- AUTOINCREMENT: el archivo se guarda como <id>.pdf y el id no se debe reutilizar.
CREATE TABLE archivo_pdf (
	id INTEGER PRIMARY KEY AUTOINCREMENT,
	comprobante_id INTEGER NOT NULL REFERENCES comprobante (id) ON DELETE CASCADE,
	nombre TEXT NOT NULL,
	fecha_carga TEXT NOT NULL
);

CREATE TABLE envio_pdf (
	id INTEGER PRIMARY KEY,
	comprobante_id INTEGER NOT NULL REFERENCES comprobante (id) ON DELETE CASCADE,
	archivo_pdf_id INTEGER REFERENCES archivo_pdf (id),
	email TEXT,
	fue_enviado INTEGER NOT NULL,
	es_externo INTEGER NOT NULL DEFAULT 0,
	fecha_envio TEXT NOT NULL,
	motivo_fallo TEXT
);

-- Pagos

CREATE TABLE banco (
	id INTEGER PRIMARY KEY,
	nombre TEXT NOT NULL UNIQUE
);

CREATE TABLE pago (
	id INTEGER PRIMARY KEY,
	empresa_id INTEGER NOT NULL REFERENCES empresa (id),
	fecha_pago TEXT NOT NULL,
	fecha_registro TEXT NOT NULL,
	monto TEXT NOT NULL,
	monto_descartado TEXT NOT NULL DEFAULT '0'
);

CREATE TABLE efectivo (
	id INTEGER PRIMARY KEY REFERENCES pago (id) ON DELETE CASCADE
);

CREATE TABLE transferencia (
	id INTEGER PRIMARY KEY REFERENCES pago (id) ON DELETE CASCADE,
	nro_operacion TEXT NOT NULL,
	banco_origen_id INTEGER NOT NULL REFERENCES banco (id),
	banco_destino_id INTEGER NOT NULL REFERENCES banco (id),
	tipo_cuenta TEXT NOT NULL,
	fecha_cancelacion TEXT
);
CREATE UNIQUE INDEX uq_transferencia_vigente ON transferencia (banco_origen_id, nro_operacion)
	WHERE fecha_cancelacion IS NULL;

CREATE TABLE cheque (
	id INTEGER PRIMARY KEY REFERENCES pago (id) ON DELETE CASCADE,
	nro_cheque TEXT NOT NULL,
	cuit_emisor TEXT NOT NULL,
	banco_origen_id INTEGER NOT NULL REFERENCES banco (id),
	estado TEXT NOT NULL,
	banco_destino_id INTEGER REFERENCES banco (id),
	destinatario TEXT,
	motivo_entrega TEXT,
	fecha_rechazo TEXT
);

-- comprobante_id bloquea a propósito: las acreditaciones solo se quitan desde Pago (decisión 004).
CREATE TABLE acreditacion (
	id INTEGER PRIMARY KEY,
	pago_id INTEGER NOT NULL REFERENCES pago (id) ON DELETE CASCADE,
	comprobante_id INTEGER NOT NULL REFERENCES comprobante (id),
	monto_aplicado TEXT NOT NULL,
	fecha TEXT NOT NULL
);
CREATE INDEX ix_acreditacion_comprobante ON acreditacion (comprobante_id);
