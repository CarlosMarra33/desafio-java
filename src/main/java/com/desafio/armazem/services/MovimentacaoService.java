package com.desafio.armazem.services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.desafio.armazem.controllers.dto.MovimentacaoResponse;
import com.desafio.armazem.exception.RegraNegocioException;
import com.desafio.armazem.repositories.MovimentacaoRepository;

@Service
public class MovimentacaoService {

	@Autowired
	private MovimentacaoRepository movimentacaoRepository;

	public List<MovimentacaoResponse> historico(String sortBy, String order) {
		if (!"date".equals(sortBy) && !"compartimento".equals(sortBy)) {
			throw new RegraNegocioException("sortBy inválido: " + sortBy + " (use 'date' ou 'compartimento')");
		}
		if (!"asc".equals(order) && !"desc".equals(order)) {
			throw new RegraNegocioException("order inválido: " + order + " (use 'asc' ou 'desc')");
		}
		Sort.Direction direction = "asc".equals(order) ? Sort.Direction.ASC : Sort.Direction.DESC;
		Sort sort = "compartimento".equals(sortBy)
				? Sort.by(direction, "compartimento.id").and(Sort.by("id"))
				: Sort.by(direction, "dataHora").and(Sort.by("compartimento.id")).and(Sort.by("id"));
		return movimentacaoRepository.findAll(sort).stream().map(MovimentacaoResponse::of).toList();
	}
}
