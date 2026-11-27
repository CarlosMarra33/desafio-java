package com.desafio.armazem.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/**
 * Compartimento fixo do armazém (C1-C5, ids 1-5, criados por seed).
 * O tipo armazenado não é persistido: é derivado dos lotes com quantidade > 0.
 */
@Entity
public class Compartimento {

	@Id
	private Long id;

	@Column(nullable = false, unique = true)
	private String codigo;

	protected Compartimento() {
	}

	public Compartimento(Long id, String codigo) {
		this.id = id;
		this.codigo = codigo;
	}

	public Long getId() {
		return id;
	}

	public String getCodigo() {
		return codigo;
	}
}
