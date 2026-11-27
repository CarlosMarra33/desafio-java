package com.desafio.armazem.controllers.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SaidaRequest(
		@NotNull(message = "quantidade é obrigatória") @Positive(message = "quantidade deve ser maior que zero") BigDecimal quantidade,
		@NotBlank(message = "responsavel é obrigatório") String responsavel) {
}
