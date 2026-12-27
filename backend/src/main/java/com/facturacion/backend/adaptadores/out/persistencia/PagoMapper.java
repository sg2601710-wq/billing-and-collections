package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Banco;
import com.facturacion.backend.dominio.Cheque;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Efectivo;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.Transferencia;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

final class PagoMapper {

	private PagoMapper() {
	}

	/** Recibe cómo encontrar las filas de los bancos y comprobantes, que en el dominio no tienen id. */
	static PagoEntity aEntidad(Long id, Long empresaId, Pago pago, Function<Banco, BancoEntity> bancos,
			Function<Comprobante, ComprobanteEntity> comprobantes) {
		PagoEntity entidad = switch (pago) {
			case Efectivo efectivo -> new EfectivoEntity();
			case Transferencia transferencia -> new TransferenciaEntity(transferencia.getNroOperacion(),
					bancos.apply(transferencia.getBancoOrigen()), bancos.apply(transferencia.getBancoDestino()),
					transferencia.getTipoCuenta(), transferencia.getFechaCancelacion());
			case Cheque cheque -> new ChequeEntity(cheque.getNroCheque(), cheque.getCuitEmisor(),
					bancos.apply(cheque.getBancoOrigen()), cheque.getEstadoCheque(),
					cheque.getBancoDestino() == null ? null : bancos.apply(cheque.getBancoDestino()),
					cheque.getDestinatario(), cheque.getMotivoEntrega(), cheque.getFechaRechazo());
			default -> throw new IllegalArgumentException("Tipo de pago desconocido: " + pago.getClass());
		};
		entidad.setId(id);
		entidad.setEmpresaId(empresaId);
		entidad.setFechaPago(pago.getFechaPago());
		entidad.setFechaRegistro(pago.getFechaRegistro());
		entidad.setMonto(pago.getMonto());
		entidad.setMontoDescartado(pago.getMontoDescartado());
		entidad.setAcreditaciones(new ArrayList<>(pago.getAcreditaciones().stream()
				.map(acreditacion -> AcreditacionMapper.aEntidad(acreditacion,
						comprobantes.apply(acreditacion.getComprobante())))
				.toList()));
		return entidad;
	}

	static Pago aDominio(PagoEntity entidad, Empresa empresa) {
		Map<Long, Comprobante> comprobantes = new HashMap<>();
		List<Acreditacion> acreditaciones = entidad.getAcreditaciones().stream()
				.map(fila -> AcreditacionMapper.aDominio(fila, comprobantes.computeIfAbsent(
						fila.comprobante().getId(), id -> ComprobanteMapper.aDominio(fila.comprobante()))))
				.toList();
		return switch (entidad) {
			case EfectivoEntity fila -> new Efectivo(empresa, fila.getFechaPago(), fila.getMonto(),
					fila.getFechaRegistro(), fila.getMontoDescartado(), acreditaciones);
			case TransferenciaEntity fila -> {
				Transferencia transferencia = new Transferencia(empresa, fila.getFechaPago(), fila.getMonto(),
						fila.getFechaRegistro(), fila.getMontoDescartado(), acreditaciones, fila.getNroOperacion(),
						BancoMapper.aDominio(fila.getBancoOrigen()), BancoMapper.aDominio(fila.getBancoDestino()),
						fila.getTipoCuenta());
				transferencia.setFechaCancelacion(fila.getFechaCancelacion());
				yield transferencia;
			}
			case ChequeEntity fila -> {
				Cheque cheque = new Cheque(empresa, fila.getFechaPago(), fila.getMonto(), fila.getFechaRegistro(),
						fila.getMontoDescartado(), acreditaciones, fila.getNroCheque(), fila.getCuitEmisor(),
						BancoMapper.aDominio(fila.getBancoOrigen()), fila.getEstadoCheque());
				if (fila.getBancoDestino() != null) {
					cheque.setBancoDestino(BancoMapper.aDominio(fila.getBancoDestino()));
				}
				cheque.setDestinatario(fila.getDestinatario());
				cheque.setMotivoEntrega(fila.getMotivoEntrega());
				cheque.setFechaRechazo(fila.getFechaRechazo());
				yield cheque;
			}
			default -> throw new IllegalArgumentException("Tipo de pago desconocido: " + entidad.getClass());
		};
	}
}
