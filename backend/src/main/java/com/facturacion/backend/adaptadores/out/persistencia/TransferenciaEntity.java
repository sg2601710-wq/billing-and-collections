package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.TipoCuenta;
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
@Table(name = "transferencia")
@Getter
@NoArgsConstructor
@AllArgsConstructor
class TransferenciaEntity extends PagoEntity {

	private String nroOperacion;
	@ManyToOne
	@JoinColumn(name = "banco_origen_id", columnDefinition = "integer")
	private BancoEntity bancoOrigen;
	@ManyToOne
	@JoinColumn(name = "banco_destino_id", columnDefinition = "integer")
	private BancoEntity bancoDestino;
	@Enumerated(EnumType.STRING)
	private TipoCuenta tipoCuenta;
	private LocalDate fechaCancelacion;
}
