package com.desafio.armazem.controllers.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.desafio.armazem.entities.Movimentacao;
import com.desafio.armazem.entities.TipoIngrediente;

public record MovimentacaoResponse(Long id, LocalDateTime dataHora, Movimentacao.Operacao operacao,
		BigDecimal quantidade, TipoIngrediente tipo, String nomeIngrediente, String responsavel,
		Long compartimentoId) {

	public static MovimentacaoResponse of(Movimentacao m) {
		return new MovimentacaoResponse(m.getId(), m.getDataHora(), m.getOperacao(), m.getQuantidade(), m.getTipo(),
				m.getNomeIngrediente(), m.getResponsavel(), m.getCompartimento().getId());
	}
}
