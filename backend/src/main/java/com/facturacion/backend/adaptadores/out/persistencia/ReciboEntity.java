package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "recibo")
@DiscriminatorValue("RECIBO")
class ReciboEntity extends ComprobanteEntity {
}
