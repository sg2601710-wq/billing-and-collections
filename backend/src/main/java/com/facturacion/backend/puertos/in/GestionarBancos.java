package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Banco;
import java.util.Map;

public interface GestionarBancos {

	Long registrar(Banco banco);

	void modificar(Long id, Banco banco);

	/** No se puede si algún cobro lo usa. */
	void eliminar(Long id);

	Banco buscar(Long id);

	/** Bancos por id, ordenados por nombre. */
	Map<Long, Banco> listar();
}
