package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Efectivo;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.EstadoComprobante;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.dominio.Retencion;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarEmpresas;
import com.facturacion.backend.puertos.in.GestionarServicios;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.AlmacenDePdf;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import com.facturacion.backend.puertos.out.PagoRepository;
import com.facturacion.backend.puertos.out.ServicioRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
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
	private final AlmacenDePdf archivos;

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
		verificarCierre(cierre);
		Empresa empresa = empresas.buscar(empresaId);
		Map<Long, Pago> suyos = pagos.listarPorDeudora(empresaId);
		return deuda(empresaId, empresa, registrados(empresaId, empresa, suyos), suyos.values(), cierre);
	}

	private static void verificarCierre(LocalDate cierre) {
		if (cierre.isAfter(LocalDate.now())) {
			throw new ReglaDeNegocioException("Elegí la fecha de hoy o una anterior.");
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<Deuda> listarDeudas(LocalDate cierre) {
		verificarCierre(cierre);
		Map<Long, Empresa> todas = empresas.listar();
		Map<Long, Pago> pagosDeTodas = pagos.listar();
		Map<Long, List<Registrado>> porEmpresa = registrados(todas, pagosDeTodas).stream()
				.collect(Collectors.groupingBy(Registrado::empresaId));
		return todas.entrySet().stream().filter(empresa -> porEmpresa.containsKey(empresa.getKey()))
				.map(empresa -> deuda(empresa.getKey(), empresa.getValue(), porEmpresa.get(empresa.getKey()),
						pagosDeTodas.values(), cierre))
				.filter(deuda -> deuda.saldo().signum() > 0).toList();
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
		BigDecimal anticipo = pagos.stream().filter(pago -> empresa.esLaMismaQue(pago.getEmpresa())).map(pago -> pago.disponible(cierre))
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new Deuda(empresaId, empresa, saldo, vencido, anticipo, conDeuda);
	}

	private static EstadoComprobante estado(Registrado registrado, LocalDate cierre) {
		return registrado.comprobante().estado(registrado.cobros(cierre), cierre).orElse(null);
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
		Comprobante comprobante = buscarDelServicio(servicioId, id);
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
		return pagos.entrySet().stream()
				.flatMap(pago -> pago.getValue().getAcreditaciones().stream()
						.map(acreditacion -> new Aplicado(pago.getKey(), pago.getValue(), acreditacion)))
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
		Comprobante comprobante = buscarDelServicio(servicioId, id);
		pagos.listarPorComprobante(id).forEach((pagoId, pago) -> {
			if (pago instanceof Efectivo && pago.esExclusivoDe(comprobante)) {
				pagos.eliminar(pagoId);
			} else {
				pago.quitarAplicaciones(comprobante);
				pagos.actualizar(pagoId, pago);
			}
		});
		comprobantes.idsDePdf(id).forEach(archivos::eliminar);
		comprobantes.eliminar(id);
	}

	@Override
	public void reasignar(Long empresaId, Long id, Long empresaDestinoId, Long servicioDestinoId, boolean confirmada) {
		Registrado registrado = buscar(empresaId, id);
		Comprobante comprobante = registrado.comprobante();
		Empresa destino = empresas.buscar(empresaDestinoId);
		boolean eventual = comprobante.getPeriodo() == null;
		if (eventual ? empresaDestinoId.equals(empresaId) : registrado.servicioId().equals(servicioDestinoId)) {
			throw new ReglaDeNegocioException("El comprobante ya está ahí. Elegí otro destino.");
		}
		// Antes de cambiarlos, porque los pagos identifican a su empresa por el nombre y el CUIT.
		Map<Long, Pago> suyos = pagos.listarPorComprobante(id);
		if (eventual) {
			pasarTrabajo(registrado, empresaDestinoId, destino);
		} else {
			servicios.buscar(empresaDestinoId, servicioDestinoId).verificarQueRecibe(comprobante, confirmada);
		}
		comprobante.reasignar(destino, LocalDate.now());
		if (!empresaDestinoId.equals(empresaId)) {
			comprobante.reabrirEnvio(LocalDateTime.now());
		}
		comprobantes.reasignar(id, eventual ? registrado.servicioId() : servicioDestinoId, comprobante);
		suyos.forEach((pagoId, pago) -> {
			if (pago.esExclusivoDe(comprobante)) {
				pago.setEmpresa(destino);
				pagos.actualizar(pagoId, pago);
			}
		});
	}

	private void pasarTrabajo(Registrado registrado, Long empresaDestinoId, Empresa destino) {
		if (destino.isEsEventual() && registrado.comprobante().tipo() == TipoComprobante.RECIBO) {
			throw new ReglaDeNegocioException("A las empresas eventuales se les hace factura.");
		}
		Servicio trabajo = servicios.buscar(registrado.empresaId(), registrado.servicioId());
		if (servicios.listar(empresaDestinoId).values().stream().anyMatch(trabajo::seRepiteCon)) {
			throw new ReglaDeNegocioException("«" + destino.getNombre() + "» ya tiene un servicio llamado «"
					+ trabajo.getNombre() + "». Cambiale el nombre a uno de los dos.");
		}
		repositorioDeServicios.cambiarDeEmpresa(registrado.servicioId(), empresaDestinoId);
	}

	@Override
	public void registrarRetencion(Long empresaId, Long id, DatosDeRetencion datos) {
		LocalDate hoy = LocalDate.now();
		cambiar(empresaId, id, registrado -> registrado.comprobante().agregarRetencion(
				new Retencion(datos.nroCertificado(), datos.importe(), hoy), registrado.cobros(hoy), hoy, datos.confirmada()));
	}

	@Override
	public void corregirRetencion(Long empresaId, Long id, int indice, BigDecimal original, DatosDeRetencion datos) {
		LocalDate hoy = LocalDate.now();
		cambiar(empresaId, id, registrado -> {
			retencion(registrado.comprobante(), indice, original);
			registrado.comprobante().corregirRetencion(indice, datos.nroCertificado(), datos.importe(),
					registrado.cobros(hoy), hoy, datos.confirmada());
		});
	}

	@Override
	public void eliminarRetencion(Long empresaId, Long id, int indice, BigDecimal original) {
		cambiar(empresaId, id, registrado -> registrado.comprobante().getRetenciones()
				.remove(retencion(registrado.comprobante(), indice, original)));
	}

	@Override
	public void trasladarRetencion(Long empresaId, Long id, int indice, BigDecimal original, TipoComprobante tipo,
			String nro, BigDecimal importe, boolean confirmada) {
		LocalDate hoy = LocalDate.now();
		Map.Entry<Long, Comprobante> destino = comprobantes.listarPorNumero(nro.strip().replaceFirst("^0+", "")).entrySet()
				.stream().filter(otro -> otro.getValue().tipo() == tipo).findFirst()
				.orElseThrow(() -> new NoEncontradoException("No existe un comprobante con ese número. Revisalo."));
		if (destino.getKey().equals(id)) {
			throw new ReglaDeNegocioException("La retención ya está en ese comprobante. Elegí otro.");
		}
		cambiar(empresaId, id, registrado -> {
			Retencion retencion = retencion(registrado.comprobante(), indice, original);
			List<Acreditacion> cobros = porComprobante(pagos.listarPorComprobante(destino.getKey()))
					.getOrDefault(destino.getValue().identificacion(), List.of()).stream()
					.filter(aplicado -> aplicado.pago().estaVigente(hoy)).map(Aplicado::acreditacion).toList();
			destino.getValue().agregarRetencion(new Retencion(retencion.getNroCertificado(), importe, retencion.getFecha()),
					cobros, hoy, confirmada);
			BigDecimal resto = original.subtract(importe);
			if (resto.signum() < 0) {
				throw new ReglaDeNegocioException("No se puede pasar más que el importe de la retención.");
			}
			if (resto.signum() == 0) {
				registrado.comprobante().getRetenciones().remove(indice);
			} else {
				retencion.setImporte(resto);
			}
		});
		comprobantes.actualizar(destino.getKey(), destino.getValue());
	}

	private static Retencion retencion(Comprobante comprobante, int indice, BigDecimal original) {
		List<Retencion> retenciones = comprobante.getRetenciones();
		if (indice < 0 || indice >= retenciones.size()
				|| retenciones.get(indice).getImporte().compareTo(original) != 0) {
			throw new NoEncontradoException("La retención cambió o fue eliminada. Actualizá la pantalla.");
		}
		return retenciones.get(indice);
	}

	@Override
	public void aceptarDiferencia(Long empresaId, Long id) {
		LocalDate hoy = LocalDate.now();
		cambiar(empresaId, id, registrado -> registrado.comprobante().aceptarDiferencia(registrado.cobros(hoy), hoy));
	}

	@Override
	public void quitarDiferencia(Long empresaId, Long id) {
		cambiar(empresaId, id, registrado -> registrado.comprobante().quitarDiferencia());
	}

	@Override
	public void avisarDiferencia(Long empresaId, Long id, boolean avisar) {
		cambiar(empresaId, id, registrado -> registrado.comprobante().setExcluidoAvisoDiferencias(!avisar));
	}

	private void cambiar(Long empresaId, Long id, Consumer<Registrado> cambio) {
		Registrado registrado = buscar(empresaId, id);
		cambio.accept(registrado);
		comprobantes.actualizar(id, registrado.comprobante());
	}

	@Override
	@Transactional(readOnly = true)
	public Registrado buscar(Long empresaId, Long id) {
		return listar(empresaId).stream().filter(otro -> otro.id().equals(id)).findFirst()
				.orElseThrow(() -> new NoEncontradoException(
						"El comprobante no existe o fue eliminado. Actualizá el listado."));
	}

	private Comprobante buscarDelServicio(Long servicioId, Long id) {
		Comprobante comprobante = comprobantes.listar(servicioId).get(id);
		if (comprobante == null) {
			throw new NoEncontradoException("El comprobante no existe o fue eliminado. Actualizá el listado.");
		}
		return comprobante;
	}
}
