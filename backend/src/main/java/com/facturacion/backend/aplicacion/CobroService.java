package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Banco;
import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Efectivo;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.dominio.Retencion;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.dominio.Transferencia;
import com.facturacion.backend.puertos.in.GestionarBancos;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Aplicado;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import com.facturacion.backend.puertos.in.GestionarEmpresas;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.in.RegistrarCobros;
import com.facturacion.backend.puertos.out.PagoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class CobroService implements RegistrarCobros {

	private final GestionarEmpresas empresas;
	private final GestionarComprobantes comprobantes;
	private final GestionarBancos bancos;
	private final PagoRepository pagos;

	@Override
	@Transactional(readOnly = true)
	public List<Propuesta> proponer(Long empresaId, BigDecimal monto, Long elegidoId) {
		List<Registrado> cobrables = comprobantes.listar(empresaId).stream()
				.filter(CobroService::sePuedeCobrar)
				.sorted(Comparator.comparing((Registrado registrado) -> !registrado.id().equals(elegidoId))
						.thenComparing(Registrado::comprobante, Comprobante.PRIORIDAD_DE_COBRO))
				.toList();
		List<BigDecimal> importes = Pago.proponerReparto(monto, cobrables.stream().map(CobroService::saldo).toList());
		return IntStream.range(0, importes.size())
				.mapToObj(i -> new Propuesta(cobrables.get(i), importes.get(i))).toList();
	}

	private static boolean sePuedeCobrar(Registrado registrado) {
		return registrado.comprobante().datosFaltantes(registrado.empresa()).isEmpty()
				&& saldo(registrado).signum() > 0;
	}

	private static BigDecimal saldo(Registrado registrado) {
		return registrado.comprobante().saldo(registrado.cobros(LocalDate.now()), LocalDate.now());
	}

	@Override
	public void registrarEfectivo(Long empresaId, DatosDeEfectivo datos) {
		Empresa empresa = empresas.buscar(empresaId);
		guardar(Efectivo.recibir(empresa, datos.fecha(), datos.monto(),
				acreditar(empresaId, datos.reparto(), datos.fecha()), LocalDate.now()), datos.reparto());
	}

	@Override
	public void registrarTransferencia(Long empresaId, DatosDeTransferencia datos) {
		Empresa empresa = empresas.buscar(empresaId);
		LocalDate hoy = LocalDate.now();
		// Reduce la deuda desde que se registra, aunque tenga una fecha anterior (RN-177).
		Transferencia transferencia = Transferencia.recibir(empresa, datos.fecha(), datos.monto(),
				acreditar(empresaId, datos.reparto(), hoy), hoy, datos.nroOperacion(),
				banco(datos.bancoOrigenId()), banco(datos.bancoDestinoId()), datos.tipoCuenta());
		verificarQueNoSeRepita(null, transferencia);
		guardar(transferencia, datos.reparto());
	}

	private void verificarQueNoSeRepita(Long id, Transferencia transferencia) {
		pagos.listarPorNumeroDeOperacion(transferencia.getNroOperacion()).forEach((otroId, pago) -> {
			if (!otroId.equals(id) && pago instanceof Transferencia otra && transferencia.seRepiteCon(otra)) {
				throw new ReglaDeNegocioException("Ya registraste la transferencia " + otra.getNroOperacion() + " del banco «"
						+ otra.getBancoOrigen().getNombre() + "», de «" + otra.getEmpresa().getNombre()
						+ "». Revisá el número.");
			}
		});
	}

	private void guardar(Pago pago, Reparto reparto) {
		if (reparto.descartar()) {
			pago.descartar(pago.disponible());
		}
		pagos.guardar(pago);
	}

	@Override
	public void registrarCheque(Long empresaId, DatosDeCheque datos) {
		Empresa empresa = empresas.buscar(empresaId);
		LocalDate hoy = LocalDate.now();
		// Reduce la deuda desde que se registra, aunque se cobre después (RN-028 y RN-140).
		guardar(Cheque.recibir(empresa, datos.fecha(), datos.monto(),
				acreditar(empresaId, datos.reparto(), hoy), hoy, datos.nroCheque(), datos.cuitEmisor(),
				banco(datos.bancoOrigenId())), datos.reparto());
	}

	@Override
	@Transactional(readOnly = true)
	public Map<Long, Cheque> listarCheques() {
		Map<Long, Cheque> cheques = new LinkedHashMap<>();
		pagos.listarCheques().forEach((id, pago) -> cheques.put(id, (Cheque) pago));
		return cheques;
	}

	@Override
	public void depositarCheque(Long id, Long bancoId) {
		Banco banco = banco(bancoId);
		cambiar(id, cheque -> cheque.depositar(banco));
	}

	@Override
	public void entregarCheque(Long id, String destinatario, String motivo) {
		cambiar(id, cheque -> cheque.entregar(destinatario, motivo));
	}

	@Override
	public void volverChequeAPendiente(Long id) {
		cambiar(id, Cheque::volverAPendiente);
	}

	@Override
	public void rechazarCheque(Long id) {
		cambiar(id, cheque -> cheque.rechazar(LocalDate.now()));
	}

	@Override
	public void devolverCheque(Long id, String destinatario) {
		cambiar(id, cheque -> cheque.devolver(destinatario));
	}

	@Override
	@Transactional(readOnly = true)
	public Cheque proponerSinRechazo(Long id) {
		Cheque cheque = buscarCheque(id);
		return cheque.sinRechazo(loQueTodaviaSeDebe(cheque));
	}

	/** Lo que cubría el pago, sin lo que mientras tanto se pagó por otro medio (RF-019). */
	private List<Acreditacion> loQueTodaviaSeDebe(Pago pago) {
		List<Registrado> registrados = comprobantes.listar();
		List<Acreditacion> acreditaciones = new ArrayList<>();
		Map<Long, BigDecimal> saldos = new HashMap<>();
		pago.getAcreditaciones().forEach(anterior -> {
			// El dominio no tiene ids: cada comprobante se reconoce por su tipo y número.
			Registrado registrado = registrados.stream().filter(otro -> otro.comprobante().identificacion()
					.equals(anterior.getComprobante().identificacion())).findFirst().orElseThrow();
			BigDecimal saldo = saldos.computeIfAbsent(registrado.id(), id -> saldo(registrado));
			BigDecimal importe = anterior.getMontoAplicado().min(saldo);
			if (importe.signum() > 0) {
				registrado.comprobante().verificarCobro(registrado.empresa(), importe,
						registrado.cobros(LocalDate.now()), LocalDate.now());
				saldos.put(registrado.id(), saldo.subtract(importe));
				acreditaciones.add(new Acreditacion(registrado.comprobante(), importe, anterior.getFecha(),
						anterior.isEsAnticipo()));
			}
		});
		return acreditaciones;
	}

	@Override
	public void quitarRechazo(Long id) {
		pagos.actualizar(id, proponerSinRechazo(id));
	}

	private void cambiar(Long id, Consumer<Cheque> cambio) {
		Cheque cheque = buscarCheque(id);
		cambio.accept(cheque);
		pagos.actualizar(id, cheque);
	}

	private Cheque buscarCheque(Long id) {
		if (pagos.buscar(id).orElse(null) instanceof Cheque cheque) {
			return cheque;
		}
		throw new NoEncontradoException("El cheque no existe o fue eliminado. Actualizá el listado.");
	}

	private Banco banco(Long id) {
		return id == null ? null : bancos.buscar(id);
	}

	private List<Acreditacion> acreditar(Long empresaId, Reparto reparto, LocalDate fecha) {
		LocalDate hoy = LocalDate.now();
		List<Registrado> registrados = comprobantes.listar(empresaId);
		List<Acreditacion> acreditaciones = new ArrayList<>();
		// Primero las retenciones, que reducen lo que falta cobrar.
		reparto.retenciones().forEach((id, retencion) -> {
			comprobantes.registrarRetencion(empresaId, id, retencion);
			Comprobante comprobante = elegir(registrados, id).comprobante();
			comprobante.getRetenciones().add(new Retencion(retencion.nroCertificado(), retencion.importe(), hoy));
		});
		reparto.aplicaciones().forEach((id, importe) -> {
			Registrado registrado = elegir(registrados, id);
			registrado.comprobante().verificarCobro(registrado.empresa(), importe, registrado.cobros(hoy), hoy);
			acreditaciones.add(new Acreditacion(registrado.comprobante(), importe, fecha));
		});
		return acreditaciones;
	}

	private static Registrado elegir(List<Registrado> registrados, Long id) {
		return registrados.stream().filter(otro -> otro.id().equals(id)).findFirst()
				.orElseThrow(() -> new NoEncontradoException(
						"El comprobante no existe o fue eliminado. Actualizá el listado."));
	}

	@Override
	@Transactional(readOnly = true)
	public List<Anticipo> listarAnticipos(Long empresaId, Long comprobanteId) {
		List<Anticipo> anticipos = new ArrayList<>();
		conElMismoCuit(empresaId).forEach((otraId, otra) -> anticipos.addAll(anticiposDe(otraId, otra)));
		return anticipos;
	}

	/** Por id, y primero la empresa indicada. */
	private Map<Long, Empresa> conElMismoCuit(Long empresaId) {
		Empresa empresa = empresas.buscar(empresaId);
		Map<Long, Empresa> mismas = new LinkedHashMap<>();
		mismas.put(empresaId, empresa);
		empresas.listar().forEach((otraId, otra) -> {
			if (empresa.getCuit() != null && empresa.getCuit().equals(otra.getCuit())) {
				mismas.putIfAbsent(otraId, otra);
			}
		});
		return mismas;
	}

	private List<Anticipo> anticiposDe(Long empresaId, Empresa empresa) {
		List<Anticipo> anticipos = new ArrayList<>();
		BigDecimal efectivo = efectivoDe(empresaId).values().stream().map(Pago::disponible)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		if (efectivo.signum() > 0) {
			anticipos.add(new Anticipo(new Origen(null, empresaId), empresa, null, efectivo));
		}
		pagos.listar(empresaId).forEach((id, pago) -> {
			if (!(pago instanceof Efectivo) && pago.disponible().signum() > 0) {
				anticipos.add(new Anticipo(new Origen(id, empresaId), empresa, pago, pago.disponible()));
			}
		});
		return anticipos;
	}

	/** Por id, del cobro más antiguo al más reciente. */
	private Map<Long, Efectivo> efectivoDe(Long empresaId) {
		Map<Long, Efectivo> cobros = new LinkedHashMap<>();
		pagos.listar(empresaId).forEach((id, pago) -> {
			if (pago instanceof Efectivo cobro) {
				cobros.put(id, cobro);
			}
		});
		return cobros;
	}

	@Override
	public Optional<List<BigDecimal>> aplicarAnticipos(Long empresaId, Long comprobanteId, List<Uso> usos) {
		LocalDate hoy = LocalDate.now();
		Registrado registrado = elegir(comprobantes.listar(empresaId), comprobanteId);
		List<Anticipo> anticipos = listarAnticipos(empresaId, comprobanteId);
		usos.forEach(uso -> {
			BigDecimal disponible = anticipos.stream().filter(anticipo -> anticipo.origen().equals(uso.origen()))
					.map(Anticipo::disponible).findFirst().orElseThrow(() -> new NoEncontradoException(
							"Un anticipo ya no está disponible. Actualizá la pantalla."));
			if (uso.importe().compareTo(disponible) > 0) {
				throw new ReglaDeNegocioException("Elegiste más de lo disponible en uno de los anticipos. Revisá los importes.");
			}
		});
		List<BigDecimal> importes = usos.stream().map(Uso::importe).toList();
		BigDecimal total = importes.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal saldo = saldo(registrado);
		if (saldo.signum() > 0 && total.compareTo(saldo) > 0) {
			return Optional.of(Pago.proponerReparto(saldo, importes));
		}
		registrado.comprobante().verificarCobro(registrado.empresa(), total, registrado.cobros(hoy), hoy);
		usos.forEach(uso -> aplicar(uso.origen(), registrado.comprobante(), uso.importe(), hoy, true));
		return Optional.empty();
	}

	private void aplicar(Origen origen, Comprobante comprobante, BigDecimal importe, LocalDate desde,
			boolean esAnticipo) {
		if (origen.pagoId() != null) {
			Pago pago = buscarPago(origen.pagoId());
			pago.aplicar(comprobante, importe, desde, esAnticipo);
			pagos.actualizar(origen.pagoId(), pago);
			return;
		}
		// El saldo en efectivo se usa desde el cobro más antiguo.
		BigDecimal resto = importe;
		for (Map.Entry<Long, Efectivo> cobro : efectivoDe(origen.empresaId()).entrySet()) {
			BigDecimal parte = resto.min(cobro.getValue().disponible());
			if (parte.signum() > 0 && !cobro.getValue().getFechaPago().isAfter(desde)) {
				cobro.getValue().aplicar(comprobante, parte, desde, esAnticipo);
				pagos.actualizar(cobro.getKey(), cobro.getValue());
				resto = resto.subtract(parte);
			}
		}
		if (resto.signum() > 0) {
			throw new ReglaDeNegocioException("El importe supera el saldo en efectivo que había ese día. Revisalo.");
		}
	}

	@Override
	public void corregirAplicacion(Long empresaId, Long comprobanteId, Origen origen, LocalDate desde,
			boolean esAnticipo, BigDecimal importe) {
		Comprobante comprobante = elegir(comprobantes.listar(empresaId), comprobanteId).comprobante();
		quitar(origen, comprobante, desde, esAnticipo);
		if (importe.signum() != 0) {
			cubrir(origen, empresaId, comprobanteId, importe, desde, esAnticipo);
		}
	}

	@Override
	public void trasladarAplicacion(Long empresaId, Long comprobanteId, Origen origen, LocalDate desde,
			boolean esAnticipo, BigDecimal importe, TipoComprobante tipo, String nro) {
		Registrado registrado = elegir(comprobantes.listar(empresaId), comprobanteId);
		String identificacion = nro.strip().replaceFirst("^0+", "");
		Registrado destino = conElMismoCuit(empresaId).keySet().stream()
				.flatMap(otraId -> comprobantes.listar(otraId).stream())
				.filter(otro -> otro.comprobante().tipo() == tipo && identificacion.equals(otro.comprobante().getNro()))
				.findFirst().orElseThrow(() -> new NoEncontradoException(
						"No existe ese comprobante en la empresa ni en otras con el mismo CUIT. Revisá el número."));
		if (destino.id().equals(comprobanteId)) {
			throw new ReglaDeNegocioException("El pago ya está en ese comprobante. Elegí otro.");
		}
		BigDecimal resto = quitar(origen, registrado.comprobante(), desde, esAnticipo).subtract(importe);
		if (resto.signum() < 0) {
			throw new ReglaDeNegocioException("No se puede pasar más de lo que el pago cubre de este comprobante.");
		}
		cubrir(origen, destino.empresaId(), destino.id(), importe, desde, esAnticipo);
		if (resto.signum() > 0) {
			aplicar(origen, registrado.comprobante(), resto, desde, esAnticipo);
		}
	}

	/** Devuelve cuánto cubría. */
	private BigDecimal quitar(Origen origen, Comprobante comprobante, LocalDate desde, boolean esAnticipo) {
		Map<Long, Pago> deOrigen = new LinkedHashMap<>();
		if (origen.pagoId() == null) {
			deOrigen.putAll(efectivoDe(origen.empresaId()));
		} else {
			deOrigen.put(origen.pagoId(), buscarPago(origen.pagoId()));
		}
		BigDecimal quitado = BigDecimal.ZERO;
		for (Map.Entry<Long, Pago> pago : deOrigen.entrySet()) {
			if (!pago.getValue().estaVigente(LocalDate.now())) {
				throw new ReglaDeNegocioException("El pago está rechazado o cancelado, así que ya no cubre este comprobante.");
			}
			BigDecimal parte = pago.getValue().quitarAplicacion(comprobante, desde, esAnticipo);
			if (parte.signum() > 0) {
				pagos.actualizar(pago.getKey(), pago.getValue());
				quitado = quitado.add(parte);
			}
		}
		if (quitado.signum() == 0) {
			throw new NoEncontradoException("Ese pago ya no está aplicado al comprobante. Actualizá la pantalla.");
		}
		return quitado;
	}

	private void cubrir(Origen origen, Long empresaId, Long comprobanteId, BigDecimal importe, LocalDate desde,
			boolean esAnticipo) {
		LocalDate hoy = LocalDate.now();
		Registrado registrado = elegir(comprobantes.listar(empresaId), comprobanteId);
		registrado.comprobante().verificarCobro(registrado.empresa(), importe, registrado.cobros(hoy), hoy);
		aplicar(origen, registrado.comprobante(), importe, desde, esAnticipo);
	}

	private Pago buscarPago(Long id) {
		return pagos.buscar(id).orElseThrow(() -> new NoEncontradoException(
				"El pago no existe o fue eliminado. Actualizá la pantalla."));
	}

	@Override
	@Transactional(readOnly = true)
	public Detalle detallar(Long empresaId, Long comprobanteId) {
		Registrado registrado = elegir(comprobantes.listar(empresaId), comprobanteId);
		Map<Long, Empresa> todas = empresas.listar();
		Map<Origen, Map<LocalDate, List<Aplicado>>> enEfectivo = new LinkedHashMap<>();
		List<Aplicacion> aplicaciones = new ArrayList<>();
		registrado.pagos().forEach(aplicado -> {
			Long deEmpresaId = idDe(aplicado.pago().getEmpresa(), todas);
			LocalDate desde = aplicado.acreditacion().getFecha();
			if (aplicado.pago() instanceof Efectivo && aplicado.acreditacion().isEsAnticipo()) {
				enEfectivo.computeIfAbsent(new Origen(null, deEmpresaId), origen -> new TreeMap<>())
						.computeIfAbsent(desde, fecha -> new ArrayList<>()).add(aplicado);
			} else {
				aplicaciones.add(new Aplicacion(new Origen(aplicado.pagoId(), deEmpresaId), aplicado.pago().getEmpresa(),
						aplicado.pago(), aplicado.fecha(), desde, aplicado.acreditacion().getMontoAplicado(),
						aplicado.acreditacion().isEsAnticipo(), List.of()));
			}
		});
		enEfectivo.forEach((origen, porFecha) -> porFecha.forEach((desde, usados) -> aplicaciones.add(new Aplicacion(origen,
				todas.get(origen.empresaId()), null, desde, desde,
				usados.stream().map(usado -> usado.acreditacion().getMontoAplicado()).reduce(BigDecimal.ZERO, BigDecimal::add),
				true, aportes(origen.empresaId(), desde, usados)))));
		aplicaciones.sort(Comparator.comparing(Aplicacion::fecha));
		return new Detalle(registrado, aplicaciones);
	}

	private List<Aporte> aportes(Long empresaId, LocalDate desde, List<Aplicado> usados) {
		Map<Long, Efectivo> cobros = efectivoDe(empresaId);
		List<Efectivo> formaban = Efectivo.queFormabanElSaldo(List.copyOf(cobros.values()), desde);
		List<Aporte> aportes = new ArrayList<>();
		cobros.forEach((id, cobro) -> {
			BigDecimal aplicado = usados.stream().filter(usado -> usado.pagoId().equals(id))
					.map(usado -> usado.acreditacion().getMontoAplicado()).reduce(BigDecimal.ZERO, BigDecimal::add);
			if (aplicado.signum() > 0 || formaban.contains(cobro)) {
				aportes.add(new Aporte(id, cobro.getFechaPago(), cobro.getMonto(), cobro.aporteAlAnticipo(), aplicado));
			}
		});
		return aportes;
	}

	@Override
	@Transactional(readOnly = true)
	public Map<Long, Pago> listarConExcedente(Long empresaId) {
		Map<Long, Pago> conExcedente = new LinkedHashMap<>();
		pagos.listar(empresaId).forEach((id, pago) -> {
			if (pago.estaVigente(LocalDate.now()) && pago.disponible().add(pago.getMontoDescartado()).signum() > 0) {
				conExcedente.put(id, pago);
			}
		});
		return conExcedente;
	}

	@Override
	public void descartar(Long pagoId, BigDecimal importe) {
		Pago pago = buscarPago(pagoId);
		pago.descartar(importe);
		pagos.actualizar(pagoId, pago);
	}

	private static Long idDe(Empresa empresa, Map<Long, Empresa> todas) {
		return todas.entrySet().stream().filter(otra -> otra.getValue().esLaMismaQue(empresa)).findFirst().orElseThrow()
				.getKey();
	}

	@Override
	@Transactional(readOnly = true)
	public DetalleDePago detallarPago(Long pagoId) {
		Pago pago = buscarPago(pagoId);
		return new DetalleDePago(idDe(pago.getEmpresa(), empresas.listar()), pago);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<Long, DetalleDePago> listarPagos() {
		Map<Long, Empresa> todas = empresas.listar();
		Map<Long, DetalleDePago> detalles = new LinkedHashMap<>();
		pagos.listar().forEach((id, pago) -> detalles.put(id, new DetalleDePago(idDe(pago.getEmpresa(), todas), pago)));
		return detalles;
	}

	@Override
	public void corregirPago(Long pagoId, DatosDePago datos) {
		Pago pago = buscarPago(pagoId);
		pago.corregir(datos.fecha(), datos.monto(), datos.aplicaciones(), LocalDate.now(), datos.confirmada());
		if (pago instanceof Transferencia transferencia) {
			transferencia.cargarDatos(datos.nroOperacion(), banco(datos.bancoOrigenId()), banco(datos.bancoDestinoId()),
					datos.tipoCuenta());
			verificarQueNoSeRepita(pagoId, transferencia);
		} else if (pago instanceof Cheque cheque) {
			cheque.cargarDatos(datos.nroCheque(), datos.cuitEmisor(), banco(datos.bancoOrigenId()));
		}
		pagos.actualizar(pagoId, pago);
	}

	@Override
	public void eliminarPago(Long pagoId) {
		buscarPago(pagoId);
		pagos.eliminar(pagoId);
	}

	@Override
	public void cancelarTransferencia(Long pagoId) {
		Transferencia transferencia = buscarTransferencia(pagoId);
		transferencia.cancelar(LocalDate.now());
		pagos.actualizar(pagoId, transferencia);
	}

	@Override
	public void quitarCancelacion(Long pagoId) {
		Transferencia cancelada = buscarTransferencia(pagoId);
		Transferencia transferencia = cancelada.sinCancelacion(loQueTodaviaSeDebe(cancelada));
		verificarQueNoSeRepita(pagoId, transferencia);
		pagos.actualizar(pagoId, transferencia);
	}

	private Transferencia buscarTransferencia(Long id) {
		if (buscarPago(id) instanceof Transferencia transferencia) {
			return transferencia;
		}
		throw new NoEncontradoException("La transferencia no existe o fue eliminada. Actualizá la pantalla.");
	}
}
