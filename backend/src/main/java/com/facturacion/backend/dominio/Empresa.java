package com.facturacion.backend.dominio;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Getter
@RequiredArgsConstructor
@Setter
public class Empresa {

	@NonNull
	private String nombre;
	private String cuit;
	private boolean esEventual;
	private List<String> emails = new ArrayList<>();
	private List<Servicio> servicios = new ArrayList<>();
}
