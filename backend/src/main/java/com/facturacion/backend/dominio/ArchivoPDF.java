package com.facturacion.backend.dominio;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class ArchivoPDF {

	private String nombre;
	private LocalDateTime fechaCarga;
	private String ruta;
}
