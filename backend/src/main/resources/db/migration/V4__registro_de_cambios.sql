-- Registro interno de correcciones y eliminaciones, para el responsable técnico (RNF-09 y decisión 009).
-- Al corregir las retenciones o lo aplicado de un pago se reescriben todas sus filas, así que quedan registradas todas.
CREATE TABLE registro_de_cambio (
	id INTEGER PRIMARY KEY,
	momento TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%f', 'now', 'localtime')),
	operacion TEXT NOT NULL,
	tabla TEXT NOT NULL,
	fila_id INTEGER NOT NULL,
	valores_anteriores TEXT NOT NULL
);

CREATE TRIGGER registrar_correccion_comprobante AFTER UPDATE ON comprobante
WHEN OLD.servicio_id IS NOT NEW.servicio_id
	OR OLD.tipo IS NOT NEW.tipo
	OR OLD.nro IS NOT NEW.nro
	OR OLD.periodo IS NOT NEW.periodo
	OR OLD.fecha_emision IS NOT NEW.fecha_emision
	OR OLD.cuit_empresa IS NOT NEW.cuit_empresa
	OR OLD.nombre_empresa IS NOT NEW.nombre_empresa
	OR OLD.descripcion IS NOT NEW.descripcion
	OR OLD.monto_total IS NOT NEW.monto_total
	OR OLD.diferencia_aceptada IS NOT NEW.diferencia_aceptada
	OR OLD.fecha_inicio_deuda IS NOT NEW.fecha_inicio_deuda
	OR OLD.fecha_inicio_plazo IS NOT NEW.fecha_inicio_plazo
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('CORRECCION', 'comprobante', OLD.id, json_object(
			'servicio_id', OLD.servicio_id,
			'tipo', OLD.tipo,
			'nro', OLD.nro,
			'periodo', OLD.periodo,
			'fecha_emision', OLD.fecha_emision,
			'cuit_empresa', OLD.cuit_empresa,
			'nombre_empresa', OLD.nombre_empresa,
			'descripcion', OLD.descripcion,
			'monto_total', OLD.monto_total,
			'diferencia_aceptada', OLD.diferencia_aceptada,
			'fecha_inicio_deuda', OLD.fecha_inicio_deuda,
			'fecha_inicio_plazo', OLD.fecha_inicio_plazo));
END;

CREATE TRIGGER registrar_eliminacion_comprobante AFTER DELETE ON comprobante
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('ELIMINACION', 'comprobante', OLD.id, json_object(
			'servicio_id', OLD.servicio_id,
			'tipo', OLD.tipo,
			'nro', OLD.nro,
			'periodo', OLD.periodo,
			'fecha_emision', OLD.fecha_emision,
			'cuit_empresa', OLD.cuit_empresa,
			'nombre_empresa', OLD.nombre_empresa,
			'descripcion', OLD.descripcion,
			'monto_total', OLD.monto_total,
			'diferencia_aceptada', OLD.diferencia_aceptada,
			'fecha_inicio_deuda', OLD.fecha_inicio_deuda,
			'fecha_inicio_plazo', OLD.fecha_inicio_plazo));
END;

CREATE TRIGGER registrar_correccion_factura AFTER UPDATE ON factura
WHEN OLD.monto_sin_iva IS NOT NEW.monto_sin_iva
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('CORRECCION', 'factura', OLD.id, json_object(
			'monto_sin_iva', OLD.monto_sin_iva));
END;

CREATE TRIGGER registrar_eliminacion_factura AFTER DELETE ON factura
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('ELIMINACION', 'factura', OLD.id, json_object(
			'monto_sin_iva', OLD.monto_sin_iva));
END;

CREATE TRIGGER registrar_correccion_retencion AFTER UPDATE ON retencion
WHEN OLD.comprobante_id IS NOT NEW.comprobante_id
	OR OLD.nro_certificado IS NOT NEW.nro_certificado
	OR OLD.importe IS NOT NEW.importe
	OR OLD.fecha IS NOT NEW.fecha
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('CORRECCION', 'retencion', OLD.id, json_object(
			'comprobante_id', OLD.comprobante_id,
			'nro_certificado', OLD.nro_certificado,
			'importe', OLD.importe,
			'fecha', OLD.fecha));
END;

CREATE TRIGGER registrar_eliminacion_retencion AFTER DELETE ON retencion
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('ELIMINACION', 'retencion', OLD.id, json_object(
			'comprobante_id', OLD.comprobante_id,
			'nro_certificado', OLD.nro_certificado,
			'importe', OLD.importe,
			'fecha', OLD.fecha));
END;

CREATE TRIGGER registrar_correccion_pago AFTER UPDATE ON pago
WHEN OLD.empresa_id IS NOT NEW.empresa_id
	OR OLD.fecha_pago IS NOT NEW.fecha_pago
	OR OLD.fecha_registro IS NOT NEW.fecha_registro
	OR OLD.monto IS NOT NEW.monto
	OR OLD.monto_descartado IS NOT NEW.monto_descartado
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('CORRECCION', 'pago', OLD.id, json_object(
			'empresa_id', OLD.empresa_id,
			'fecha_pago', OLD.fecha_pago,
			'fecha_registro', OLD.fecha_registro,
			'monto', OLD.monto,
			'monto_descartado', OLD.monto_descartado));
