package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Servicio;
import java.util.Map;

public interface GestionarServicios {

	/** Devuelve el id asignado. */
	Long registrar(Long empresaId, Servicio servicio);

	/** Cambia el nombre, si es eventual y las vigencias. Conserva honorarios, órdenes, descripciones y comprobantes. */
	void modificar(Long empresaId, Long id, Servicio datos);

	void eliminar(Long empresaId, Long id);

	Servicio buscar(Long empresaId, Long id);

	/** Servicios de la empresa por id, ordenados por nombre. */
	Map<Long, Servicio> listar(Long empresaId);
}
