package com.facturacion.backend.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class Comprobante {

	private String nro;
	private BigDecimal montoTotal;
	private String descripcion;
	private LocalDate fechaEmision;
	private String cuitEmpresa;
	private String nombreEmpresa;
	private YearMonth periodo;
	private LocalDate fechaInicioDeuda;
	private LocalDate fechaInicioPlazo;
	private String observacion;
	private boolean constanciaRecibida;
	private boolean excluidoAvisoDiferencias;
	private BigDecimal diferenciaAceptada = BigDecimal.ZERO;
	private List<Retencion> retenciones = new ArrayList<>();
	private List<ArchivoPDF> archivosPDF = new ArrayList<>();
	private List<EnvioPDF> enviosPDF = new ArrayList<>();

	public abstract TipoComprobante tipo();

	/** El neto de una factura, que calcula su total con IVA, o el total de un recibo. */
	public abstract void cargarMonto(BigDecimal monto);
}
