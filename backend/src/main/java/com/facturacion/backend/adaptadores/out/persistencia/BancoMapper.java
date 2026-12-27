package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Banco;

final class BancoMapper {

	private BancoMapper() {
	}

	static BancoEntity aEntidad(Long id, Banco banco) {
		return new BancoEntity(id, banco.getNombre());
	}

	static Banco aDominio(BancoEntity entidad) {
		return new Banco(entidad.getNombre());
	}
}
