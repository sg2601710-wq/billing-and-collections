package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "factura")
@DiscriminatorValue("FACTURA")
@Getter
@NoArgsConstructor
@AllArgsConstructor
class FacturaEntity extends ComprobanteEntity {

	private BigDecimal montoSinIva;
}
