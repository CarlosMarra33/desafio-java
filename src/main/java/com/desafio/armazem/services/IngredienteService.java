package com.desafio.armazem.services;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.desafio.armazem.controllers.dto.EntradaRequest;
import com.desafio.armazem.controllers.dto.IngredienteResponse;
import com.desafio.armazem.controllers.dto.SaidaRequest;
import com.desafio.armazem.controllers.dto.VolumeResponse;
import com.desafio.armazem.entities.Compartimento;
import com.desafio.armazem.entities.Ingrediente;
import com.desafio.armazem.entities.Movimentacao;
import com.desafio.armazem.entities.TipoIngrediente;
import com.desafio.armazem.exception.RecursoNaoEncontradoException;
import com.desafio.armazem.exception.RegraNegocioException;
import com.desafio.armazem.repositories.CompartimentoRepository;
import com.desafio.armazem.repositories.IngredienteRepository;
import com.desafio.armazem.repositories.MovimentacaoRepository;

@Service
public class IngredienteService {

	@Autowired
	private IngredienteRepository ingredienteRepository;

	@Autowired
	private CompartimentoRepository compartimentoRepository;

	@Autowired
	private MovimentacaoRepository movimentacaoRepository;

	@Transactional
	public IngredienteResponse entrada(EntradaRequest request) {
		TipoIngrediente tipo = TipoIngrediente.fromCodigo(request.tipo());
		// Lock pessimista no compartimento serializa entradas concorrentes (RN8)
		Compartimento compartimento = compartimentoRepository.findByIdForUpdate(request.compartimentoId())
				.orElseThrow(() -> new RecursoNaoEncontradoException(
						"Compartimento não encontrado: " + request.compartimentoId()));

		List<Ingrediente> lotesEmEstoque = ingredienteRepository
				.findByCompartimentoIdAndQuantidadeGreaterThan(compartimento.getId(), BigDecimal.ZERO);
		if (!lotesEmEstoque.isEmpty() && lotesEmEstoque.get(0).getTipo() != tipo) {
			throw new RegraNegocioException("Compartimento " + compartimento.getCodigo() + " já armazena "
					+ lotesEmEstoque.get(0).getTipo());
		}

		BigDecimal ocupado = lotesEmEstoque.stream()
				.map(Ingrediente::getQuantidade)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal capacidade = BigDecimal.valueOf(tipo.getCapacidade());
		if (ocupado.add(request.quantidade()).compareTo(capacidade) > 0) {
			throw new RegraNegocioException("Capacidade excedida no compartimento " + compartimento.getCodigo()
					+ ": ocupado " + ocupado + " de " + capacidade);
		}

		Ingrediente ingrediente = ingredienteRepository
				.save(new Ingrediente(request.nome(), tipo, request.quantidade(), compartimento));
		movimentacaoRepository.save(new Movimentacao(Movimentacao.Operacao.ENTRADA, request.quantidade(), tipo,
				request.nome(), request.responsavel(), compartimento, ingrediente));
		return IngredienteResponse.of(ingrediente);
	}

	@Transactional
	public IngredienteResponse saida(Long id, SaidaRequest request) {
		// Lock pessimista no lote serializa saídas concorrentes (RN8)
		Ingrediente ingrediente = ingredienteRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Ingrediente não encontrado: " + id));
		if (request.quantidade().compareTo(ingrediente.getQuantidade()) > 0) {
			throw new RegraNegocioException("Quantidade solicitada (" + request.quantidade()
					+ ") maior que o estoque do lote (" + ingrediente.getQuantidade() + ")");
		}
		ingrediente.setQuantidade(ingrediente.getQuantidade().subtract(request.quantidade()));
		movimentacaoRepository.save(new Movimentacao(Movimentacao.Operacao.SAIDA, request.quantidade(),
				ingrediente.getTipo(), ingrediente.getNome(), request.responsavel(), ingrediente.getCompartimento(),
				ingrediente));
		return IngredienteResponse.of(ingrediente);
	}

	public List<IngredienteResponse> listar() {
		return ingredienteRepository.findAll().stream().map(IngredienteResponse::of).toList();
	}

	public IngredienteResponse buscar(Long id) {
		return ingredienteRepository.findById(id)
				.map(IngredienteResponse::of)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Ingrediente não encontrado: " + id));
	}

	public List<VolumeResponse> volumePorTipo() {
		Map<TipoIngrediente, BigDecimal> totais = new EnumMap<>(TipoIngrediente.class);
		for (Ingrediente i : ingredienteRepository.findByQuantidadeGreaterThan(BigDecimal.ZERO)) {
			totais.merge(i.getTipo(), i.getQuantidade(), BigDecimal::add);
		}
		// Ordem alfabética do enum para bater com o exemplo da SPEC (LIQUIDO, REFRIGERADO, SECO)
		return java.util.Arrays.stream(TipoIngrediente.values())
				.sorted(java.util.Comparator.comparing(Enum::name))
				.map(t -> new VolumeResponse(t, totais.getOrDefault(t, BigDecimal.ZERO)))
				.toList();
	}
}
