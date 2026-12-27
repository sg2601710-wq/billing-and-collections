package com.facturacion.backend.dominio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Servicio {

	private String nombre;
	@Setter(AccessLevel.NONE)
	private boolean esEventual;
	private LocalDate proximoAjuste;
	private List<YearMonth> periodosSinRecordatorio = new ArrayList<>();
	@Setter(AccessLevel.NONE)
	private List<VigenciaServicio> vigencias = List.of();
	private List<HistoricoHonorario> historicoHonorarios = new ArrayList<>();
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

	/** Mismo nombre sin distinguir mayúsculas, dentro de una empresa (RF-032). */
	public boolean seRepiteCon(Servicio otro) {
		return nombre.equalsIgnoreCase(otro.nombre);
	}
}
