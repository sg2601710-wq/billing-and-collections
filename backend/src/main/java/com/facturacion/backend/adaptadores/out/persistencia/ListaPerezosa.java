package com.facturacion.backend.adaptadores.out.persistencia;

import java.util.AbstractList;
import java.util.List;
import java.util.function.Supplier;

/** Lista de solo lectura que se carga la primera vez que se usa. */
class ListaPerezosa<T> extends AbstractList<T> {

	private final Supplier<List<T>> carga;
	private List<T> datos;

	ListaPerezosa(Supplier<List<T>> carga) {
		this.carga = carga;
	}

	@Override
	public T get(int indice) {
		return datos().get(indice);
	}

	@Override
	public int size() {
		return datos().size();
	}

	private List<T> datos() {
		if (datos == null) {
			datos = carga.get();
		}
		return datos;
	}
}
