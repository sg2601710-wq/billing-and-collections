package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.EstadoComprobante;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarEmpresas;
import com.facturacion.backend.puertos.in.GestionarServicios;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import com.facturacion.backend.puertos.out.PagoRepository;
import com.facturacion.backend.puertos.out.ServicioRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class ComprobanteService implements GestionarComprobantes {

	private final GestionarEmpresas empresas;
	private final GestionarServicios servicios;
	private final ComprobanteRepository comprobantes;
	private final ServicioRepository repositorioDeServicios;
	private final PagoRepository pagos;

	@Override
	@Transactional(readOnly = true)
	public List<Registrado> listar() {
		return registrados(empresas.listar(), pagos.listar());
	}

	@Override
	@Transactional(readOnly = true)
	public List<Registrado> listar(Long empresaId) {
		return registrados(empresaId, empresas.buscar(empresaId), pagos.listarPorDeudora(empresaId));
	}

	private List<Registrado> registrados(Long empresaId, Empresa empresa, Map<Long, Pago> pagos) {
		return registrados(Map.of(empresaId, empresa), Map.of(empresaId, servicios.listar(empresaId)),
				comprobantes::listar, pagos);
	}

	private List<Registrado> registrados(Map<Long, Empresa> todas, Map<Long, Pago> pagos) {
		// Se leen juntos, porque una consulta por servicio es lenta con años de datos (RNF-06).
		Map<Long, Map<Long, Comprobante>> porServicio = comprobantes.listarPorServicio();
		return registrados(todas, repositorioDeServicios.listarPorEmpresa(),
				servicioId -> porServicio.getOrDefault(servicioId, Map.of()), pagos);
	}

	private static List<Registrado> registrados(Map<Long, Empresa> deEmpresas,
			Map<Long, Map<Long, Servicio>> porEmpresa, Function<Long, Map<Long, Comprobante>> delServicio,
			Map<Long, Pago> pagos) {
		Map<String, List<Aplicado>> aplicados = porComprobante(pagos);
		List<Registrado> registrados = new ArrayList<>();
		deEmpresas.forEach((empresaId, empresa) -> porEmpresa.getOrDefault(empresaId, Map.of())
				.forEach((servicioId, servicio) -> delServicio.apply(servicioId)
						.forEach((id, comprobante) -> registrados.add(new Registrado(id, empresaId, empresa, servicioId,
								servicio.getNombre(), comprobante,
								aplicados.getOrDefault(comprobante.identificacion(), List.of()))))));
		// El orden es estable: en cada fecha quedan por empresa.
		registrados.sort(Comparator.comparing(registrado -> registrado.comprobante().getFechaEmision()));
		return registrados;
	}

	@Override
	@Transactional(readOnly = true)
	public Deuda consultarDeuda(Long empresaId, LocalDate cierre) {
		if (cierre.isAfter(LocalDate.now())) {
			throw new ReglaDeNegocioException("Elegí la fecha de hoy o una anterior.");
		}
		Empresa empresa = empresas.buscar(empresaId);
		Map<Long, Pago> suyos = pagos.listarPorDeudora(empresaId);
		return deuda(empresaId, empresa, registrados(empresaId, empresa, suyos), suyos.values(), cierre);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Deuda> listarVencidas() {
		LocalDate hoy = LocalDate.now();
		Map<Long, Empresa> todas = empresas.listar();
		Map<Long, Pago> pagosDeTodas = pagos.listar();
		Map<Long, List<Registrado>> vencidos = registrados(todas, pagosDeTodas).stream()
				.filter(registrado -> estado(registrado, hoy) == EstadoComprobante.VENCIDO)
				.collect(Collectors.groupingBy(Registrado::empresaId));
		return todas.entrySet().stream().filter(empresa -> vencidos.containsKey(empresa.getKey()))
				.map(empresa -> deuda(empresa.getKey(), empresa.getValue(), vencidos.get(empresa.getKey()),
						pagosDeTodas.values(), hoy))
				.toList();
	}

	private static Deuda deuda(Long empresaId, Empresa empresa, List<Registrado> registrados, Collection<Pago> pagos,
			LocalDate cierre) {
		BigDecimal saldo = BigDecimal.ZERO;
		BigDecimal vencido = BigDecimal.ZERO;
		List<Registrado> conDeuda = new ArrayList<>();
		for (Registrado registrado : registrados) {
			EstadoComprobante estado = estado(registrado, cierre);
			if (estado == null) {
				continue;
			}
			conDeuda.add(registrado);
			BigDecimal pendiente = registrado.comprobante().saldo(registrado.cobros(cierre), cierre);
			saldo = saldo.add(pendiente);
			if (estado == EstadoComprobante.VENCIDO) {
				vencido = vencido.add(pendiente);
			}
		}
		BigDecimal anticipo = pagos.stream().filter(pago -> esDe(pago, empresa)).map(pago -> pago.disponible(cierre))
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new Deuda(empresaId, empresa, saldo, vencido, anticipo, conDeuda);
	}

	private static EstadoComprobante estado(Registrado registrado, LocalDate cierre) {
		return registrado.comprobante().estado(registrado.cobros(cierre), cierre).orElse(null);
	}

	/** El dominio no tiene ids: el nombre y el CUIT identifican a cada empresa (RF-001). */
	private static boolean esDe(Pago pago, Empresa empresa) {
		return pago.getEmpresa().getNombre().equals(empresa.getNombre())
				&& Objects.equals(pago.getEmpresa().getCuit(), empresa.getCuit());
	}

	@Override
	public Registrado generarEventual(Long empresaId, Long servicioId, TipoComprobante tipo, Datos datos) {
		Empresa empresa = empresas.buscar(empresaId);
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		Comprobante comprobante = servicio.generarEventual(empresa, tipo);
		cargarDatos(null, comprobante, empresa, datos);
		Long id = comprobantes.guardar(servicioId, comprobante);
		return new Registrado(id, empresaId, empresa, servicioId, servicio.getNombre(), comprobante, List.of());
	}

	@Override
	public Registrado modificar(Long empresaId, Long servicioId, Long id, Datos datos) {
		Empresa empresa = empresas.buscar(empresaId);
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		Comprobante comprobante = buscar(servicioId, id);
		// Antes de cargar los datos, porque los pagos lo identifican por el número que tenía.
		List<Aplicado> aplicados = porComprobante(pagos.listarPorComprobante(id))
				.getOrDefault(comprobante.identificacion(), List.of());
		cargarDatos(id, comprobante, empresa, datos);
		Registrado registrado = new Registrado(id, empresaId, empresa, servicioId, servicio.getNombre(), comprobante,
				aplicados);
		comprobante.verificarCorreccion(registrado.cobros(LocalDate.now()));
		comprobantes.actualizar(id, comprobante);
		return registrado;
	}

	/** Según la identificación del comprobante, porque el dominio no tiene ids. Los que no tienen número no se cobran. */
	private static Map<String, List<Aplicado>> porComprobante(Map<Long, Pago> pagos) {
		return pagos.values().stream()
				.flatMap(pago -> pago.getAcreditaciones().stream().map(acreditacion -> new Aplicado(pago, acreditacion)))
				.collect(Collectors.groupingBy(aplicado -> aplicado.acreditacion().getComprobante().identificacion()));
	}

	private void cargarDatos(Long id, Comprobante comprobante, Empresa empresa, Datos datos) {
		comprobante.modificar(empresa, datos.nro(), datos.fechaEmision(), datos.descripcion(), datos.montoSinIva(),
				datos.montoTotal(), LocalDate.now());
		comprobante.setObservacion(datos.observacion());
		if (comprobante.getNro() != null) {
			comprobantes.listarPorNumero(comprobante.getNro()).forEach((otroId, otro) -> {
				if (!otroId.equals(id) && otro.tipo() == comprobante.tipo()) {
					throw new ReglaDeNegocioException("Ya existe " + otro.identificacion() + ", de «"
							+ otro.getNombreEmpresa() + "». Revisá el número.");
				}
			});
		}
	}

	@Override
	public void eliminar(Long empresaId, Long servicioId, Long id) {
		servicios.buscar(empresaId, servicioId);
		buscar(servicioId, id);
		if (!pagos.listarPorComprobante(id).isEmpty()) {
			throw new ReglaDeNegocioException("No se puede eliminar porque tiene pagos registrados.");
		}
		comprobantes.eliminar(id);
	}

	private Comprobante buscar(Long servicioId, Long id) {
		Comprobante comprobante = comprobantes.listar(servicioId).get(id);
		if (comprobante == null) {
			throw new NoEncontradoException("El comprobante no existe o fue eliminado. Actualizá el listado.");
		}
		return comprobante;
	}
}
