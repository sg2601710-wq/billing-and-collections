package com.facturacion.backend.puertos.out;

import com.facturacion.backend.dominio.Banco;
import java.util.Map;
import java.util.Optional;

public interface BancoRepository {

	/** Guarda un banco nuevo y devuelve el id asignado. */
	Long guardar(Banco banco);

	void actualizar(Long id, Banco banco);

	Optional<Banco> buscar(Long id);

	/** Bancos por id, ordenados por nombre. */
	Map<Long, Banco> listar();

	/** Si lo usa alguna transferencia o cheque. */
	boolean estaEnUso(Long id);

	void eliminar(Long id);
}
