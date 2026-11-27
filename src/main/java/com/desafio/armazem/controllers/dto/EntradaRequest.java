package com.desafio.armazem.controllers.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EntradaRequest(
		@NotBlank(message = "nome é obrigatório") String nome,
		@NotNull(message = "tipo é obrigatório") Integer tipo,
		@NotNull(message = "quantidade é obrigatória") @Positive(message = "quantidade deve ser maior que zero") BigDecimal quantidade,
		@NotNull(message = "compartimentoId é obrigatório") Long compartimentoId,
		@NotBlank(message = "responsavel é obrigatório") String responsavel) {
}
