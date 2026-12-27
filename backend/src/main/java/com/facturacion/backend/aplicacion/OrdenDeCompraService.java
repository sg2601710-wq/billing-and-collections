package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.OrdenDeCompra;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.puertos.in.GestionarOrdenesDeCompra;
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
class OrdenDeCompraService implements GestionarOrdenesDeCompra {

	private final GestionarServicios servicios;
	private final ServicioRepository repositorio;

	@Override
	public void cargar(Long empresaId, Long servicioId, YearMonth corregida, OrdenDeCompra orden) {
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		if (corregida != null) {
			verificarQueExiste(servicio, corregida);
		}
		servicio.cargarOrden(corregida, orden);
		repositorio.actualizar(servicioId, servicio);
	}

	@Override
	public void eliminar(Long empresaId, Long servicioId, YearMonth mes) {
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		verificarQueExiste(servicio, mes);
		servicio.quitarOrden(mes);
		repositorio.actualizar(servicioId, servicio);
	}

	private static void verificarQueExiste(Servicio servicio, YearMonth mes) {
		if (servicio.getOrdenesDeCompra().stream().noneMatch(orden -> orden.getPeriodoDesde().equals(mes))) {
			throw new NoEncontradoException("Esa orden de compra no existe o fue eliminada. Actualizá el listado.");
		}
	}
}
