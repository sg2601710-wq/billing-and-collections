package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

// Es entidad y no embeddable porque su id da nombre al archivo y no puede cambiar.
@Entity
@Table(name = "archivo_pdf")
@Getter
@NoArgsConstructor
@AllArgsConstructor
class ArchivoPDFEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(columnDefinition = "integer")
	private Long id;
	private String nombre;
	private LocalDateTime fechaCarga;
}
