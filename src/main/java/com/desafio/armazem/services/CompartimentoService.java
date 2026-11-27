package com.desafio.armazem.services;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.desafio.armazem.controllers.dto.CompartimentoDisponivelResponse;
import com.desafio.armazem.controllers.dto.CompartimentoVendaResponse;
import com.desafio.armazem.entities.Ingrediente;
import com.desafio.armazem.entities.TipoIngrediente;
import com.desafio.armazem.exception.RegraNegocioException;
import com.desafio.armazem.repositories.CompartimentoRepository;
import com.desafio.armazem.repositories.IngredienteRepository;

@Service
public class CompartimentoService {

	@Autowired
	private CompartimentoRepository compartimentoRepository;

	@Autowired
	private IngredienteRepository ingredienteRepository;

	public List<CompartimentoDisponivelResponse> disponiveis(TipoIngrediente tipo, BigDecimal quantidade) {
		if (quantidade == null || quantidade.signum() <= 0) {
			throw new RegraNegocioException("quantidade deve ser maior que zero");
		}
		Map<Long, List<Ingrediente>> lotesPorCompartimento = lotesEmEstoquePorCompartimento();
		return compartimentoRepository.findAll(Sort.by("id")).stream()
				.map(c -> {
					List<Ingrediente> lotes = lotesPorCompartimento.getOrDefault(c.getId(), List.of());
					TipoIngrediente armazenado = lotes.isEmpty() ? null : lotes.get(0).getTipo();
					if (armazenado != null && armazenado != tipo) {
						return null;
					}
					BigDecimal ocupado = somar(lotes);
					BigDecimal espaco = BigDecimal.valueOf(tipo.getCapacidade()).subtract(ocupado);
					if (espaco.compareTo(quantidade) < 0) {
						return null;
					}
					return new CompartimentoDisponivelResponse(c.getId(), c.getCodigo(), armazenado,
							tipo.getCapacidade(), espaco);
				})
				.filter(Objects::nonNull)
				.toList();
	}

	public List<CompartimentoVendaResponse> disponiveisParaVenda(TipoIngrediente tipo) {
		Map<Long, List<Ingrediente>> lotesPorCompartimento = lotesEmEstoquePorCompartimento();
		return compartimentoRepository.findAll(Sort.by("id")).stream()
				.map(c -> {
					List<Ingrediente> lotes = lotesPorCompartimento.getOrDefault(c.getId(), List.of());
					BigDecimal volume = somar(lotes);
					if (lotes.isEmpty() || lotes.get(0).getTipo() != tipo || volume.signum() <= 0) {
						return null;
					}
					return new CompartimentoVendaResponse(c.getId(), c.getCodigo(), tipo, volume);
				})
				.filter(Objects::nonNull)
				.toList();
	}

	private Map<Long, List<Ingrediente>> lotesEmEstoquePorCompartimento() {
		return ingredienteRepository.findByQuantidadeGreaterThan(BigDecimal.ZERO).stream()
				.collect(Collectors.groupingBy(i -> i.getCompartimento().getId()));
	}

	private BigDecimal somar(List<Ingrediente> lotes) {
		return lotes.stream().map(Ingrediente::getQuantidade).reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
