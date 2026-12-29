package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.puertos.out.ComprobanteRepository;
import java.util.HashMap;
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
		reasignar(id, comprobantes.findById(id).orElseThrow().getServicioId(), comprobante);
	}

	@Override
	public void reasignar(Long id, Long servicioId, Comprobante comprobante) {
		comprobantes.save(ComprobanteMapper.aEntidad(id, servicioId, comprobante,
				comprobantes.findById(id).orElseThrow().getArchivosPDF()));
	}

	@Override
	public Optional<Comprobante> buscar(Long id) {
		return comprobantes.findById(id).map(ComprobanteMapper::aDominio);
	}

	@Override
	public Map<Long, Comprobante> listar(Long servicioId) {
		return aDominio(comprobantes.findByServicioIdOrderByFechaEmision(servicioId));
	}

	@Override
	public Map<Long, Comprobante> listarPorNumero(String nro) {
		return aDominio(comprobantes.findByNro(nro));
	}

	@Override
	public Map<Long, Map<Long, Comprobante>> listarPorServicio() {
		Map<Long, Map<Long, Comprobante>> porServicio = new HashMap<>();
		comprobantes.findAllByOrderByFechaEmision().forEach(entidad -> porServicio
				.computeIfAbsent(entidad.getServicioId(), id -> new LinkedHashMap<>())
				.put(entidad.getId(), ComprobanteMapper.aDominio(entidad)));
		return porServicio;
	}

	private static Map<Long, Comprobante> aDominio(List<ComprobanteEntity> entidades) {
		Map<Long, Comprobante> porId = new LinkedHashMap<>();
		entidades.forEach(entidad -> porId.put(entidad.getId(), ComprobanteMapper.aDominio(entidad)));
		return porId;
	}

	@Override
	public List<Long> idsDePdf(Long id) {
		return comprobantes.findById(id).orElseThrow().getArchivosPDF().stream().map(ArchivoPDFEntity::getId).toList();
	}

	@Override
	public void eliminar(Long id) {
		comprobantes.deleteById(id);
	}
}
