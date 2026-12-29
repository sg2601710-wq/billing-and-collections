package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.puertos.in.GenerarComprobantes;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import com.facturacion.backend.puertos.out.EmpresaRepository;
import com.facturacion.backend.puertos.out.ServicioRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class GeneracionService implements GenerarComprobantes {

	private final EmpresaRepository empresas;
	private final ServicioRepository servicios;
	private final ComprobanteRepository comprobantes;

	@Override
	@Transactional(readOnly = true)
	public List<Pendiente> pendientes() {
		LocalDate hoy = LocalDate.now();
		List<Pendiente> pendientes = new ArrayList<>();
		Map<Long, Map<Long, Servicio>> porEmpresa = servicios.listarPorEmpresa();
		empresas.listar().forEach((empresaId, empresa) -> porEmpresa.getOrDefault(empresaId, Map.of())
				.forEach((servicioId, servicio) -> servicio.pendientesDeGenerar(hoy)
						.forEach(comprobante -> pendientes.add(new Pendiente(empresaId, empresa.getNombre(), servicioId,
								servicio.getNombre(), servicio.getProximoAjuste(), comprobante)))));
		// El orden es estable: dentro de cada mes quedan por empresa y servicio.
		pendientes.sort(Comparator.comparing(pendiente -> pendiente.comprobante().periodo()));
		return pendientes;
	}

	@Override
	@Transactional(readOnly = true)
	public List<Trabajo> trabajosSinComprobante() {
		List<Trabajo> trabajos = new ArrayList<>();
		Map<Long, Map<Long, Servicio>> porEmpresa = servicios.listarPorEmpresa();
		empresas.listar().forEach((empresaId, empresa) -> porEmpresa.getOrDefault(empresaId, Map.of())
				.forEach((servicioId, servicio) -> {
			if (servicio.isEsEventual() && !servicio.tieneComprobanteEventual()) {
				trabajos.add(new Trabajo(empresaId, empresa.getNombre(), empresa.getCuit(), servicioId,
						servicio.getNombre(), empresa.isEsEventual()));
			}
		}));
		return trabajos;
	}

	@Override
	public void generar(Pedido pedido) {
		Comprobante comprobante = buscar(pedido.servicioId()).generar(pedido.tipo(), pedido.periodo(),
				pedido.fechaEmision(), pedido.monto(), pedido.mantenerHonorario(), LocalDate.now());
		comprobantes.guardar(pedido.servicioId(), comprobante);
	}

	@Override
	public void quitarRecordatorio(Long servicioId, YearMonth periodo) {
		Servicio servicio = buscar(servicioId);
		servicio.quitarRecordatorio(periodo, LocalDate.now());
		servicios.actualizar(servicioId, servicio);
	}

	@Override
	public void restaurarRecordatorio(Long servicioId, YearMonth periodo) {
		Servicio servicio = buscar(servicioId);
		servicio.restaurarRecordatorio(periodo);
		servicios.actualizar(servicioId, servicio);
	}

	private Servicio buscar(Long servicioId) {
		return servicios.buscar(servicioId).orElseThrow(
				() -> new NoEncontradoException("El servicio no existe o fue eliminado. Actualizá el listado."));
	}
}
