package com.facturacion.backend.adaptadores.out.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;

@Embeddable
record EnvioPDFEmbeddable(
		@ManyToOne @JoinColumn(name = "archivo_pdf_id", columnDefinition = "integer") ArchivoPDFEntity archivoPDF,
		@Column(columnDefinition = "integer") boolean fueEnviado,
		LocalDateTime fechaEnvio,
		String motivoFallo,
		@Column(columnDefinition = "integer") boolean esExterno,
		String email) {
}
