package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Servicio;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import com.facturacion.backend.puertos.out.ServicioRepository;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class ServicioRepositoryJpa implements ServicioRepository {

	private final ServicioSpringData servicios;
	private final ComprobanteRepository comprobantes;

	@Override
	public Long guardar(Long empresaId, Servicio servicio) {
		return servicios.save(ServicioMapper.aEntidad(null, empresaId, servicio)).getId();
	}

	@Override
	public void actualizar(Long id, Servicio servicio) {
		Long empresaId = servicios.findById(id).orElseThrow().getEmpresaId();
		servicios.save(ServicioMapper.aEntidad(id, empresaId, servicio));
	}

	@Override
	public void cambiarDeEmpresa(Long id, Long empresaId) {
		servicios.save(ServicioMapper.aEntidad(id, empresaId, buscar(id).orElseThrow()));
	}

	@Override
	public Optional<Servicio> buscar(Long id) {
		return servicios.findById(id).map(this::aDominio);
	}

	@Override
	public Map<Long, Servicio> listar(Long empresaId) {
		Map<Long, Servicio> porId = new LinkedHashMap<>();
		servicios.findByEmpresaIdOrderByNombre(empresaId)
				.forEach(entidad -> porId.put(entidad.getId(), aDominio(entidad)));
		return porId;
	}

	@Override
	public Map<Long, Map<Long, Servicio>> listarPorEmpresa() {
		Map<Long, Map<Long, Servicio>> porEmpresa = new HashMap<>();
		servicios.findAllByOrderByNombre().forEach(entidad -> porEmpresa
				.computeIfAbsent(entidad.getEmpresaId(), id -> new LinkedHashMap<>())
				.put(entidad.getId(), aDominio(entidad)));
		return porEmpresa;
	}

	@Override
	public void eliminar(Long id) {
		servicios.deleteById(id);
	}

	private Servicio aDominio(ServicioEntity entidad) {
		return ServicioMapper.aDominio(entidad,
				new ListaPerezosa<>(() -> List.copyOf(comprobantes.listar(entidad.getId()).values())));
	}
}
