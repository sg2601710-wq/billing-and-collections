package com.facturacion.backend.dominio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Getter
@RequiredArgsConstructor
@Setter
public class Servicio {

	@NonNull
	private String nombre;
	private boolean esEventual;
	private LocalDate proximoAjuste;
	private List<YearMonth> periodosSinRecordatorio = new ArrayList<>();
	private List<VigenciaServicio> vigencias = new ArrayList<>();
	private List<HistoricoHonorario> historicoHonorarios = new ArrayList<>();
	private List<OrdenDeCompra> ordenesDeCompra = new ArrayList<>();
	private List<DescripcionHabitual> descripcionesHabituales = new ArrayList<>();
	private List<Comprobante> comprobantes = new ArrayList<>();
}
