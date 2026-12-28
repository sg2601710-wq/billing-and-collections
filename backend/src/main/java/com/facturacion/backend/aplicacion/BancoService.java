package com.facturacion.backend.aplicacion;

import com.facturacion.backend.dominio.Banco;
import com.facturacion.backend.dominio.ReglaDeNegocioException;
import com.facturacion.backend.puertos.in.GestionarBancos;
import com.facturacion.backend.puertos.in.NoEncontradoException;
import com.facturacion.backend.puertos.out.BancoRepository;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class BancoService implements GestionarBancos {

	private final BancoRepository bancos;

	@Override
	public Long registrar(Banco banco) {
		verificarQueNoSeRepita(null, banco);
		return bancos.guardar(banco);
	}

	@Override
	public void modificar(Long id, Banco banco) {
		buscar(id);
		verificarQueNoSeRepita(id, banco);
		bancos.actualizar(id, banco);
	}

	@Override
	public void eliminar(Long id) {
		Banco banco = buscar(id);
		if (bancos.estaEnUso(id)) {
			throw new ReglaDeNegocioException("No se puede eliminar «" + banco.getNombre()
					+ "» porque hay cobros que lo usan. Si el nombre está mal, modificalo.");
		}
		bancos.eliminar(id);
	}

	@Override
	@Transactional(readOnly = true)
	public Banco buscar(Long id) {
		return bancos.buscar(id).orElseThrow(() -> new NoEncontradoException(
				"El banco no existe o fue eliminado. Actualizá el listado."));
	}

	@Override
	@Transactional(readOnly = true)
	public Map<Long, Banco> listar() {
		return bancos.listar();
	}

	private void verificarQueNoSeRepita(Long id, Banco banco) {
		bancos.listar().forEach((otroId, otro) -> {
			if (!otroId.equals(id) && banco.esElMismoQue(otro)) {
				throw new ReglaDeNegocioException("Ya existe el banco «" + otro.getNombre() + "».");
			}
		});
	}
}
