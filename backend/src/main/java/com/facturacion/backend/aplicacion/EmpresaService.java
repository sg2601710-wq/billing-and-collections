package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.puertos.in.GestionarEmpresas;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import com.facturacion.backend.puertos.out.EmpresaRepository;
import com.facturacion.backend.puertos.out.PagoRepository;
import com.facturacion.backend.puertos.out.ServicioRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class EmpresaService implements GestionarEmpresas {

	private final EmpresaRepository empresas;
	private final PagoRepository pagos;
	private final ServicioRepository servicios;
	private final ComprobanteRepository comprobantes;

	@Override
	public Long registrar(Empresa empresa) {
		verificarQueNoSeRepita(null, empresa);
		return empresas.guardar(empresa);
	}

	@Override
	public List<Comprobante> modificar(Long id, Empresa empresa) {
		Empresa actual = buscar(id);
		verificarQueNoSeRepita(id, empresa);
		for (Servicio servicio : actual.getServicios()) {
			if (!empresa.admite(servicio)) {
				throw new ReglaDeNegocioException("La empresa no puede ser eventual porque «" + servicio.getNombre()
						+ "» se factura todos los meses. Indicá primero el último mes de ese servicio.");
			}
		}
		empresas.actualizar(id, empresa);
		return completarComprobantes(id, empresa.getCuit());
	}

	private List<Comprobante> completarComprobantes(Long id, String cuit) {
		List<Comprobante> completados = new ArrayList<>();
		servicios.listar(id).keySet().forEach(servicioId -> comprobantes.listar(servicioId)
				.forEach((comprobanteId, comprobante) -> {
					boolean leFaltaba = comprobante.getCuitEmpresa() == null;
					if (comprobante.completarCuit(cuit, LocalDate.now())) {
						completados.add(comprobante);
					}
					if (leFaltaba && comprobante.getCuitEmpresa() != null) {
						comprobantes.actualizar(comprobanteId, comprobante);
					}
				}));
		return completados;
	}

	@Override
	public void eliminar(Long id) {
		Empresa empresa = buscar(id);
		if (!empresa.getServicios().isEmpty()) {
			throw new ReglaDeNegocioException("No se puede eliminar «" + empresa.getNombre()
					+ "» porque tiene servicios. Eliminá primero sus servicios.");
		}
		if (!pagos.listar(id).isEmpty()) {
			throw new ReglaDeNegocioException("No se puede eliminar «" + empresa.getNombre()
					+ "» porque tiene pagos registrados. Eliminá primero sus pagos.");
		}
		empresas.eliminar(id);
	}

	@Override
	@Transactional(readOnly = true)
	public Empresa buscar(Long id) {
		return empresas.buscar(id).orElseThrow(() -> new NoEncontradoException(
				"La empresa no existe o fue eliminada. Actualizá el listado."));
	}

	@Override
	@Transactional(readOnly = true)
	public Map<Long, Empresa> listar() {
		return empresas.listar();
	}

	private void verificarQueNoSeRepita(Long id, Empresa empresa) {
		empresas.listar().forEach((otroId, otra) -> {
			if (!otroId.equals(id) && empresa.seRepiteCon(otra)) {
				throw new ReglaDeNegocioException(mensajeDeRepetida(empresa, otra));
			}
		});
	}

	private static String mensajeDeRepetida(Empresa empresa, Empresa otra) {
		if (otra.getCuit() == null) {
			return "Ya existe «" + otra.getNombre() + "» sin CUIT. Completá los datos de esa empresa.";
		}
		if (empresa.getCuit() == null) {
			return "Ya existe una empresa llamada «" + otra.getNombre() + "». Cargá el CUIT para distinguirlas.";
		}
		return "Ya existe «" + otra.getNombre() + "» con el CUIT " + otra.getCuit()
				+ ". Usá esa empresa o cambiá el nombre.";
	}
}
