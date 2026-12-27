-- Un servicio puede llevar factura y recibo en el mismo mes, cada uno con su propio historial de honorarios.
-- El valor por defecto solo completa las filas que ya existían.
ALTER TABLE historico_honorario ADD COLUMN tipo_comprobante TEXT NOT NULL DEFAULT 'FACTURA';

-- Cada honorario toma el tipo del período que incluye su mes o, si no hay, el de otro período del servicio.
UPDATE historico_honorario SET tipo_comprobante = coalesce((
	SELECT v.tipo_comprobante
	FROM vigencia_servicio v
	WHERE v.servicio_id = historico_honorario.servicio_id AND v.tipo_comprobante IS NOT NULL
	ORDER BY coalesce(v.periodo_desde, '') <= substr(fecha_desde, 1, 7)
		AND coalesce(v.periodo_hasta, '9999') >= substr(fecha_desde, 1, 7) DESC, v.periodo_desde DESC
	LIMIT 1
), 'FACTURA');

-- El primero de cada tipo no tiene uno anterior sobre el que calcularse: conserva su monto como importe.
UPDATE historico_honorario SET porcentaje = NULL WHERE NOT EXISTS (
	SELECT 1 FROM historico_honorario previo
	WHERE previo.servicio_id = historico_honorario.servicio_id
		AND previo.tipo_comprobante = historico_honorario.tipo_comprobante
		AND previo.fecha_desde < historico_honorario.fecha_desde
);
UPDATE historico_honorario SET fecha_hasta = (
	SELECT date(min(siguiente.fecha_desde), '-1 day') FROM historico_honorario siguiente
	WHERE siguiente.servicio_id = historico_honorario.servicio_id
		AND siguiente.tipo_comprobante = historico_honorario.tipo_comprobante
		AND siguiente.fecha_desde > historico_honorario.fecha_desde
);

DROP INDEX uq_historico_honorario_mes;
CREATE UNIQUE INDEX uq_historico_honorario_mes
	ON historico_honorario (servicio_id, tipo_comprobante, substr(fecha_desde, 1, 7));
