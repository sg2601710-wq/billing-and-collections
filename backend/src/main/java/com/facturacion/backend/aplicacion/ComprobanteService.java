package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.dominio.TipoComprobante;
import com.facturacion.backend.puertos.in.GestionarComprobantes;
import com.facturacion.backend.puertos.in.GestionarEmpresas;
import com.facturacion.backend.puertos.in.GestionarServicios;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import com.facturacion.backend.puertos.out.PagoRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class ComprobanteService implements GestionarComprobantes {

	private final GestionarEmpresas empresas;
	private final GestionarServicios servicios;
	private final ComprobanteRepository comprobantes;
	private final PagoRepository pagos;

	@Override
	@Transactional(readOnly = true)
	public List<Registrado> listar() {
		Map<String, List<Aplicado>> aplicados = porComprobante(pagos.listar());
		List<Registrado> registrados = new ArrayList<>();
		empresas.listar().forEach((empresaId, empresa) -> servicios.listar(empresaId)
				.forEach((servicioId, servicio) -> comprobantes.listar(servicioId)
						.forEach((id, comprobante) -> registrados.add(new Registrado(id, empresaId, empresa, servicioId,
								servicio.getNombre(), comprobante,
								aplicados.getOrDefault(comprobante.identificacion(), List.of()))))));
		// El orden es estable: en cada fecha quedan por empresa.
		registrados.sort(Comparator.comparing(registrado -> registrado.comprobante().getFechaEmision()));
		return registrados;
	}

	@Override
	public Registrado generarEventual(Long empresaId, Long servicioId, TipoComprobante tipo, Datos datos) {
		Empresa empresa = empresas.buscar(empresaId);
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		Comprobante comprobante = servicio.generarEventual(empresa, tipo);
		cargarDatos(null, comprobante, empresa, datos);
		Long id = comprobantes.guardar(servicioId, comprobante);
		return new Registrado(id, empresaId, empresa, servicioId, servicio.getNombre(), comprobante, List.of());
	}

	@Override
	public Registrado modificar(Long empresaId, Long servicioId, Long id, Datos datos) {
		Empresa empresa = empresas.buscar(empresaId);
		Servicio servicio = servicios.buscar(empresaId, servicioId);
		Comprobante comprobante = buscar(servicioId, id);
		// Antes de cargar los datos, porque los pagos lo identifican por el número que tenía.
		List<Aplicado> aplicados = porComprobante(pagos.listarPorComprobante(id))
				.getOrDefault(comprobante.identificacion(), List.of());
		cargarDatos(id, comprobante, empresa, datos);
		Registrado registrado = new Registrado(id, empresaId, empresa, servicioId, servicio.getNombre(), comprobante,
				aplicados);
		comprobante.verificarCorreccion(registrado.cobros());
		comprobantes.actualizar(id, comprobante);
		return registrado;
	}

	/** Según la identificación del comprobante, porque el dominio no tiene ids. Los que no tienen número no se cobran. */
	private static Map<String, List<Aplicado>> porComprobante(Map<Long, Pago> pagos) {
		return pagos.values().stream()
				.flatMap(pago -> pago.getAcreditaciones().stream().map(acreditacion -> new Aplicado(pago, acreditacion)))
				.collect(Collectors.groupingBy(aplicado -> aplicado.acreditacion().getComprobante().identificacion()));
	}

	private void cargarDatos(Long id, Comprobante comprobante, Empresa empresa, Datos datos) {
		comprobante.modificar(empresa, datos.nro(), datos.fechaEmision(), datos.descripcion(), datos.montoSinIva(),
				datos.montoTotal(), LocalDate.now());
		comprobante.setObservacion(datos.observacion());
		if (comprobante.getNro() != null) {
			comprobantes.listarPorNumero(comprobante.getNro()).forEach((otroId, otro) -> {
				if (!otroId.equals(id) && otro.tipo() == comprobante.tipo()) {
					throw new ReglaDeNegocioException("Ya existe " + otro.identificacion() + ", de «"
							+ otro.getNombreEmpresa() + "». Revisá el número.");
				}
			});
		}
	}

	@Override
	public void eliminar(Long empresaId, Long servicioId, Long id) {
		servicios.buscar(empresaId, servicioId);
		buscar(servicioId, id);
		if (!pagos.listarPorComprobante(id).isEmpty()) {
			throw new ReglaDeNegocioException("No se puede eliminar porque tiene pagos registrados.");
		}
		comprobantes.eliminar(id);
	}

	private Comprobante buscar(Long servicioId, Long id) {
		Comprobante comprobante = comprobantes.listar(servicioId).get(id);
		if (comprobante == null) {
			throw new NoEncontradoException("El comprobante no existe o fue eliminado. Actualizá el listado.");
		}
		return comprobante;
	}
}
