package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

// SUBSELECT: al listar, una consulta por colección en lugar de una por servicio.
@Entity
@Table(name = "servicio")
@Getter
@NoArgsConstructor
@AllArgsConstructor
class ServicioEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(columnDefinition = "integer")
	private Long id;
	@Column(columnDefinition = "integer")
	private Long empresaId;
	private String nombre;
	@Column(columnDefinition = "integer")
	private boolean esEventual;
	private LocalDate proximoAjuste;
	@ElementCollection(fetch = FetchType.EAGER)
	@Fetch(FetchMode.SUBSELECT)
	@CollectionTable(name = "servicio_periodo_sin_recordatorio", joinColumns = @JoinColumn(name = "servicio_id"))
	@Column(name = "periodo")
	@OrderBy
	private List<YearMonth> periodosSinRecordatorio;
	@ElementCollection(fetch = FetchType.EAGER)
	@Fetch(FetchMode.SUBSELECT)
	@CollectionTable(name = "vigencia_servicio", joinColumns = @JoinColumn(name = "servicio_id"))
	@OrderBy("periodoDesde")
	private List<VigenciaServicioEmbeddable> vigencias;
	@ElementCollection(fetch = FetchType.EAGER)
	@Fetch(FetchMode.SUBSELECT)
	@CollectionTable(name = "historico_honorario", joinColumns = @JoinColumn(name = "servicio_id"))
	@OrderBy("fechaDesde")
	private List<HistoricoHonorarioEmbeddable> historicoHonorarios;
	@ElementCollection(fetch = FetchType.EAGER)
	@Fetch(FetchMode.SUBSELECT)
	@CollectionTable(name = "orden_de_compra", joinColumns = @JoinColumn(name = "servicio_id"))
	@OrderBy("periodoDesde")
	private List<OrdenDeCompraEmbeddable> ordenesDeCompra;
	@ElementCollection(fetch = FetchType.EAGER)
	@Fetch(FetchMode.SUBSELECT)
	@CollectionTable(name = "descripcion_habitual", joinColumns = @JoinColumn(name = "servicio_id"))
	@OrderBy("periodoDesde")
	private List<DescripcionHabitualEmbeddable> descripcionesHabituales;
}
