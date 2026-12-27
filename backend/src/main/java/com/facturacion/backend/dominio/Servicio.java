package com.facturacion.backend.dominio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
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
	private List<YearMonth> periodosSinRecordatorio = new ArrayList<>();
	@Setter(AccessLevel.NONE)
	private List<VigenciaServicio> vigencias = List.of();
	/** Ordenados por fecha, con un honorario por mes como máximo (RN-042). */
	private List<HistoricoHonorario> historicoHonorarios = List.of();
	private List<OrdenDeCompra> ordenesDeCompra = new ArrayList<>();
	private List<DescripcionHabitual> descripcionesHabituales = new ArrayList<>();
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
	 * Los meses que quedan entre dos vigencias son una suspensión. Con una sola vigencia puede faltar el primer mes
	 * (RF-002).
	 */
	public void hacerPermanente(List<VigenciaServicio> vigencias) {
		if (vigencias.size() > 1 && vigencias.stream().anyMatch(vigencia -> vigencia.getPeriodoDesde() == null)) {
			throw new ReglaDeNegocioException("Hay más de un período. Indicá el primer mes de cada uno.");
		}
		List<VigenciaServicio> ordenadas = vigencias.size() < 2 ? List.copyOf(vigencias)
				: vigencias.stream().sorted(Comparator.comparing(VigenciaServicio::getPeriodoDesde)).toList();
		for (int i = 1; i < ordenadas.size(); i++) {
			YearMonth hastaAnterior = ordenadas.get(i - 1).getPeriodoHasta();
			if (hastaAnterior == null) {
				throw new ReglaDeNegocioException(
						"Hay un período sin último mes y otro que empieza después. Indicá el último mes del anterior.");
			}
			if (!hastaAnterior.isBefore(ordenadas.get(i).getPeriodoDesde())) {
				throw new ReglaDeNegocioException(
						"Hay dos períodos que comparten meses. Corregí el primer o el último mes de uno de ellos.");
			}
		}
		this.esEventual = false;
		this.vigencias = ordenadas;
	}

	/** Es permanente y todavía no se indicó su último mes. */
	public boolean sigueVigente() {
		return !esEventual && (vigencias.isEmpty() || vigencias.getLast().getPeriodoHasta() == null);
	}

	/** Puede ser una fecha pasada, si el ajuste está atrasado, pero no un mes que ya cubre un honorario cargado. */
	public void definirProximoAjuste(LocalDate fecha) {
		if (fecha != null) {
			Fechas.verificarAnio(fecha.getYear());
			if (!historicoHonorarios.isEmpty()) {
				YearMonth ultimo = historicoHonorarios.getLast().mes();
				if (!YearMonth.from(fecha).isAfter(ultimo)) {
					throw new ReglaDeNegocioException("El último honorario rige desde " + Fechas.enPalabras(ultimo)
							+ ". Elegí una fecha posterior a ese mes.");
				}
			}
		}
		this.proximoAjuste = fecha;
	}

	/**
	 * Agrega un honorario y recalcula los aumentos porcentuales posteriores. Reemplaza al del mismo mes (RN-042) y, si
	 * se indica, al del mes corregido. Si alcanza la fecha del próximo ajuste, ese ajuste queda cumplido.
	 */
	public CambioDeHonorario cargarHonorario(YearMonth corregido, HistoricoHonorario honorario) {
		if (esEventual) {
			throw new ReglaDeNegocioException(
					"Los trabajos eventuales no tienen honorario mensual. El importe se carga en su comprobante.");
		}
		List<HistoricoHonorario> previos = historicoHonorarios;
		List<HistoricoHonorario> reemplazados = previos.stream()
				.filter(previo -> previo.mes().equals(honorario.mes()) || previo.mes().equals(corregido)).toList();
		List<HistoricoHonorario> resultado = new ArrayList<>(previos);
		resultado.removeAll(reemplazados);
		resultado.add(honorario);
		historicoHonorarios = encadenar(resultado);
		if (proximoAjuste != null && !honorario.mes().isBefore(YearMonth.from(proximoAjuste))) {
			proximoAjuste = null;
		}

		List<CambioDeHonorario.Recalculado> recalculados = new ArrayList<>();
		for (HistoricoHonorario previo : previos) {
			if (!reemplazados.contains(previo)) {
				HistoricoHonorario actual = honorarioDe(previo.mes()).orElseThrow();
				if (actual.getMonto().compareTo(previo.getMonto()) != 0) {
					recalculados.add(new CambioDeHonorario.Recalculado(previo.getFechaDesde(), previo.getMonto(),
							actual.getMonto()));
				}
			}
		}
		return new CambioDeHonorario(
				honorarioDe(honorario.mes().minusMonths(1)).map(HistoricoHonorario::getMonto).orElse(null),
				honorarioDe(honorario.mes()).orElseThrow(), reemplazados, recalculados);
	}

	/** Quita el honorario que empieza ese mes y recalcula los aumentos porcentuales posteriores. */
	public void quitarHonorario(YearMonth mes) {
		historicoHonorarios = encadenar(
				historicoHonorarios.stream().filter(honorario -> !honorario.mes().equals(mes)).toList());
	}

	/** Honorario con que se factura ese mes (RN-041). */
	public Optional<HistoricoHonorario> honorarioDe(YearMonth mes) {
		return historicoHonorarios.stream().filter(honorario -> !honorario.mes().isAfter(mes))
				.reduce((anterior, siguiente) -> siguiente);
	}

	private static List<HistoricoHonorario> encadenar(List<HistoricoHonorario> honorarios) {
		List<HistoricoHonorario> ordenados = honorarios.stream()
				.sorted(Comparator.comparing(HistoricoHonorario::getFechaDesde)).toList();
		List<HistoricoHonorario> encadenados = new ArrayList<>();
		for (int i = 0; i < ordenados.size(); i++) {
			LocalDate hasta = i + 1 < ordenados.size() ? ordenados.get(i + 1).getFechaDesde().minusDays(1) : null;
			encadenados.add(ordenados.get(i).despuesDe(encadenados.isEmpty() ? null : encadenados.getLast(), hasta));
		}
		return encadenados;
	}

	/** Mismo nombre sin distinguir mayúsculas, dentro de una empresa (RF-032). */
	public boolean seRepiteCon(Servicio otro) {
		return nombre.equalsIgnoreCase(otro.nombre);
	}
}
