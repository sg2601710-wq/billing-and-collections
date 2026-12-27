package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Servicio;
import java.util.List;

record ServicioRequest(String nombre, Boolean esEventual, List<VigenciaDTO> vigencias) {

	Servicio aDominio() {
		Servicio servicio = new Servicio(nombre);
		if (Boolean.TRUE.equals(esEventual)) {
			servicio.hacerEventual();
		} else if (vigencias != null) {
			servicio.hacerPermanente(vigencias.stream().map(VigenciaDTO::aDominio).toList());
		}
		return servicio;
	}
}
