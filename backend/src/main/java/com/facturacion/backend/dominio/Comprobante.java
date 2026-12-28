package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class Comprobante {

	private String nro;
	private BigDecimal montoTotal;
	private String descripcion;
	private LocalDate fechaEmision;
	private String cuitEmpresa;
	private String nombreEmpresa;
	private YearMonth periodo;
	private LocalDate fechaInicioDeuda;
	private LocalDate fechaInicioPlazo;
	/** Nota interna, opcional (RF-017). */
	private String observacion;
	private boolean constanciaRecibida;
	private boolean excluidoAvisoDiferencias;
	private BigDecimal diferenciaAceptada = BigDecimal.ZERO;
	private List<Retencion> retenciones = new ArrayList<>();
	private List<ArchivoPDF> archivosPDF = new ArrayList<>();
	private List<EnvioPDF> enviosPDF = new ArrayList<>();

	/** Solo el total final se redondea, con la mitad hacia arriba (RNF-08). */
	static BigDecimal aCentavos(BigDecimal importe) {
		return importe.setScale(2, RoundingMode.HALF_UP);
	}

	public void setMontoTotal(BigDecimal montoTotal) {
		this.montoTotal = montoTotal == null ? null : aCentavos(montoTotal);
	}

	static Comprobante nuevo(TipoComprobante tipo) {
		return tipo == TipoComprobante.FACTURA ? new Factura() : new Recibo();
	}

	public abstract TipoComprobante tipo();

	/** El neto de una factura, que calcula su total con IVA, o el total de un recibo. */
	public abstract void cargarMonto(BigDecimal monto);

	/** Carga los importes finales. El neto es solo de las facturas. */
	protected abstract void cargarMontos(BigDecimal sinIva, BigDecimal total);

	public void setObservacion(String observacion) {
		this.observacion = observacion == null || observacion.isBlank() ? null : observacion.strip();
	}

	/** Por ejemplo, «la factura 6261». */
	public String identificacion() {
		return (tipo() == TipoComprobante.FACTURA ? "la factura " : "el recibo ") + nro;
	}

	/**
	 * Completa o corrige los datos. Puede quedar incompleto. Al recibir su número conserva el nombre y el CUIT que la
	 * empresa tiene en ese momento (RF-006).
	 */
	public void modificar(Empresa empresa, String nro, LocalDate fechaEmision, String descripcion, BigDecimal sinIva,
			BigDecimal total, LocalDate hoy) {
		boolean sumaDeuda = fechaInicioDeuda != null;
		if (fechaEmision == null) {
			throw new ReglaDeNegocioException("Indicá la fecha de emisión.");
		}
		Fechas.verificarAnio(fechaEmision.getYear());
		if ((sinIva != null && sinIva.signum() <= 0) || (total != null && total.signum() <= 0)) {
			throw new ReglaDeNegocioException("El importe tiene que ser mayor que cero.");
		}
		cargarNumero(empresa, nro, hoy);
		cargarMontos(sinIva, total);
		if (sumaDeuda && montoTotal == null) {
			throw new ReglaDeNegocioException("Ya suma deuda, así que no puede quedar sin importe. Ingresá el correcto.");
		}
		this.descripcion = descripcion == null || descripcion.isBlank() ? null : descripcion.strip();
		if (sumaDeuda && !fechaEmision.equals(this.fechaEmision)) {
			// Corregir la emisión después de completarlo cambia desde cuándo se debe y cuándo vence (RF-007).
			fechaInicioDeuda = fechaEmision;
			fechaInicioPlazo = fechaEmision;
		}
		this.fechaEmision = fechaEmision;
		iniciarDeudaSiSeCompleto(hoy);
	}

	private void cargarNumero(Empresa empresa, String numero, LocalDate hoy) {
		if (numero == null || numero.isBlank()) {
			if (fechaInicioDeuda != null) {
				throw new ReglaDeNegocioException("Ya suma deuda, así que no puede quedar sin número. Ingresá el correcto.");
			}
			nro = null;
			nombreEmpresa = null;
			cuitEmpresa = null;
			fechaInicioPlazo = null;
			return;
		}
		if (!numero.strip().matches("0*[1-9]\\d*")) {
			throw new ReglaDeNegocioException("El número lleva solo cifras, por ejemplo 6261.");
		}
		if (nro == null) {
			nombreEmpresa = empresa.getNombre();
			cuitEmpresa = empresa.getCuit();
			if (tipo() == TipoComprobante.FACTURA) {
				fechaInicioPlazo = hoy;
			}
		}
		// Sin ceros a la izquierda, para reconocer el mismo número escrito de dos maneras.
		nro = numero.strip().replaceFirst("^0+", "");
	}

	/** Carga el CUIT que faltaba cuando recibió su número. Devuelve si con eso quedó completo. */
	public boolean completarCuit(String cuit, LocalDate hoy) {
		if (nro == null || cuitEmpresa != null || cuit == null) {
			return false;
		}
		cuitEmpresa = cuit;
		iniciarDeudaSiSeCompleto(hoy);
		return estaCompleto();
	}

	/** Suma deuda desde que se completa por primera vez (RN-098). El plazo del recibo empieza ese día (RN-101). */
	private void iniciarDeudaSiSeCompleto(LocalDate hoy) {
		if (fechaInicioDeuda == null && estaCompleto()) {
			fechaInicioDeuda = hoy;
			if (fechaInicioPlazo == null) {
				fechaInicioPlazo = hoy;
			}
		}
	}

	private boolean estaCompleto() {
		return nro != null && cuitEmpresa != null && montoTotal != null && descripcion != null;
	}

	/** Lo que falta para completarlo. Hasta que tiene número, los datos de la empresa son los actuales. */
	public List<String> datosFaltantes(Empresa empresa) {
		List<String> faltantes = new ArrayList<>();
		if (nro == null) {
			faltantes.add(tipo() == TipoComprobante.FACTURA ? "número de ARCA" : "número de recibo");
		}
		if ((nro == null ? empresa.getCuit() : cuitEmpresa) == null) {
			faltantes.add("CUIT de la empresa");
		}
		if (montoTotal == null) {
			faltantes.add("importe");
		}
		if (descripcion == null) {
			faltantes.add("descripción");
		}
		return faltantes;
	}
}
