package com.desafio.armazem.controllers.dto;

import java.math.BigDecimal;

import com.desafio.armazem.entities.TipoIngrediente;

public record CompartimentoDisponivelResponse(Long id, String codigo, TipoIngrediente tipoArmazenado,
		int capacidade, BigDecimal espacoDisponivel) {
}
