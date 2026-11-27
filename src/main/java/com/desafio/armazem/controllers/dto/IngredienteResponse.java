package com.desafio.armazem.controllers.dto;

import java.math.BigDecimal;

import com.desafio.armazem.entities.Ingrediente;
import com.desafio.armazem.entities.TipoIngrediente;

public record IngredienteResponse(Long id, String nome, TipoIngrediente tipo, BigDecimal quantidade,
		Long compartimentoId) {

	public static IngredienteResponse of(Ingrediente ingrediente) {
		return new IngredienteResponse(ingrediente.getId(), ingrediente.getNome(), ingrediente.getTipo(),
				ingrediente.getQuantidade(), ingrediente.getCompartimento().getId());
	}
}
