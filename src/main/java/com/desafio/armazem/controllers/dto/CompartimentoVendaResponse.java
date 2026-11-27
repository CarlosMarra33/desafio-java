package com.desafio.armazem.controllers.dto;

import java.math.BigDecimal;

import com.desafio.armazem.entities.TipoIngrediente;

public record CompartimentoVendaResponse(Long id, String codigo, TipoIngrediente tipoArmazenado,
		BigDecimal volumeDisponivel) {
}
