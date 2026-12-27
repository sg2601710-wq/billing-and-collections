package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.CambioDeHonorario;
import com.facturacion.backend.dominio.HistoricoHonorario;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarHonorarios;
import com.facturacion.backend.puertos.in.GestionarServicios;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.ServicioRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class HonorarioService implements GestionarHonorarios {

	private final GestionarServicios servicios;
	private final ServicioRepository repositorio;

	@Override
	@Transactional(readOnly = true)
	public CambioDeHonorario calcular(Long empresaId, Long servicioId, YearMonth corregido,
			HistoricoHonorario honorario) {
		return cargarEn(servicios.buscar(empresaId, servicioId), corregido, honorario);
	}

	@Override
	public void cargar(Long empresaId, Long servicioId, YearMonth corregido, HistoricoHonorario honorario) {
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		cargarEn(servicio, corregido, honorario);
		repositorio.actualizar(servicioId, servicio);
	}

	@Override
	public void eliminar(Long empresaId, Long servicioId, TipoComprobante tipo, YearMonth mes) {
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		verificarQueExiste(servicio, tipo, mes);
		servicio.quitarHonorario(tipo, mes);
		repositorio.actualizar(servicioId, servicio);
	}

	@Override
	public void definirProximoAjuste(Long empresaId, Long servicioId, LocalDate fecha) {
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		servicio.definirProximoAjuste(fecha);
		repositorio.actualizar(servicioId, servicio);
	}

	private static CambioDeHonorario cargarEn(Servicio servicio, YearMonth corregido, HistoricoHonorario honorario) {
		if (corregido != null) {
			verificarQueExiste(servicio, honorario.getTipoComprobante(), corregido);
		}
		return servicio.cargarHonorario(corregido, honorario);
	}

	private static void verificarQueExiste(Servicio servicio, TipoComprobante tipo, YearMonth mes) {
		if (servicio.honorariosDe(tipo).stream().noneMatch(honorario -> honorario.mes().equals(mes))) {
			throw new NoEncontradoException("Ese honorario no existe o fue eliminado. Actualizá el listado.");
		}
	}
}
