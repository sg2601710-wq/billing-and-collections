package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.OrdenDeCompra;

final class OrdenDeCompraMapper {

	private OrdenDeCompraMapper() {
	}

	static OrdenDeCompraEmbeddable aEntidad(OrdenDeCompra orden) {
		return new OrdenDeCompraEmbeddable(orden.getNumero(), orden.getPeriodoDesde(), orden.getPeriodoHasta());
	}

	static OrdenDeCompra aDominio(OrdenDeCompraEmbeddable fila) {
		return new OrdenDeCompra(fila.numero(), fila.periodoDesde(), fila.periodoHasta());
	}
}
