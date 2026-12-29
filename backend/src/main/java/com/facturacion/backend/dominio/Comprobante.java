package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class Comprobante {

	/**
	 * Orden en que se propone cobrarlos: primero la emisión más antigua. En la misma fecha, las facturas y después el
	 * menor número (RF-016).
	 */
	public static final Comparator<Comprobante> PRIORIDAD_DE_COBRO = Comparator.comparing(Comprobante::getFechaEmision)
			.thenComparing(comprobante -> comprobante.tipo() != TipoComprobante.FACTURA)
			.thenComparing(comprobante -> new BigInteger(comprobante.getNro()));

	private static final int DIAS_DE_PLAZO = 30;
	private static final BigDecimal MAYOR_DIFERENCIA_ACEPTABLE = new BigDecimal("5");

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
	/** Entra al aviso cuando se carga un ajuste atrasado que cambia el honorario de su mes. Se puede quitar (RF-030). */
	private boolean excluidoAvisoDiferencias = true;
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

	/** Lo que falta para llegar al honorario: el neto en una factura o el total en un recibo (RN-159 y RN-163). */
	public abstract BigDecimal diferenciaCon(BigDecimal honorario);

	/** Carga los importes finales. El neto es solo de las facturas. */
	protected abstract void cargarMontos(BigDecimal sinIva, BigDecimal total);

	public void setObservacion(String observacion) {
		this.observacion = observacion == null || observacion.isBlank() ? null : observacion.strip();
	}

	/** Por ejemplo, «la factura 6261». */
	public String identificacion() {
		return (tipo() == TipoComprobante.FACTURA ? "la factura " : "el recibo ") + (nro == null ? "sin número" : nro);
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

	/** Pasa a la empresa indicada, también en las consultas de fechas anteriores. Conserva pagos y PDF (RF-028). */
	public void reasignar(Empresa destino, LocalDate hoy) {
		if (nro == null) {
			return;
		}
		if (destino.getCuit() == null && fechaInicioDeuda != null) {
			throw new ReglaDeNegocioException("«" + destino.getNombre() + "» no tiene CUIT. Cargalo antes de reasignar.");
		}
		nombreEmpresa = destino.getNombre();
		cuitEmpresa = destino.getCuit();
		iniciarDeudaSiSeCompleto(hoy);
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

	/**
	 * Lo que se debe al cierre de ese día: el total menos lo cobrado y lo retenido (decisión 004). Los cobros son los que
	 * contaban ese día. La diferencia aceptada solo cubre el último faltante: si se quita un pago, vuelve toda la deuda.
	 */
	public BigDecimal saldo(List<Acreditacion> cobros, LocalDate cierre) {
		BigDecimal faltante = faltante(cobros, cierre);
		return faltante.compareTo(diferenciaAceptada) <= 0 ? BigDecimal.ZERO : faltante;
	}

	private BigDecimal faltante(List<Acreditacion> cobros, LocalDate cierre) {
		return montoTotal.subtract(Acreditacion.sumar(cobros)).subtract(retenido(cierre)).max(BigDecimal.ZERO);
	}

	public BigDecimal retenido(LocalDate cierre) {
		return retenciones.stream().filter(retencion -> !retencion.getFecha().isAfter(cierre))
				.map(Retencion::getImporte).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	/** Lo cobrado por encima del total, por ejemplo después de corregirlo (RF-024). */
	public BigDecimal excedenteDeCobros(List<Acreditacion> cobros) {
		return Acreditacion.sumar(cobros).subtract(montoTotal).max(BigDecimal.ZERO);
	}

	/** La parte de las retenciones que no hizo falta. Cubre sola un aumento posterior del total (RF-023). */
	public BigDecimal excedenteDeRetenciones(List<Acreditacion> cobros, LocalDate cierre) {
		BigDecimal sinCobrar = montoTotal.subtract(Acreditacion.sumar(cobros)).max(BigDecimal.ZERO);
		return retenido(cierre).subtract(sinCobrar).max(BigDecimal.ZERO);
	}

	/** Un faltante de hasta $5 que quedó después de cobrar (RF-024). */
	public boolean admiteAceptarDiferencia(List<Acreditacion> cobros, LocalDate hoy) {
		return (!cobros.isEmpty() || !retenciones.isEmpty()) && saldo(cobros, hoy).signum() > 0
				&& saldo(cobros, hoy).compareTo(MAYOR_DIFERENCIA_ACEPTABLE) <= 0;
	}

	public void aceptarDiferencia(List<Acreditacion> cobros, LocalDate hoy) {
		if (montoTotal == null || !admiteAceptarDiferencia(cobros, hoy)) {
			throw new ReglaDeNegocioException("Solo se puede aceptar un faltante de hasta $5 después de un cobro.");
		}
		diferenciaAceptada = faltante(cobros, hoy);
	}

	/** El faltante vuelve a quedar pendiente. */
	public void quitarDiferencia() {
		diferenciaAceptada = BigDecimal.ZERO;
	}

	/** Sin confirmar, avisa si parece repetida o si supera el saldo (RF-023). */
	public void agregarRetencion(Retencion retencion, List<Acreditacion> cobros, LocalDate hoy, boolean confirmada) {
		agregarRetencion(retenciones.size(), retencion, cobros, hoy, confirmada);
	}

	/** Conserva la fecha en que se registró. */
	public void corregirRetencion(int indice, String nroCertificado, BigDecimal importe, List<Acreditacion> cobros,
			LocalDate hoy, boolean confirmada) {
		Retencion anterior = retenciones.remove(indice);
		agregarRetencion(indice, new Retencion(nroCertificado, importe, anterior.getFecha()), cobros, hoy, confirmada);
	}

	private void agregarRetencion(int indice, Retencion retencion, List<Acreditacion> cobros, LocalDate hoy,
			boolean confirmada) {
		if (!estaCompleto()) {
			throw new ReglaDeNegocioException("Antes de registrar una retención, completá los datos del comprobante.");
		}
		Pago.verificarImporte(retencion.getImporte());
		String nro = retencion.getNroCertificado();
		retencion.setNroCertificado(nro == null || nro.isBlank() ? null : nro.strip());
		if (!confirmada) {
			if (retenciones.stream().anyMatch(retencion::pareceRepetida)) {
				throw new ReglaDeNegocioException("Ya hay una retención igual en este comprobante. ¿Es otra distinta?", true);
			}
			if (retencion.getImporte().compareTo(saldo(cobros, hoy)) > 0) {
				throw new ReglaDeNegocioException(
						"La retención supera lo que falta pagar. Lo que sobra queda registrado en este comprobante.", true);
			}
		}
		retenciones.add(indice, retencion);
	}

	/**
	 * Situación al cierre de ese día. Vacío si todavía no sumaba deuda. Un cobro anterior a completarlo la adelanta
	 * (RF-008).
	 */
	public Optional<EstadoComprobante> estado(List<Acreditacion> cobros, LocalDate cierre) {
		if (fechaInicioDeuda == null || (fechaInicioDeuda.isAfter(cierre) && cobros.isEmpty())) {
			return Optional.empty();
		}
		if (saldo(cobros, cierre).signum() == 0) {
			return Optional.of(EstadoComprobante.PAGADO);
		}
		return Optional.of(cierre.isAfter(vencimiento()) ? EstadoComprobante.VENCIDO : EstadoComprobante.PENDIENTE);
	}

	/** A los 30 días corridos (RN-064). Solo si ya empezó el plazo. */
	public LocalDate vencimiento() {
		return fechaInicioPlazo.plusDays(DIAS_DE_PLAZO);
	}

	/** Comprueba que se le pueda aplicar ese importe, además de lo ya cobrado. */
	public void verificarCobro(Empresa empresa, BigDecimal importe, List<Acreditacion> cobros, LocalDate hoy) {
		if (!datosFaltantes(empresa).isEmpty()) {
			throw new ReglaDeNegocioException("Hay un comprobante sin completar en el reparto. Completá primero sus datos.");
		}
		Pago.verificarImporte(importe);
		if (importe.compareTo(saldo(cobros, hoy)) > 0) {
			throw new ReglaDeNegocioException("Revisá el reparto: " + identificacion() + " debe menos que lo aplicado.");
		}
	}

	/** Comprueba que una corrección siga siendo compatible con lo ya cobrado o retenido. */
	public void verificarCorreccion(List<Acreditacion> cobros) {
		if (descripcion == null && (!cobros.isEmpty() || !retenciones.isEmpty())) {
			throw new ReglaDeNegocioException("Tiene pagos, así que no puede quedar sin descripción.");
		}
	}

	/** El único que se puede abrir y enviar (RF-013). */
	public Optional<ArchivoPDF> pdfActual() {
		return archivosPDF.isEmpty() ? Optional.empty() : Optional.of(archivosPDF.getLast());
	}

	/** Si ya tenía uno lo reemplaza, y el nuevo queda pendiente de envío (RF-013). */
	public void adjuntarPdf(String nombre, LocalDateTime ahora) {
		if (nombre == null || nombre.isBlank()) {
			throw new ReglaDeNegocioException("El archivo no tiene nombre. Elegí otro.");
		}
		archivosPDF.add(new ArchivoPDF(nombre.replaceAll("\\p{Cntrl}", "").strip(), ahora));
	}

	/**
	 * Los que cuentan para saber si está enviado: del PDF actual y a la empresa actual. Una marca externa sin PDF vale
	 * hasta que se reemplace el primero.
	 */
	public List<EnvioPDF> enviosVigentes() {
		List<EnvioPDF> vigentes = new ArrayList<>();
		for (EnvioPDF envio : enviosPDF) {
			if (esReapertura(envio)) {
				vigentes.clear();
			} else if (envio.getArchivoPDF() == null ? archivosPDF.size() <= 1
					: envio.getArchivoPDF() == archivosPDF.getLast()) {
				vigentes.add(envio);
			}
		}
		return vigentes;
	}

	private static boolean esReapertura(EnvioPDF envio) {
		return !envio.isFueEnviado() && envio.getEmail() == null;
	}

	/** Las direcciones que siguen sin recibirlo, con el último motivo (RN-125 y RN-127). */
	public Map<String, String> correosFallidos() {
		Map<String, String> fallidos = new LinkedHashMap<>();
		List<EnvioPDF> vigentes = enviosVigentes();
		vigentes.stream().filter(envio -> !envio.isFueEnviado())
				.forEach(envio -> fallidos.put(envio.getEmail(), envio.getMotivoFallo()));
		vigentes.stream().filter(EnvioPDF::isFueEnviado).forEach(envio -> fallidos.remove(envio.getEmail()));
		return fallidos;
	}

	public boolean estaEnviado() {
		return enviosVigentes().stream().anyMatch(EnvioPDF::isFueEnviado) && correosFallidos().isEmpty();
	}

	/** Los fallidos o, si todavía no se envió, todos los contactos (RN-121 y RN-126). */
	public List<String> destinatariosPropuestos(Empresa empresa) {
		Map<String, String> fallidos = correosFallidos();
		return empresa.getEmails().stream()
				.filter(email -> fallidos.isEmpty() ? !estaEnviado() : fallidos.containsKey(email)).toList();
	}

	/** Comprueba que se pueda enviar a esas direcciones desde el sistema (RF-013). */
	public void verificarEnvio(Empresa empresa, Collection<String> emails) {
		if (!datosFaltantes(empresa).isEmpty()) {
			throw new ReglaDeNegocioException("Antes de enviarlo, completá los datos del comprobante.");
		}
		if (archivosPDF.isEmpty()) {
			throw new ReglaDeNegocioException("Falta adjuntar el PDF. Adjuntalo y volvé a enviar.");
		}
		if (empresa.getEmails().isEmpty()) {
			throw new ReglaDeNegocioException("«" + empresa.getNombre()
					+ "» no tiene correos. Cargalos en Empresas, o enviá el PDF por fuera del sistema y marcalo como enviado.");
		}
		if (estaEnviado()) {
			throw new ReglaDeNegocioException("Ya está enviado. Si te piden otra copia, mandala por fuera del sistema.");
		}
		if (emails.isEmpty()) {
			throw new ReglaDeNegocioException("Elegí al menos un correo.");
		}
		if (!empresa.getEmails().containsAll(emails)) {
			throw new ReglaDeNegocioException("Los correos de la empresa cambiaron. Actualizá la pantalla.");
		}
	}

	/** @param motivoFallo falta si se envió bien */
	public void registrarEnvio(ArchivoPDF archivo, String email, String motivoFallo, LocalDateTime ahora) {
		enviosPDF.add(new EnvioPDF(archivo, motivoFallo == null, ahora, motivoFallo, false, email));
	}

	/** Si hay fallos se resuelve cada dirección. Si no, se marca el comprobante entero, sin dirección (RF-013). */
	public void marcarEnvioExterno(String email, LocalDateTime ahora) {
		if (estaEnviado()) {
			throw new ReglaDeNegocioException("Ya figura como enviado. Actualizá la pantalla.");
		}
		Map<String, String> fallidos = correosFallidos();
		if (fallidos.isEmpty() ? email != null : !fallidos.containsKey(email)) {
			throw new ReglaDeNegocioException("El envío cambió. Actualizá la pantalla.");
		}
		enviosPDF.add(new EnvioPDF(pdfActual().orElse(null), true, ahora, null, true, email));
	}

	/** Lo que la marca había resuelto vuelve a quedar pendiente. */
	public void quitarEnvioExterno(String email) {
		List<EnvioPDF> marcas = enviosVigentes().stream()
				.filter(envio -> envio.isEsExterno() && Objects.equals(envio.getEmail(), email)).toList();
		if (marcas.isEmpty()) {
			throw new ReglaDeNegocioException("Esa marca ya no está. Actualizá la pantalla.");
		}
		enviosPDF.removeAll(marcas);
	}

	/**
	 * Al cambiar de empresa queda pendiente para los contactos de la nueva, y conserva el historial (RF-013). Se anota
	 * como un envío sin dirección que no salió.
	 */
	public void reabrirEnvio(LocalDateTime ahora) {
		if (!enviosVigentes().isEmpty()) {
			enviosPDF.add(new EnvioPDF(null, false, ahora, "Cambió la empresa", false, null));
		}
	}

	/** Pasa lo pendiente a la dirección corregida (RN-129). Devuelve si tenía algo pendiente con la anterior. */
	public boolean corregirCorreo(String anterior, String nuevo) {
		if (!correosFallidos().containsKey(anterior)) {
			return false;
		}
		enviosVigentes().stream().filter(envio -> !envio.isFueEnviado() && envio.getEmail().equals(anterior))
				.forEach(envio -> envio.setEmail(nuevo));
		return true;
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