END;

CREATE TRIGGER registrar_eliminacion_pago AFTER DELETE ON pago
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('ELIMINACION', 'pago', OLD.id, json_object(
			'empresa_id', OLD.empresa_id,
			'fecha_pago', OLD.fecha_pago,
			'fecha_registro', OLD.fecha_registro,
			'monto', OLD.monto,
			'monto_descartado', OLD.monto_descartado));
END;

CREATE TRIGGER registrar_correccion_transferencia AFTER UPDATE ON transferencia
WHEN OLD.nro_operacion IS NOT NEW.nro_operacion
	OR OLD.banco_origen_id IS NOT NEW.banco_origen_id
	OR OLD.banco_destino_id IS NOT NEW.banco_destino_id
	OR OLD.tipo_cuenta IS NOT NEW.tipo_cuenta
	OR OLD.fecha_cancelacion IS NOT NEW.fecha_cancelacion
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('CORRECCION', 'transferencia', OLD.id, json_object(
			'nro_operacion', OLD.nro_operacion,
			'banco_origen_id', OLD.banco_origen_id,
			'banco_destino_id', OLD.banco_destino_id,
			'tipo_cuenta', OLD.tipo_cuenta,
			'fecha_cancelacion', OLD.fecha_cancelacion));
END;

CREATE TRIGGER registrar_eliminacion_transferencia AFTER DELETE ON transferencia
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('ELIMINACION', 'transferencia', OLD.id, json_object(
			'nro_operacion', OLD.nro_operacion,
			'banco_origen_id', OLD.banco_origen_id,
			'banco_destino_id', OLD.banco_destino_id,
			'tipo_cuenta', OLD.tipo_cuenta,
			'fecha_cancelacion', OLD.fecha_cancelacion));
END;

CREATE TRIGGER registrar_correccion_cheque AFTER UPDATE ON cheque
WHEN OLD.nro_cheque IS NOT NEW.nro_cheque
	OR OLD.cuit_emisor IS NOT NEW.cuit_emisor
	OR OLD.banco_origen_id IS NOT NEW.banco_origen_id
	OR OLD.estado IS NOT NEW.estado
	OR OLD.banco_destino_id IS NOT NEW.banco_destino_id
	OR OLD.destinatario IS NOT NEW.destinatario
	OR OLD.motivo_entrega IS NOT NEW.motivo_entrega
	OR OLD.fecha_rechazo IS NOT NEW.fecha_rechazo
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('CORRECCION', 'cheque', OLD.id, json_object(
			'nro_cheque', OLD.nro_cheque,
			'cuit_emisor', OLD.cuit_emisor,
			'banco_origen_id', OLD.banco_origen_id,
			'estado', OLD.estado,
			'banco_destino_id', OLD.banco_destino_id,
			'destinatario', OLD.destinatario,
			'motivo_entrega', OLD.motivo_entrega,
			'fecha_rechazo', OLD.fecha_rechazo));
END;

CREATE TRIGGER registrar_eliminacion_cheque AFTER DELETE ON cheque
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('ELIMINACION', 'cheque', OLD.id, json_object(
			'nro_cheque', OLD.nro_cheque,
			'cuit_emisor', OLD.cuit_emisor,
			'banco_origen_id', OLD.banco_origen_id,
			'estado', OLD.estado,
			'banco_destino_id', OLD.banco_destino_id,
			'destinatario', OLD.destinatario,
			'motivo_entrega', OLD.motivo_entrega,
			'fecha_rechazo', OLD.fecha_rechazo));
END;

CREATE TRIGGER registrar_correccion_acreditacion AFTER UPDATE ON acreditacion
WHEN OLD.pago_id IS NOT NEW.pago_id
	OR OLD.comprobante_id IS NOT NEW.comprobante_id
	OR OLD.monto_aplicado IS NOT NEW.monto_aplicado
	OR OLD.fecha IS NOT NEW.fecha
	OR OLD.es_anticipo IS NOT NEW.es_anticipo
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('CORRECCION', 'acreditacion', OLD.id, json_object(
			'pago_id', OLD.pago_id,
			'comprobante_id', OLD.comprobante_id,
			'monto_aplicado', OLD.monto_aplicado,
			'fecha', OLD.fecha,
			'es_anticipo', OLD.es_anticipo));
END;

CREATE TRIGGER registrar_eliminacion_acreditacion AFTER DELETE ON acreditacion
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('ELIMINACION', 'acreditacion', OLD.id, json_object(
			'pago_id', OLD.pago_id,
			'comprobante_id', OLD.comprobante_id,
			'monto_aplicado', OLD.monto_aplicado,
			'fecha', OLD.fecha,
			'es_anticipo', OLD.es_anticipo));
END;

CREATE TRIGGER registrar_correccion_servicio AFTER UPDATE ON servicio
WHEN OLD.empresa_id IS NOT NEW.empresa_id
	OR OLD.nombre IS NOT NEW.nombre
BEGIN
	INSERT INTO registro_de_cambio (operacion, tabla, fila_id, valores_anteriores)
	VALUES ('CORRECCION', 'servicio', OLD.id, json_object(
			'empresa_id', OLD.empresa_id,
			'nombre', OLD.nombre));
END;
