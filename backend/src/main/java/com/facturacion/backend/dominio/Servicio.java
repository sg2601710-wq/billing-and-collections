package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Servicio {

	private String nombre;
	@Setter(AccessLevel.NONE)
	private boolean esEventual;
	/** Fecha del próximo ajuste previsto. Es opcional (RN-046). */
	private LocalDate proximoAjuste;
	/** Meses facturables que no se recuerda generar. Valen para la factura y el recibo del mes (RF-006). */
	private List<YearMonth> periodosSinRecordatorio = new ArrayList<>();
	@Setter(AccessLevel.NONE)
	private List<VigenciaServicio> vigencias = List.of();
	/** Cada tipo de comprobante tiene los suyos, ordenados por fecha y con uno por mes como máximo (RN-042). */
	private List<HistoricoHonorario> historicoHonorarios = List.of();
	/** Ordenadas por mes, con una por mes como máximo. */
	private List<OrdenDeCompra> ordenesDeCompra = List.of();
	/** Ordenadas por mes, con una por mes como máximo. */
	private List<DescripcionHabitual> descripcionesHabituales = List.of();
	private List<Comprobante> comprobantes = new ArrayList<>();

	public Servicio(String nombre) {
		setNombre(nombre);
	}

	public void setNombre(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			throw new ReglaDeNegocioException("Ingresá el nombre del servicio.");
		}
		this.nombre = nombre.strip();
	}

	/** Trabajo puntual: no genera comprobantes todos los meses, así que no tiene vigencias. */
	public void hacerEventual() {
		this.esEventual = true;
		this.vigencias = List.of();
	}

	/**
	 * Puede haber factura y recibo en el mismo mes, con una vigencia para cada uno. Los meses sin ninguna son una
	 * suspensión. Con una sola vigencia puede faltar el primer mes (RF-002).
	 */
	public void hacerPermanente(List<VigenciaServicio> vigencias) {
		if (vigencias.size() > 1 && vigencias.stream().anyMatch(vigencia -> vigencia.getPeriodoDesde() == null)) {
			throw new ReglaDeNegocioException("Hay más de un período. Indicá el primer mes de cada uno.");
		}
		List<VigenciaServicio> ordenadas = vigencias.size() < 2 ? List.copyOf(vigencias)
				: vigencias.stream().sorted(Comparator.comparing(VigenciaServicio::getPeriodoDesde)).toList();
		for (int i = 0; i < ordenadas.size(); i++) {
			for (VigenciaServicio otra : ordenadas.subList(i + 1, ordenadas.size())) {
				verificarQueConviven(ordenadas.get(i), otra);
			}
		}
		this.esEventual = false;
		this.vigencias = ordenadas;
	}

	private static void verificarQueConviven(VigenciaServicio una, VigenciaServicio otra) {
		if (!una.comparteMesesCon(otra)) {
			return;
		}
		if (una.getTipoComprobante() == null || otra.getTipoComprobante() == null) {
			throw new ReglaDeNegocioException("Hay dos períodos que comparten meses. Indicá cuál es de factura y cuál de"
					+ " recibo, o corregí sus meses.");
		}
		if (una.getTipoComprobante() == otra.getTipoComprobante()) {
			throw new ReglaDeNegocioException("Hay dos períodos de " + una.getTipoComprobante().name().toLowerCase()
					+ " que comparten meses. Corregí el primer o el último mes de uno de ellos.");
		}
	}

	/** Es permanente y todavía no se indicó su último mes. */
	public boolean sigueVigente() {
		return !esEventual && (vigencias.isEmpty()
				|| vigencias.stream().anyMatch(vigencia -> vigencia.getPeriodoHasta() == null));
	}

	/** Los de un tipo que ya terminó, posteriores a su último mes. Se conservan, pero hay que avisarlo (RF-002). */
	public List<Comprobante> comprobantesPosteriores() {
		List<Comprobante> posteriores = new ArrayList<>();
		for (TipoComprobante tipo : TipoComprobante.values()) {
			List<YearMonth> ultimos = vigencias.stream().filter(vigencia -> vigencia.getTipoComprobante() == tipo)
					.map(VigenciaServicio::getPeriodoHasta).toList();
			if (ultimos.isEmpty() || ultimos.contains(null)) {
				continue;
			}
			YearMonth ultimo = Collections.max(ultimos);
			comprobantes.stream().filter(comprobante -> comprobante.tipo() == tipo && comprobante.getPeriodo() != null
					&& comprobante.getPeriodo().isAfter(ultimo)).forEach(posteriores::add);
		}
		return posteriores;
	}

	/** Puede ser una fecha pasada, si el ajuste está atrasado, pero no un mes que ya cubre un honorario cargado. */
	public void definirProximoAjuste(LocalDate fecha) {
		if (fecha != null) {
			Fechas.verificarAnio(fecha.getYear());
			mesYaAjustado(YearMonth.from(fecha)).ifPresent(ultimo -> {
				throw new ReglaDeNegocioException("El último honorario rige desde " + Fechas.enPalabras(ultimo)
						+ ". Elegí una fecha posterior a ese mes.");
			});
		}
		this.proximoAjuste = fecha;
	}

	/**
	 * Si todos los tipos que se facturan ese mes ya tienen un honorario desde entonces, devuelve el mes en que empieza
	 * el último del tipo más atrasado.
	 */
	private Optional<YearMonth> mesYaAjustado(YearMonth mes) {
		List<TipoComprobante> tipos = vigencias.stream().filter(vigencia -> vigencia.incluye(mes))
				.map(VigenciaServicio::getTipoComprobante).filter(Objects::nonNull).toList();
		if (tipos.isEmpty()) {
			tipos = historicoHonorarios.stream().map(HistoricoHonorario::getTipoComprobante).distinct().toList();
		}
		if (tipos.stream().anyMatch(tipo -> honorariosDe(tipo).isEmpty())) {
			return Optional.empty();
		}
		return tipos.stream().map(tipo -> honorariosDe(tipo).getLast().mes()).min(Comparator.naturalOrder())
				.filter(ultimo -> !ultimo.isBefore(mes));
	}

	/**
	 * Agrega un honorario y recalcula los aumentos porcentuales posteriores de su tipo. Reemplaza al del mismo mes
	 * (RN-042) y, si se indica, al del mes corregido. El próximo ajuste queda cumplido cuando lo alcanzan los
	 * honorarios de todos los tipos que se facturan.
	 */
	public CambioDeHonorario cargarHonorario(YearMonth corregido, HistoricoHonorario honorario) {
		if (esEventual) {
			throw new ReglaDeNegocioException(
					"Los trabajos eventuales no tienen honorario mensual. El importe se carga en su comprobante.");
		}
		TipoComprobante tipo = honorario.getTipoComprobante();
		List<HistoricoHonorario> previos = honorariosDe(tipo);
		List<HistoricoHonorario> reemplazados = previos.stream()
				.filter(previo -> previo.mes().equals(honorario.mes()) || previo.mes().equals(corregido)).toList();
		List<HistoricoHonorario> resultado = new ArrayList<>(previos);
		resultado.removeAll(reemplazados);
		resultado.add(honorario);
		reemplazarHonorarios(tipo, resultado);
		if (proximoAjuste != null && mesYaAjustado(YearMonth.from(proximoAjuste)).isPresent()) {
			proximoAjuste = null;
		}

		List<CambioDeHonorario.Recalculado> recalculados = new ArrayList<>();
		for (HistoricoHonorario previo : previos) {
			if (!reemplazados.contains(previo)) {
				HistoricoHonorario actual = honorarioDe(tipo, previo.mes()).orElseThrow();
				if (actual.getMonto().compareTo(previo.getMonto()) != 0) {
					recalculados.add(new CambioDeHonorario.Recalculado(previo.getFechaDesde(), previo.getMonto(),
							actual.getMonto()));
				}
			}
		}
		return new CambioDeHonorario(
				honorarioDe(tipo, honorario.mes().minusMonths(1)).map(HistoricoHonorario::getMonto).orElse(null),
				honorarioDe(tipo, honorario.mes()).orElseThrow(), reemplazados, recalculados);
	}

	/** Quita el honorario que empieza ese mes y recalcula los aumentos porcentuales posteriores de su tipo. */
	public void quitarHonorario(TipoComprobante tipo, YearMonth mes) {
		reemplazarHonorarios(tipo,
				honorariosDe(tipo).stream().filter(honorario -> !honorario.mes().equals(mes)).toList());
	}

	/** Los que tienen vigencia u honorarios o, si todavía no se definió ninguno, los dos. */
	public List<TipoComprobante> tiposDeComprobante() {
		List<TipoComprobante> usados = Arrays.stream(TipoComprobante.values())
				.filter(tipo -> !honorariosDe(tipo).isEmpty()
						|| vigencias.stream().anyMatch(vigencia -> vigencia.getTipoComprobante() == tipo))
				.toList();
		return usados.isEmpty() ? List.of(TipoComprobante.values()) : usados;
	}

	/** Historial de la factura o del recibo, ordenado por fecha. */
	public List<HistoricoHonorario> honorariosDe(TipoComprobante tipo) {
		return historicoHonorarios.stream().filter(honorario -> honorario.getTipoComprobante() == tipo).toList();
	}

	/** Honorario con que se factura ese mes (RN-041). */
	public Optional<HistoricoHonorario> honorarioDe(TipoComprobante tipo, YearMonth mes) {
		return ultimoHasta(mes, honorariosDe(tipo), HistoricoHonorario::mes);
	}

	private void reemplazarHonorarios(TipoComprobante tipo, List<HistoricoHonorario> honorarios) {
		List<HistoricoHonorario> ordenados = honorarios.stream()
				.sorted(Comparator.comparing(HistoricoHonorario::getFechaDesde)).toList();
		List<HistoricoHonorario> encadenados = new ArrayList<>();
		for (int i = 0; i < ordenados.size(); i++) {
			LocalDate hasta = i + 1 < ordenados.size() ? ordenados.get(i + 1).getFechaDesde().minusDays(1) : null;
			encadenados.add(ordenados.get(i).despuesDe(encadenados.isEmpty() ? null : encadenados.getLast(), hasta));
		}
		List<HistoricoHonorario> resultado = new ArrayList<>(historicoHonorarios);
		resultado.removeIf(honorario -> honorario.getTipoComprobante() == tipo);
		resultado.addAll(encadenados);
		historicoHonorarios = resultado;
	}

	/** Agrega la descripción o, si se indica un mes, reemplaza la que empieza ese mes. */
	public void cargarDescripcion(YearMonth corregida, DescripcionHabitual descripcion) {
		if (esEventual) {
			throw new ReglaDeNegocioException("Los trabajos eventuales no tienen descripción habitual."
					+ " La descripción se carga en su comprobante.");
		}
		descripcionesHabituales = conNuevo(descripcionesHabituales, DescripcionHabitual::getPeriodoDesde, corregida,
				descripcion, "una descripción");
	}

	public void quitarDescripcion(YearMonth mes) {
		descripcionesHabituales = descripcionesHabituales.stream()
				.filter(descripcion -> !descripcion.getPeriodoDesde().equals(mes)).toList();
	}

	/** Texto habitual que rige ese mes (RN-116). */
	public Optional<DescripcionHabitual> descripcionDe(YearMonth mes) {
		return ultimoHasta(mes, descripcionesHabituales, DescripcionHabitual::getPeriodoDesde);
	}

	/**
	 * Descripción con que se genera el comprobante de ese mes: el texto habitual o, si no hay, el nombre del servicio,
	 * seguido del período (RN-104) y, en las facturas, de la orden de compra (RN-108 y RN-111).
	 */
	public String descripcionPara(TipoComprobante tipo, YearMonth mes) {
		String texto = descripcionDe(mes).map(DescripcionHabitual::getTexto).orElse(nombre);
		String orden = tipo == TipoComprobante.FACTURA
				? ordenDe(mes).map(vigente -> " según orden de compra " + vigente.getNumero()).orElse("") : "";
		return texto + " correspondientes al período " + Fechas.enNumeros(mes) + orden;
	}

	/** Agrega la orden o, si se indica un mes, reemplaza la que empieza ese mes. */
	public void cargarOrden(YearMonth corregida, OrdenDeCompra orden) {
		if (esEventual) {
			throw new ReglaDeNegocioException("Los trabajos eventuales no tienen órdenes de compra por mes."
					+ " Si hay una orden, escribila en la descripción de su comprobante.");
		}
		ordenesDeCompra = conNuevo(ordenesDeCompra, OrdenDeCompra::getPeriodoDesde, corregida, orden,
				"una orden de compra");
	}

	public void quitarOrden(YearMonth mes) {
		ordenesDeCompra = ordenesDeCompra.stream().filter(orden -> !orden.getPeriodoDesde().equals(mes)).toList();
	}

	/** Orden con que se factura ese mes (RN-110). Una orden terminada no se reemplaza por otra anterior. */
	public Optional<OrdenDeCompra> ordenDe(YearMonth mes) {
		return ultimoHasta(mes, ordenesDeCompra, OrdenDeCompra::getPeriodoDesde)
				.filter(orden -> orden.getPeriodoHasta() == null || !orden.getPeriodoHasta().isBefore(mes));
	}

	private static <T> Optional<T> ultimoHasta(YearMonth mes, List<T> ordenados, Function<T, YearMonth> desde) {
		return ordenados.stream().filter(elemento -> !desde.apply(elemento).isAfter(mes))
				.reduce((anterior, siguiente) -> siguiente);
	}

	private static <T> List<T> conNuevo(List<T> actuales, Function<T, YearMonth> desde, YearMonth corregido, T nuevo,
			String nombre) {
		List<T> resultado = new ArrayList<>(actuales);
		resultado.removeIf(actual -> desde.apply(actual).equals(corregido));
		if (resultado.stream().anyMatch(actual -> desde.apply(actual).equals(desde.apply(nuevo)))) {
			throw new ReglaDeNegocioException("Ya hay " + nombre + " desde " + Fechas.enPalabras(desde.apply(nuevo))
					+ ". Corregí esa o elegí otro mes.");
		}
		resultado.add(nuevo);
		resultado.sort(Comparator.comparing(desde));
		return resultado;
	}

	/** Los de cada mes facturable hasta el mes en curso que todavía no tienen comprobante (RN-074 y RN-075). */
	public List<ComprobantePendiente> pendientesDeGenerar(LocalDate hoy) {
		List<ComprobantePendiente> pendientes = new ArrayList<>();
		for (VigenciaServicio vigencia : vigencias) {
			TipoComprobante tipo = vigencia.getTipoComprobante();
			YearMonth primero = vigencia.getPeriodoDesde();
			if (tipo == null || primero == null) {
				continue;
			}
			for (YearMonth mes = primero; vigencia.incluye(mes) && !mes.isAfter(YearMonth.from(hoy)); mes = mes
					.plusMonths(1)) {
				if (!tieneComprobante(tipo, mes)) {
					pendientes.add(pendiente(tipo, mes, mes.equals(primero), hoy));
				}
			}
		}
		return pendientes;
	}

	private boolean tieneComprobante(TipoComprobante tipo, YearMonth mes) {
		return comprobantes.stream()
				.anyMatch(comprobante -> comprobante.tipo() == tipo && mes.equals(comprobante.getPeriodo()));
	}

	private ComprobantePendiente pendiente(TipoComprobante tipo, YearMonth mes, boolean esElPrimero, LocalDate hoy) {
		Optional<HistoricoHonorario> honorario = honorarioDe(tipo, mes);
		boolean ajustePendiente = proximoAjuste != null && !mes.isBefore(YearMonth.from(proximoAjuste))
				&& honorario.filter(vigente -> vigente.mes().isBefore(YearMonth.from(proximoAjuste))).isPresent();
		return new ComprobantePendiente(tipo, mes, honorario.map(HistoricoHonorario::getMonto).orElse(null),
				esElPrimero, mes.equals(YearMonth.from(hoy)) ? hoy : mes.atEndOfMonth(),
				hoy.isAfter(mes.plusMonths(1).atDay(4)), ajustePendiente, periodosSinRecordatorio.contains(mes));
	}

	/** El mes sigue siendo facturable: deja de recordarse hasta que se restaure (RF-006). */
	public void quitarRecordatorio(YearMonth mes, LocalDate hoy) {
		if (pendientesDeGenerar(hoy).stream().noneMatch(pendiente -> pendiente.periodo().equals(mes))) {
			throw new ReglaDeNegocioException("«" + nombre + "» ya no tiene comprobantes pendientes de "
					+ Fechas.enPalabras(mes) + ". Actualizá el listado.");
		}
		if (!periodosSinRecordatorio.contains(mes)) {
			periodosSinRecordatorio.add(mes);
		}
	}

	public void restaurarRecordatorio(YearMonth mes) {
		periodosSinRecordatorio.remove(mes);
	}

	/**
	 * Genera el comprobante de un mes pendiente. Queda sin número ni datos de la empresa, que se conservan recién al
	 * completarlo. Sin honorario, también queda sin importe.
	 */
	public Comprobante generar(TipoComprobante tipo, YearMonth mes, LocalDate fechaEmision, BigDecimal monto,
			boolean mantenerHonorario, LocalDate hoy) {
		String cual = (tipo == TipoComprobante.FACTURA ? "La factura" : "El recibo") + " de " + Fechas.enPalabras(mes)
				+ " de «" + nombre + "»";
		ComprobantePendiente pendiente = pendientesDeGenerar(hoy).stream()
				.filter(candidato -> candidato.tipo() == tipo && candidato.periodo().equals(mes)).findFirst()
				.orElseThrow(() -> new ReglaDeNegocioException(cual + " ya no está pendiente de generar."));
		if (pendiente.ajustePendiente() && !mantenerHonorario) {
			throw new ReglaDeNegocioException(
					cual + " tiene un ajuste pendiente. Cargá el honorario nuevo o elegí mantener el actual.");
		}
		if (fechaEmision == null) {
			throw new ReglaDeNegocioException(cual + " no tiene fecha de emisión. Indicala.");
		}
		Fechas.verificarAnio(fechaEmision.getYear());
		if (monto != null && monto.signum() <= 0) {
			throw new ReglaDeNegocioException(cual + " tiene que tener un importe mayor que cero.");
		}
		if (!pendiente.montoEditable() && !mismoMonto(monto, pendiente.monto())) {
			throw new ReglaDeNegocioException(cual + " cambió de importe. Revisalo y volvé a generar.");
		}
		Comprobante comprobante = Comprobante.nuevo(tipo);
		comprobante.setPeriodo(mes);
		comprobante.setFechaEmision(fechaEmision);
		comprobante.setDescripcion(descripcionPara(tipo, mes));
		comprobante.cargarMonto(monto);
		return comprobante;
	}

	/** Comprobante del trabajo eventual, sin período y con los datos por completar (RF-004). */
	public Comprobante generarEventual(Empresa empresa, TipoComprobante tipo) {
		if (!esEventual) {
			throw new ReglaDeNegocioException(
					"«" + nombre + "» se factura todos los meses. Generá sus comprobantes desde «Generar comprobantes».");
		}
		if (tieneComprobanteEventual()) {
			throw new ReglaDeNegocioException(
					"«" + nombre + "» ya tiene su comprobante. Si es otro trabajo, agregalo como otro servicio.");
		}
		if (empresa.isEsEventual() && tipo == TipoComprobante.RECIBO) {
			throw new ReglaDeNegocioException("A las empresas eventuales se les hace factura.");
		}
		return Comprobante.nuevo(tipo);
	}

	/**
	 * Comprueba que un comprobante mensual de otro servicio pueda pasar a este. Sin confirmar, avisa si no es del tipo que
	 * se factura ese mes (RF-006 y RF-028).
	 */
	public void verificarQueRecibe(Comprobante comprobante, boolean confirmada) {
		if (esEventual) {
			throw new ReglaDeNegocioException("«" + nombre + "» es un trabajo eventual. Elegí un servicio mensual.");
		}
		YearMonth mes = comprobante.getPeriodo();
		comprobantes.stream().filter(otro -> otro.tipo() == comprobante.tipo() && mes.equals(otro.getPeriodo())).findFirst()
				.ifPresent(otro -> {
					throw new ReglaDeNegocioException("«" + nombre + "» ya tiene " + otro.identificacion() + " de "
							+ Fechas.enPalabras(mes) + ", así que no puede recibir también " + comprobante.identificacion()
							+ ". Eliminá o reasigná uno de los dos.");
				});
		if (!confirmada && vigencias.stream()
				.noneMatch(vigencia -> vigencia.incluye(mes) && vigencia.getTipoComprobante() == comprobante.tipo())) {
			throw new ReglaDeNegocioException("«" + nombre + "» no lleva "
					+ (comprobante.tipo() == TipoComprobante.FACTURA ? "factura" : "recibo") + " en " + Fechas.enPalabras(mes)
					+ ". Si ese mes lleva otro comprobante, va a seguir pendiente.", true);
		}
	}

	/** Cada trabajo eventual lleva un solo comprobante (RN-003). */
	public boolean tieneComprobanteEventual() {
		return comprobantes.stream().anyMatch(comprobante -> comprobante.getPeriodo() == null);
	}

	private static boolean mismoMonto(BigDecimal uno, BigDecimal otro) {
		return uno == null || otro == null ? uno == otro : uno.compareTo(otro) == 0;
	}

	/** Mismo nombre sin distinguir mayúsculas, dentro de una empresa (RF-032). */
	public boolean seRepiteCon(Servicio otro) {
		return nombre.equalsIgnoreCase(otro.nombre);
	}
}
