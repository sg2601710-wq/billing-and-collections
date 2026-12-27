package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.puertos.out.EmpresaRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class EmpresaRepositoryJpa implements EmpresaRepository {

	private final EmpresaSpringData empresas;

	@Override
	public Long guardar(Empresa empresa) {
		return empresas.save(EmpresaMapper.aEntidad(null, empresa)).getId();
	}

	@Override
	public void actualizar(Long id, Empresa empresa) {
		empresas.save(EmpresaMapper.aEntidad(id, empresa));
	}

	@Override
	public Optional<Empresa> buscar(Long id) {
		return empresas.findById(id).map(EmpresaMapper::aDominio);
	}

	@Override
	public Map<Long, Empresa> listar() {
		Map<Long, Empresa> porId = new LinkedHashMap<>();
		empresas.findAllByOrderByNombre().forEach(entidad -> porId.put(entidad.getId(), EmpresaMapper.aDominio(entidad)));
		return porId;
	}

	@Override
	public void eliminar(Long id) {
		empresas.deleteById(id);
	}
}
