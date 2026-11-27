package com.desafio.armazem.controllers.dto;

import java.math.BigDecimal;

import com.desafio.armazem.entities.TipoIngrediente;

/**
 * Campos em inglês propositalmente: contrato fixo do descritivo (SPEC A2).
 */
public record VolumeResponse(TipoIngrediente type, BigDecimal totalQuantity) {
}
