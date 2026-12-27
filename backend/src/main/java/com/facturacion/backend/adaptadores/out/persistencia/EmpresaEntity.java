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
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "empresa")
@Getter
@NoArgsConstructor
@AllArgsConstructor
class EmpresaEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(columnDefinition = "integer")
	private Long id;
	private String nombre;
	private String cuit;
	@Column(columnDefinition = "integer")
	private boolean esEventual;
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "empresa_email", joinColumns = @JoinColumn(name = "empresa_id"))
	@Column(name = "email")
	@OrderBy
	private Set<String> emails;
}
