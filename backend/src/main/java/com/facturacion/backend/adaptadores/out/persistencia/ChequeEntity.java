package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.EstadoCheque;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "cheque")
@Getter
@NoArgsConstructor
@AllArgsConstructor
class ChequeEntity extends PagoEntity {

	private String nroCheque;
	private String cuitEmisor;
	@ManyToOne
	@JoinColumn(name = "banco_origen_id", columnDefinition = "integer")
	private BancoEntity bancoOrigen;
	@Enumerated(EnumType.STRING)
	@Column(name = "estado")
	private EstadoCheque estadoCheque;
	@ManyToOne
	@JoinColumn(name = "banco_destino_id", columnDefinition = "integer")
	private BancoEntity bancoDestino;
	private String destinatario;
	private String motivoEntrega;
	private LocalDate fechaRechazo;
}
