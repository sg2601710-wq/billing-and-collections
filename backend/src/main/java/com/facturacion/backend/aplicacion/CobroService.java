package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Banco;
import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Efectivo;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.dominio.Transferencia;
import com.facturacion.backend.puertos.in.GestionarBancos;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarComprobantes.Registrado;
import com.facturacion.backend.puertos.in.GestionarEmpresas;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.in.RegistrarCobros;
import com.facturacion.backend.puertos.out.PagoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
		pagos.guardar(Efectivo.recibir(empresa, datos.fecha(), datos.monto(),
				acreditar(empresaId, datos.aplicaciones(), datos.fecha()), LocalDate.now()));
	}

	@Override
	public void registrarTransferencia(Long empresaId, DatosDeTransferencia datos) {
		Empresa empresa = empresas.buscar(empresaId);
		LocalDate hoy = LocalDate.now();
		// Reduce la deuda desde que se registra, aunque tenga una fecha anterior (RN-177).
		Transferencia transferencia = Transferencia.recibir(empresa, datos.fecha(), datos.monto(),
				acreditar(empresaId, datos.aplicaciones(), hoy), hoy, datos.nroOperacion(),
				banco(datos.bancoOrigenId()), banco(datos.bancoDestinoId()), datos.tipoCuenta());
		pagos.listarPorNumeroDeOperacion(transferencia.getNroOperacion()).values().forEach(pago -> {
			if (pago instanceof Transferencia otra && transferencia.seRepiteCon(otra)) {
				throw new ReglaDeNegocioException("Ya registraste la transferencia " + otra.getNroOperacion() + " del banco «"
						+ otra.getBancoOrigen().getNombre() + "», de «" + otra.getEmpresa().getNombre()
						+ "». Revisá el número.");
			}
		});
		pagos.guardar(transferencia);
	}

	@Override
	public void registrarCheque(Long empresaId, DatosDeCheque datos) {
		Empresa empresa = empresas.buscar(empresaId);
		LocalDate hoy = LocalDate.now();
		// Reduce la deuda desde que se registra, aunque se cobre después (RN-028 y RN-140).
		pagos.guardar(Cheque.recibir(empresa, datos.fecha(), datos.monto(),
				acreditar(empresaId, datos.aplicaciones(), hoy), hoy, datos.nroCheque(), datos.cuitEmisor(),
				banco(datos.bancoOrigenId())));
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
		List<Registrado> registrados = comprobantes.listar();
		List<Acreditacion> acreditaciones = new ArrayList<>();
		// shortcut: supone una sola acreditación por comprobante, hasta que se apliquen anticipos (etapa 4).
		cheque.getAcreditaciones().forEach(anterior -> {
			// El dominio no tiene ids: cada comprobante se reconoce por su tipo y número.
			Registrado registrado = registrados.stream().filter(otro -> otro.comprobante().identificacion()
					.equals(anterior.getComprobante().identificacion())).findFirst().orElseThrow();
			BigDecimal importe = anterior.getMontoAplicado().min(saldo(registrado));
			if (importe.signum() > 0) {
				registrado.comprobante().verificarCobro(registrado.empresa(), importe,
					registrado.cobros(LocalDate.now()), LocalDate.now());
				acreditaciones.add(new Acreditacion(registrado.comprobante(), importe, anterior.getFecha()));
			}
		});
		return cheque.sinRechazo(acreditaciones);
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

	private List<Acreditacion> acreditar(Long empresaId, Map<Long, BigDecimal> aplicaciones, LocalDate fecha) {
		List<Registrado> registrados = comprobantes.listar(empresaId);
		List<Acreditacion> acreditaciones = new ArrayList<>();
		aplicaciones.forEach((id, importe) -> {
			Registrado registrado = registrados.stream()
					.filter(otro -> otro.id().equals(id)).findFirst()
					.orElseThrow(() -> new NoEncontradoException(
							"Un comprobante del reparto no existe o fue eliminado. Actualizá el listado."));
			registrado.comprobante().verificarCobro(registrado.empresa(), importe,
					registrado.cobros(LocalDate.now()), LocalDate.now());
			acreditaciones.add(new Acreditacion(registrado.comprobante(), importe, fecha));
		});
		return acreditaciones;
	}
}
