package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.CambioDeHonorario;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.HistoricoHonorario;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarHonorarios;
import com.facturacion.backend.puertos.in.GestionarServicios;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import com.facturacion.backend.puertos.out.ServicioRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class HonorarioService implements GestionarHonorarios {

	private final GestionarServicios servicios;
	private final ServicioRepository repositorio;
	private final ComprobanteRepository comprobantes;
	private final GestionarComprobantes registrados;

	@Override
	@Transactional(readOnly = true)
	public CambioDeHonorario calcular(Long empresaId, Long servicioId, YearMonth corregido,
			HistoricoHonorario honorario) {
		return cargarEn(servicios.buscar(empresaId, servicioId), corregido, honorario);
	}

	@Override
	public List<Diferencia> cargar(Long empresaId, Long servicioId, YearMonth corregido, HistoricoHonorario honorario) {
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		// Otra copia, para comparar con los honorarios de antes.
		Servicio anterior = servicios.buscar(empresaId, servicioId);
		cargarEn(servicio, corregido, honorario);
		repositorio.actualizar(servicioId, servicio);
		// Volver a cargar el mismo mes también es una corrección (RN-042).
		if (corregido != null || anterior.honorariosDe(honorario.getTipoComprobante()).stream()
				.anyMatch(previo -> previo.mes().equals(honorario.mes()))) {
			return List.of();
		}
		comprobantes.listar(servicioId).forEach((id, comprobante) -> {
			if (cambioSuHonorario(comprobante, anterior, servicio)) {
				comprobante.setExcluidoAvisoDiferencias(false);
				comprobantes.actualizar(id, comprobante);
			}
		});
		return registrados.listar(empresaId).stream().filter(registrado -> registrado.servicioId().equals(servicioId))
				.flatMap(registrado -> diferencia(registrado, servicio).stream())
				.filter(diferencia -> !diferencia.quitada()).toList();
	}

	private static boolean cambioSuHonorario(Comprobante comprobante, Servicio anterior, Servicio actual) {
		if (comprobante.getPeriodo() == null) {
			return false;
		}
		Optional<BigDecimal> antes = anterior.honorarioDe(comprobante.tipo(), comprobante.getPeriodo())
				.map(HistoricoHonorario::getMonto);
		BigDecimal ahora = actual.honorarioDe(comprobante.tipo(), comprobante.getPeriodo())
				.map(HistoricoHonorario::getMonto).orElse(null);
		return antes.isPresent() && ahora != null && antes.get().compareTo(ahora) != 0;
	}

	@Override
	@Transactional(readOnly = true)
	public List<Diferencia> listarDiferencias() {
		Map<Long, Map<Long, Servicio>> porEmpresa = repositorio.listarPorEmpresa();
		return registrados.listar().stream().flatMap(registrado -> diferencia(registrado,
				porEmpresa.get(registrado.empresaId()).get(registrado.servicioId())).stream()).toList();
	}

	/** Vacía si está pagado, incompleto o ya coincide con el honorario. */
	private static Optional<Diferencia> diferencia(Registrado registrado, Servicio servicio) {
		Comprobante comprobante = registrado.comprobante();
		LocalDate hoy = LocalDate.now();
		if (comprobante.getPeriodo() == null || !comprobante.datosFaltantes(registrado.empresa()).isEmpty()
				|| comprobante.saldo(registrado.cobros(hoy), hoy).signum() == 0) {
			return Optional.empty();
		}
		boolean quitada = comprobante.isExcluidoAvisoDiferencias();
		return servicio.honorarioDe(comprobante.tipo(), comprobante.getPeriodo())
				// Si el honorario ya estaba al emitirlo, el importe distinto no viene de un ajuste atrasado.
				.filter(honorario -> !quitada || !honorario.getFechaRegistro().isBefore(comprobante.getFechaEmision()))
				.map(honorario -> new Diferencia(registrado, honorario.getMonto(),
						comprobante.diferenciaCon(honorario.getMonto()), quitada))
				.filter(diferencia -> diferencia.importe().signum() != 0);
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
