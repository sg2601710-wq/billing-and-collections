package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "efectivo")
class EfectivoEntity extends PagoEntity {
}
