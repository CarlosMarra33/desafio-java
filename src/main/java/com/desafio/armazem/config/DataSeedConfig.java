package com.desafio.armazem.config;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.desafio.armazem.controllers.dto.EntradaRequest;
import com.desafio.armazem.entities.Compartimento;
import com.desafio.armazem.repositories.CompartimentoRepository;
import com.desafio.armazem.repositories.IngredienteRepository;
import com.desafio.armazem.services.IngredienteService;

@Configuration
public class DataSeedConfig {

	@Bean
	ApplicationRunner seedData(CompartimentoRepository compartimentos, IngredienteRepository ingredientes,
			IngredienteService service) {
		return (ApplicationArguments args) -> {
			if (compartimentos.count() == 0) {
				compartimentos.saveAll(List.of(
						new Compartimento(1L, "C1"),
						new Compartimento(2L, "C2"),
						new Compartimento(3L, "C3"),
						new Compartimento(4L, "C4"),
						new Compartimento(5L, "C5")));
			}
			if (ingredientes.count() > 0) {
				return;
			}
			// Via service para gerar Movimentacao de ENTRADA e respeitar RN1/RN2. C5 fica vazio.
			List.of(
					new EntradaRequest("Farinha de Trigo", 1, new BigDecimal("400"), 1L, "seed"),
					new EntradaRequest("Açúcar", 1, new BigDecimal("150"), 1L, "seed"),
					new EntradaRequest("Óleo de Soja", 2, new BigDecimal("200"), 2L, "seed"),
					new EntradaRequest("Leite", 2, new BigDecimal("150"), 2L, "seed"),
					new EntradaRequest("Manteiga", 3, new BigDecimal("120"), 3L, "seed"),
					new EntradaRequest("Queijo Minas", 3, new BigDecimal("80"), 3L, "seed"),
					new EntradaRequest("Sal", 1, new BigDecimal("90"), 4L, "seed"),
					new EntradaRequest("Fermento em Pó", 1, new BigDecimal("60"), 4L, "seed"))
					.forEach(service::entrada);
		};
	}
}
