package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.Servicio;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

final class EmpresaMapper {

	private EmpresaMapper() {
	}

	static EmpresaEntity aEntidad(Long id, Empresa empresa) {
		return new EmpresaEntity(id, empresa.getNombre(), empresa.getCuit(), empresa.isEsEventual(),
				new LinkedHashSet<>(empresa.getEmails()));
	}

	static Empresa aDominio(EmpresaEntity entidad, List<Servicio> servicios) {
		Empresa empresa = new Empresa(entidad.getNombre());
		empresa.setCuit(entidad.getCuit());
		empresa.setEsEventual(entidad.isEsEventual());
		empresa.setEmails(new ArrayList<>(entidad.getEmails()));
		empresa.setServicios(servicios);
		return empresa;
	}
}
