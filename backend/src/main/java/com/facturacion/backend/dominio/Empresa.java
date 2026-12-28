package com.facturacion.backend.dominio;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

@Getter
public class Empresa {

	private String nombre;
	private String cuit;
	@Setter
	private boolean esEventual;
	private List<String> emails = List.of();
	@Setter
	private List<Servicio> servicios = new ArrayList<>();

	public Empresa(String nombre) {
		setNombre(nombre);
	}

	public void setNombre(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			throw new ReglaDeNegocioException("Ingresá el nombre de la empresa.");
		}
		this.nombre = nombre.strip();
	}

	/** Puede faltar. Se guarda siempre con guiones, para que el mismo CUIT se reconozca como repetido. */
	public void setCuit(String cuit) {
		this.cuit = cuit == null || cuit.isBlank() ? null : normalizarCuit(cuit);
	}

	static String normalizarCuit(String cuit) {
		if (!cuit.strip().matches("\\d{2}-?\\d{8}-?\\d")) {
			throw new ReglaDeNegocioException("El CUIT debe tener 11 números, por ejemplo 30-12345678-9.");
		}
		return cuit.strip().replace("-", "").replaceFirst("(\\d{2})(\\d{8})(\\d)", "$1-$2-$3");
	}

	/** La lista queda de solo lectura: para cambiarla se vuelve a llamar a este método, que la valida. */
	public void setEmails(List<String> emails) {
		for (String email : emails) {
			if (email == null || email.isBlank()) {
				throw new ReglaDeNegocioException("Hay un correo vacío. Completalo o quitalo.");
			}
			if (!email.strip().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
				throw new ReglaDeNegocioException("El correo «" + email + "» no es válido. Revisalo.");
			}
		}
		this.emails = emails.stream().map(String::strip).distinct().toList();
	}

	/** Una empresa eventual solo tiene trabajos eventuales y servicios permanentes ya finalizados (RF-003). */
	public boolean admite(Servicio servicio) {
		return !esEventual || !servicio.sigueVigente();
	}

	/** Mismo nombre sin distinguir mayúsculas, y mismo CUIT o alguna de las dos sin CUIT (RF-001). */
	public boolean seRepiteCon(Empresa otra) {
		return nombre.equalsIgnoreCase(otra.nombre)
				&& (cuit == null || otra.cuit == null || cuit.equals(otra.cuit));
	}

	/** El dominio no tiene ids: el nombre y el CUIT identifican a cada empresa (RF-001). */
	public boolean esLaMismaQue(Empresa otra) {
		return nombre.equals(otra.nombre) && Objects.equals(cuit, otra.cuit);
	}
}
