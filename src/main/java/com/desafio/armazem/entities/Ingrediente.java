package com.desafio.armazem.entities;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * Lote de estoque. Cada POST /ingredientes cria um lote; lotes do mesmo tipo
 * podem coexistir no mesmo compartimento. Lotes zerados permanecem para
 * integridade do histórico.
 */
@Entity
public class Ingrediente {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String nome;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoIngrediente tipo;

	@Column(nullable = false)
	private BigDecimal quantidade;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "compartimento_id", nullable = false)
	private Compartimento compartimento;

	protected Ingrediente() {
	}

	public Ingrediente(String nome, TipoIngrediente tipo, BigDecimal quantidade, Compartimento compartimento) {
		this.nome = nome;
		this.tipo = tipo;
		this.quantidade = quantidade;
		this.compartimento = compartimento;
	}

	public Long getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	public TipoIngrediente getTipo() {
		return tipo;
	}

	public BigDecimal getQuantidade() {
		return quantidade;
	}

	public Compartimento getCompartimento() {
		return compartimento;
	}

	public void setQuantidade(BigDecimal quantidade) {
		this.quantidade = quantidade;
	}
}
