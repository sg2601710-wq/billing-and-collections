package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Banco;
import com.facturacion.backend.puertos.out.BancoRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class BancoRepositoryJpa implements BancoRepository {

	private final BancoSpringData bancos;

	@Override
	public Long guardar(Banco banco) {
		return bancos.save(BancoMapper.aEntidad(null, banco)).getId();
	}

	@Override
	public void actualizar(Long id, Banco banco) {
		bancos.save(BancoMapper.aEntidad(id, banco));
	}

	@Override
	public Optional<Banco> buscar(Long id) {
		return bancos.findById(id).map(BancoMapper::aDominio);
	}

	@Override
	public Map<Long, Banco> listar() {
		Map<Long, Banco> porId = new LinkedHashMap<>();
		bancos.findAllByOrderByNombre().forEach(entidad -> porId.put(entidad.getId(), BancoMapper.aDominio(entidad)));
		return porId;
	}

	@Override
	public boolean estaEnUso(Long id) {
		return bancos.contarTransferencias(id) + bancos.contarCheques(id) > 0;
	}

	@Override
	public void eliminar(Long id) {
		bancos.deleteById(id);
	}
}
