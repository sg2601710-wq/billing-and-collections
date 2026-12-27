package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.puertos.in.GestionarEmpresas;
import com.facturacion.backend.puertos.in.GestionarServicios;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.ServicioRepository;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class ServicioService implements GestionarServicios {

	private final ServicioRepository servicios;
	private final GestionarEmpresas empresas;

	@Override
	public Long registrar(Long empresaId, Servicio servicio) {
		if (!servicio.isEsEventual()) {
			verificarQueAceptaPermanentes(empresas.buscar(empresaId));
		}
		verificarQueNoSeRepita(empresaId, null, servicio);
		return servicios.guardar(empresaId, servicio);
	}

	@Override
	public void modificar(Long empresaId, Long id, Servicio datos) {
		Servicio servicio = buscar(empresaId, id);
		Empresa empresa = empresas.buscar(empresaId);
		if (servicio.isEsEventual() && !datos.isEsEventual()) {
			verificarQueAceptaPermanentes(empresa);
		}
		if (!empresa.admite(datos)) {
			throw new ReglaDeNegocioException("La empresa es eventual, así que este servicio tiene que estar finalizado."
					+ " Indicá su último mes o cambiá la clasificación de la empresa.");
		}
		verificarQueNoSeRepita(empresaId, id, datos);
		servicio.setNombre(datos.getNombre());
		if (datos.isEsEventual()) {
			servicio.hacerEventual();
		} else {
			servicio.hacerPermanente(datos.getVigencias());
		}
		servicios.actualizar(id, servicio);
	}

	@Override
	public void eliminar(Long empresaId, Long id) {
		Servicio servicio = buscar(empresaId, id);
		if (!servicio.getComprobantes().isEmpty()) {
			throw new ReglaDeNegocioException("No se puede eliminar «" + servicio.getNombre()
					+ "» porque tiene comprobantes. Si ya no se presta, indicá su último mes.");
		}
		servicios.eliminar(id);
	}

	@Override
	@Transactional(readOnly = true)
	public Servicio buscar(Long empresaId, Long id) {
		Servicio servicio = listar(empresaId).get(id);
		if (servicio == null) {
			throw new NoEncontradoException("El servicio no existe o fue eliminado. Actualizá el listado.");
		}
		return servicio;
	}

	@Override
	@Transactional(readOnly = true)
	public Map<Long, Servicio> listar(Long empresaId) {
		empresas.buscar(empresaId);
		return servicios.listar(empresaId);
	}

	private static void verificarQueAceptaPermanentes(Empresa empresa) {
		if (empresa.isEsEventual()) {
			throw new ReglaDeNegocioException("«" + empresa.getNombre() + "» es una empresa eventual y solo admite"
					+ " trabajos eventuales. Marcá el servicio como eventual o cambiá la clasificación de la empresa.");
		}
	}

	private void verificarQueNoSeRepita(Long empresaId, Long id, Servicio servicio) {
		listar(empresaId).forEach((otroId, otro) -> {
			if (!otroId.equals(id) && servicio.seRepiteCon(otro)) {
				throw new ReglaDeNegocioException("Esta empresa ya tiene el servicio «" + otro.getNombre()
						+ "». Usá ese servicio o cambiá el nombre.");
			}
		});
	}
}
