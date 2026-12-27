package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

@Entity
@Table(name = "comprobante")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "tipo")
@Getter
@Setter
abstract class ComprobanteEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(columnDefinition = "integer")
	private Long id;
	@Column(columnDefinition = "integer")
	private Long servicioId;
	private String nro;
	private BigDecimal montoTotal;
	private String descripcion;
	private LocalDate fechaEmision;
	private String cuitEmpresa;
	private String nombreEmpresa;
	private YearMonth periodo;
	private LocalDate fechaInicioDeuda;
	private LocalDate fechaInicioPlazo;
	private String observacion;
	@Column(columnDefinition = "integer")
	private boolean constanciaRecibida;
	@Column(columnDefinition = "integer")
	private boolean excluidoAvisoDiferencias;
	private BigDecimal diferenciaAceptada;
	@ElementCollection(fetch = FetchType.EAGER)
	@Fetch(FetchMode.SUBSELECT)
	@CollectionTable(name = "retencion", joinColumns = @JoinColumn(name = "comprobante_id"))
	@OrderBy("fecha")
	private List<RetencionEmbeddable> retenciones;
	@OneToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
	@Fetch(FetchMode.SUBSELECT)
	@JoinColumn(name = "comprobante_id", nullable = false, columnDefinition = "integer")
	@OrderBy("fechaCarga")
	private List<ArchivoPDFEntity> archivosPDF;
	@ElementCollection(fetch = FetchType.EAGER)
	@Fetch(FetchMode.SUBSELECT)
	@CollectionTable(name = "envio_pdf", joinColumns = @JoinColumn(name = "comprobante_id"))
	@OrderBy("fechaEnvio")
	private List<EnvioPDFEmbeddable> enviosPDF;
}
