package com.facturacion.backend.puertos.out;

import com.facturacion.backend.dominio.Servicio;
import java.util.Map;
import java.util.Optional;

/** Guarda el servicio con sus vigencias, honorarios, órdenes y descripciones. Los comprobantes no se guardan desde acá. */
public interface ServicioRepository {

	/** Guarda un servicio nuevo de la empresa y devuelve el id asignado. */
	Long guardar(Long empresaId, Servicio servicio);

	/** Actualiza el servicio sin cambiarlo de empresa. */
	void actualizar(Long id, Servicio servicio);

	/** Pasa el servicio a otra empresa, con sus comprobantes. */
	void cambiarDeEmpresa(Long id, Long empresaId);

	Optional<Servicio> buscar(Long id);

	/** Servicios de la empresa por id, ordenados por nombre. */
	Map<Long, Servicio> listar(Long empresaId);

	void eliminar(Long id);

	/** Los de todas las empresas, según el id de cada una y con el mismo orden que el listado. */
	Map<Long, Map<Long, Servicio>> listarPorEmpresa();
}
