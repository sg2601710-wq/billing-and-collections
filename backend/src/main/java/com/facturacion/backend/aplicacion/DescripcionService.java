package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.DescripcionHabitual;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.puertos.in.GestionarDescripciones;
import com.facturacion.backend.puertos.in.GestionarServicios;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.ServicioRepository;
import java.time.YearMonth;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class DescripcionService implements GestionarDescripciones {

	private final GestionarServicios servicios;
	private final ServicioRepository repositorio;

	@Override
	public void cargar(Long empresaId, Long servicioId, YearMonth corregida, DescripcionHabitual descripcion) {
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		if (corregida != null) {
			verificarQueExiste(servicio, corregida);
		}
		servicio.cargarDescripcion(corregida, descripcion);
		repositorio.actualizar(servicioId, servicio);
	}

	@Override
	public void eliminar(Long empresaId, Long servicioId, YearMonth mes) {
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		verificarQueExiste(servicio, mes);
		servicio.quitarDescripcion(mes);
		repositorio.actualizar(servicioId, servicio);
	}

	private static void verificarQueExiste(Servicio servicio, YearMonth mes) {
		if (servicio.getDescripcionesHabituales().stream().noneMatch(descripcion -> descripcion.getPeriodoDesde().equals(mes))) {
			throw new NoEncontradoException("Esa descripción no existe o fue eliminada. Actualizá el listado.");
		}
	}
}
