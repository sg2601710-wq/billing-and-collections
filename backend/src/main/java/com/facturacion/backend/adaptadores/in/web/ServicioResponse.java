package com.facturacion.backend.adaptadores.in.web;

import com.facturacion.backend.dominio.Servicio;
import java.util.List;

record ServicioResponse(Long id, String nombre, boolean esEventual, List<VigenciaDTO> vigencias) {

	static ServicioResponse de(Long id, Servicio servicio) {
		return new ServicioResponse(id, servicio.getNombre(), servicio.isEsEventual(),
				servicio.getVigencias().stream().map(VigenciaDTO::de).toList());
	}
}
