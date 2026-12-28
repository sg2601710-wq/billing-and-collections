package com.facturacion.backend.adaptadores.out.persistencia;

import com.facturacion.backend.dominio.Banco;
import com.facturacion.backend.dominio.Comprobante;
import com.facturacion.backend.dominio.Empresa;
import com.facturacion.backend.dominio.Factura;
import com.facturacion.backend.dominio.Pago;
import com.facturacion.backend.puertos.out.EmpresaRepository;
import com.facturacion.backend.puertos.out.PagoRepository;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class PagoRepositoryJpa implements PagoRepository {

	private final PagoSpringData pagos;
	private final EmpresaSpringData filasDeEmpresas;
	private final BancoSpringData bancos;
	private final ComprobanteSpringData comprobantes;
	private final EmpresaRepository empresas;

	@Override
	public Long guardar(Pago pago) {
		return pagos.save(aEntidad(null, pago)).getId();
	}

	@Override
	public void actualizar(Long id, Pago pago) {
		pagos.save(aEntidad(id, pago));
	}

	@Override
	public Optional<Pago> buscar(Long id) {
		return pagos.findById(id)
				.map(entidad -> PagoMapper.aDominio(entidad, empresas.buscar(entidad.getEmpresaId()).orElseThrow()));
	}

	@Override
	public Map<Long, Pago> listar() {
		return aDominio(pagos.findAllByOrderByFechaPago(), empresas.listar());
	}

	@Override
	public Map<Long, Pago> listar(Long empresaId) {
		return aDominio(pagos.findByEmpresaIdOrderByFechaPago(empresaId));
	}

	@Override
	public Map<Long, Pago> listarPorComprobante(Long comprobanteId) {
		return aDominio(pagos.findByComprobante(comprobanteId));
	}

	@Override
	public void eliminar(Long id) {
		pagos.deleteById(id);
	}

	@Override
	public Map<Long, Pago> listarPorDeudora(Long empresaId) {
		return aDominio(pagos.findByDeudora(empresaId));
	}

	@Override
	public Map<Long, Pago> listarPorNumeroDeOperacion(String nro) {
		return aDominio(pagos.findByNroOperacion(nro));
	}

	@Override
	public Map<Long, Pago> listarCheques() {
		return aDominio(pagos.findCheques());
	}

	private Map<Long, Pago> aDominio(List<PagoEntity> entidades) {
		return aDominio(entidades, new HashMap<>());
	}

	/** Busca las empresas que falten en el mapa. */
	private Map<Long, Pago> aDominio(List<PagoEntity> entidades, Map<Long, Empresa> porEmpresa) {
		Map<Long, Pago> porId = new LinkedHashMap<>();
		entidades.forEach(entidad -> porId.put(entidad.getId(), PagoMapper.aDominio(entidad, porEmpresa
				.computeIfAbsent(entidad.getEmpresaId(), id -> empresas.buscar(id).orElseThrow()))));
		return porId;
	}

	// El dominio no tiene ids: cada fila se busca por los datos que la identifican.

	private PagoEntity aEntidad(Long id, Pago pago) {
		return PagoMapper.aEntidad(id, idDe(pago.getEmpresa()), pago, this::filaDe, this::filaDe);
	}

	private Long idDe(Empresa empresa) {
		return filasDeEmpresas.findByNombreAndCuit(empresa.getNombre(), empresa.getCuit())
				.orElseThrow(() -> new IllegalArgumentException("La empresa del pago no está guardada"))
				.getId();
	}

	private BancoEntity filaDe(Banco banco) {
		return bancos.findByNombre(banco.getNombre())
				.orElseThrow(() -> new IllegalArgumentException("El banco no está guardado: " + banco.getNombre()));
	}

	private ComprobanteEntity filaDe(Comprobante comprobante) {
		if (comprobante.getNro() == null) {
			throw new IllegalArgumentException("No se puede acreditar un pago a un comprobante sin número");
		}
		Class<?> tipo = comprobante instanceof Factura ? FacturaEntity.class : ReciboEntity.class;
		return comprobantes.findByNro(comprobante.getNro()).stream().filter(tipo::isInstance).findFirst()
				.orElseThrow(() -> new IllegalArgumentException(
						"El comprobante no está guardado: " + comprobante.getNro()));
	}
}
