package com.desafio.armazem.entities;

import com.desafio.armazem.exception.RegraNegocioException;

public enum TipoIngrediente {
	SECO(1, 600),
	LIQUIDO(2, 500),
	REFRIGERADO(3, 400);

	private final int codigo;
	private final int capacidade;

	TipoIngrediente(int codigo, int capacidade) {
		this.codigo = codigo;
		this.capacidade = capacidade;
	}

	public int getCodigo() {
		return codigo;
	}

	public int getCapacidade() {
		return capacidade;
	}

	public static TipoIngrediente fromCodigo(Integer codigo) {
		if (codigo != null) {
			for (TipoIngrediente tipo : values()) {
				if (tipo.codigo == codigo) {
					return tipo;
				}
			}
		}
		throw new RegraNegocioException("Tipo de ingrediente inválido: " + codigo);
	}
}
