package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class ComprobanteRepositoryJpa implements ComprobanteRepository {

	private final ComprobanteSpringData comprobantes;

	@Override
	public Long guardar(Long servicioId, Comprobante comprobante) {
		return comprobantes.save(ComprobanteMapper.aEntidad(null, servicioId, comprobante, List.of())).getId();
	}

	@Override
	public void actualizar(Long id, Comprobante comprobante) {
		ComprobanteEntity guardado = comprobantes.findById(id).orElseThrow();
		comprobantes.save(ComprobanteMapper.aEntidad(id, guardado.getServicioId(), comprobante,
				guardado.getArchivosPDF()));
	}

	@Override
	public Optional<Comprobante> buscar(Long id) {
		return comprobantes.findById(id).map(ComprobanteMapper::aDominio);
	}

	@Override
	public Map<Long, Comprobante> listar(Long servicioId) {
		Map<Long, Comprobante> porId = new LinkedHashMap<>();
		comprobantes.findByServicioIdOrderByFechaEmision(servicioId)
				.forEach(entidad -> porId.put(entidad.getId(), ComprobanteMapper.aDominio(entidad)));
		return porId;
	}

	@Override
	public void eliminar(Long id) {
		comprobantes.deleteById(id);
	}
}
