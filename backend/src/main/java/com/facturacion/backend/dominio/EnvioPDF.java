package com.facturacion.backend.dominio;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class EnvioPDF {

	private ArchivoPDF archivoPDF;
	private boolean fueEnviado;
	private LocalDateTime fechaEnvio;
	private String motivoFallo;
	private boolean esExterno;
	private String email;
}
