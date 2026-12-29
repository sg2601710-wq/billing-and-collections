package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.Retencion;
import com.facturacion.backend.dominio.TipoComprobante;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public interface GestionarComprobantes {

	record Registrado(Long id, Long empresaId, Empresa empresa, Long servicioId, String servicio,
			Comprobante comprobante, List<Aplicado> pagos) {

		/** Lo que reducía la deuda al cierre de ese día, sin los cheques rechazados ni las transferencias canceladas. */
		public List<Acreditacion> cobros(LocalDate cierre) {
			return aplicados(cierre).map(Aplicado::acreditacion).toList();
		}

		/** La del pago o la retención que completó el saldo (RN-141). Vacía si no tenía pagos. */
		public Optional<LocalDate> fechaDelUltimoPago(LocalDate cierre) {
			return Stream.concat(aplicados(cierre).map(Aplicado::fecha), comprobante.getRetenciones().stream()
					.map(Retencion::getFecha).filter(fecha -> !fecha.isAfter(cierre))).max(Comparator.naturalOrder());
		}

		/** Los pagos que reducían la deuda al cierre de ese día. */
		public Stream<Aplicado> aplicados(LocalDate cierre) {
			return pagos.stream().filter(aplicado -> aplicado.pago().estaVigente(cierre)
					&& !aplicado.acreditacion().getFecha().isAfter(cierre));
		}
	}

	/** Un pago y la parte que se aplicó al comprobante. */
	record Aplicado(Long pagoId, Pago pago, Acreditacion acreditacion) {

		/** La que se muestra: la del pago o, en un anticipo, la del día en que se aplicó (RN-153). */
		public LocalDate fecha() {
			return acreditacion.isEsAnticipo() ? acreditacion.getFecha() : pago.getFechaPago();
		}
	}

	/** El número de certificado puede faltar. Sin confirmar, avisa si parece repetida o si supera el saldo. */
	record DatosDeRetencion(String nroCertificado, BigDecimal importe, boolean confirmada) {
	}

	/** Lo que debía la empresa al cierre de un día. El anticipo no se descuenta del saldo (RN-151). */
	record Deuda(Long empresaId, Empresa empresa, BigDecimal saldo, BigDecimal vencido, BigDecimal anticipo,
			List<Registrado> comprobantes) {
	}

	/** Puede haber datos sin completar. Sin total, el de una factura se calcula con el IVA. Los recibos no tienen neto. */
	record Datos(String nro, LocalDate fechaEmision, String descripcion, BigDecimal montoSinIva,
			BigDecimal montoTotal, String observacion) {
	}

	/** Los de todas las empresas, por fecha de emisión y nombre de la empresa. */
	List<Registrado> listar();

	/** Los de la empresa, por fecha de emisión. */
	List<Registrado> listar(Long empresaId);

	Registrado buscar(Long empresaId, Long id);

	/** Con todos los comprobantes que ya sumaban deuda ese día, también los pagados (RF-015). */
	Deuda consultarDeuda(Long empresaId, LocalDate cierre);

	/** De las empresas que debían algo al cierre de ese día (RF-034). */
	List<Deuda> listarDeudas(LocalDate cierre);

	/** De las empresas que hoy tienen deuda vencida, solo con los comprobantes vencidos (RF-025). */
	List<Deuda> listarVencidas();

	/** Genera el comprobante de un trabajo eventual. Se puede completar después. */
	Registrado generarEventual(Long empresaId, Long servicioId, TipoComprobante tipo, Datos datos);

	/** Completa o corrige el comprobante y lo devuelve como quedó. */
	Registrado modificar(Long empresaId, Long servicioId, Long id, Datos datos);

	/**
	 * Lo que cubrían sus pagos queda disponible. El efectivo que solo cubría este comprobante se elimina con él (RF-009).
	 */
	void eliminar(Long empresaId, Long servicioId, Long id);

	/**
	 * Lo pasa a otra empresa o a otro servicio, con sus pagos y PDF. Un trabajo eventual pasa entero, así que no lleva
	 * servicio de destino (RF-004 y RF-028).
	 */
	void reasignar(Long empresaId, Long id, Long empresaDestinoId, Long servicioDestinoId, boolean confirmada);

	void registrarRetencion(Long empresaId, Long id, DatosDeRetencion datos);

	/** El índice es su lugar en la lista del comprobante. El importe original comprueba que siga siendo esa. */
	void corregirRetencion(Long empresaId, Long id, int indice, BigDecimal original, DatosDeRetencion datos);

	void eliminarRetencion(Long empresaId, Long id, int indice, BigDecimal original);

	/** Pasa toda la retención o una parte a otro comprobante, que puede ser de otra empresa (RF-023). */
	void trasladarRetencion(Long empresaId, Long id, int indice, BigDecimal original, TipoComprobante tipo, String nro,
			BigDecimal importe, boolean confirmada);

	/** Da por pagado un faltante de hasta $5 (RF-024). */
	void aceptarDiferencia(Long empresaId, Long id);

	void quitarDiferencia(Long empresaId, Long id);

	/** Lo quita del aviso de diferencias de honorarios, o lo vuelve a incluir (RF-030). */
	void avisarDiferencia(Long empresaId, Long id, boolean avisar);
}
