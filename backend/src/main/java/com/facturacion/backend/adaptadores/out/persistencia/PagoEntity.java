package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

@Entity
@Table(name = "pago")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
abstract class PagoEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(columnDefinition = "integer")
	private Long id;
	@Column(columnDefinition = "integer")
	private Long empresaId;
	private LocalDate fechaPago;
	private LocalDate fechaRegistro;
	private BigDecimal monto;
	private BigDecimal montoDescartado;
	@ElementCollection(fetch = FetchType.EAGER)
	@Fetch(FetchMode.SUBSELECT)
	@CollectionTable(name = "acreditacion", joinColumns = @JoinColumn(name = "pago_id"))
	@OrderBy("fecha")
	private List<AcreditacionEmbeddable> acreditaciones;
}
