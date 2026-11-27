package com.desafio.armazem.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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

@Entity
public class Movimentacao {

	public enum Operacao {
		ENTRADA, SAIDA
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private LocalDateTime dataHora;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Operacao operacao;

	@Column(nullable = false)
	private BigDecimal quantidade;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoIngrediente tipo;

	@Column(nullable = false)
	private String nomeIngrediente;

	@Column(nullable = false)
	private String responsavel;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "compartimento_id", nullable = false)
	private Compartimento compartimento;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ingrediente_id", nullable = false)
	private Ingrediente ingrediente;

	protected Movimentacao() {
	}

	public Movimentacao(Operacao operacao, BigDecimal quantidade, TipoIngrediente tipo, String nomeIngrediente,
			String responsavel, Compartimento compartimento, Ingrediente ingrediente) {
		this.dataHora = LocalDateTime.now();
		this.operacao = operacao;
		this.quantidade = quantidade;
		this.tipo = tipo;
		this.nomeIngrediente = nomeIngrediente;
		this.responsavel = responsavel;
		this.compartimento = compartimento;
		this.ingrediente = ingrediente;
	}

	public Long getId() {
		return id;
	}

	public LocalDateTime getDataHora() {
		return dataHora;
	}

	public Operacao getOperacao() {
		return operacao;
	}

	public BigDecimal getQuantidade() {
		return quantidade;
	}

	public TipoIngrediente getTipo() {
		return tipo;
	}

	public String getNomeIngrediente() {
		return nomeIngrediente;
	}

	public String getResponsavel() {
		return responsavel;
	}

	public Compartimento getCompartimento() {
		return compartimento;
	}

	public Ingrediente getIngrediente() {
		return ingrediente;
	}
}
