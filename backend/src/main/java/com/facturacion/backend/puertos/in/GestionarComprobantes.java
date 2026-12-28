package com.facturacion.backend.puertos.in;

import com.facturacion.backend.dominio.Acreditacion;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.TipoComprobante;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface GestionarComprobantes {

	record Registrado(Long id, Long empresaId, Empresa empresa, Long servicioId, String servicio,
			Comprobante comprobante, List<Aplicado> pagos) {

		/** Lo que reduce la deuda, sin los cheques rechazados ni las transferencias canceladas. */
		public List<Acreditacion> cobros() {
			return pagos.stream().filter(aplicado -> aplicado.pago().estaVigente()).map(Aplicado::acreditacion).toList();
		}
	}

	/** Un pago y la parte que se aplicó al comprobante. */
	record Aplicado(Pago pago, Acreditacion acreditacion) {
	}

	/** Puede haber datos sin completar. Sin total, el de una factura se calcula con el IVA. Los recibos no tienen neto. */
	record Datos(String nro, LocalDate fechaEmision, String descripcion, BigDecimal montoSinIva,
			BigDecimal montoTotal, String observacion) {
	}

	/** Los de todas las empresas, por fecha de emisión y nombre de la empresa. */
	List<Registrado> listar();

	/** Genera el comprobante de un trabajo eventual. Se puede completar después. */
	Registrado generarEventual(Long empresaId, Long servicioId, TipoComprobante tipo, Datos datos);

	/** Completa o corrige el comprobante y lo devuelve como quedó. */
	Registrado modificar(Long empresaId, Long servicioId, Long id, Datos datos);

	void eliminar(Long empresaId, Long servicioId, Long id);
}
