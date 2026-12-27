package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Empresa;
import java.util.List;
import java.util.Map;

public interface GestionarEmpresas {

	/** Devuelve el id asignado. */
	Long registrar(Empresa empresa);

	/** Devuelve los comprobantes que quedaron completos al cargar el CUIT que les faltaba. */
	List<Comprobante> modificar(Long id, Empresa empresa);

	void eliminar(Long id);

	Empresa buscar(Long id);

	/** Empresas por id, ordenadas por nombre. */
	Map<Long, Empresa> listar();
}
