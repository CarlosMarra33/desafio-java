package com.desafio.armazem.controllers;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.desafio.armazem.controllers.dto.CompartimentoDisponivelResponse;
import com.desafio.armazem.controllers.dto.CompartimentoVendaResponse;
import com.desafio.armazem.entities.TipoIngrediente;
import com.desafio.armazem.services.CompartimentoService;

@RestController
@RequestMapping("/compartimentos")
public class CompartimentoController {
	
	@Autowired
	private CompartimentoService compartimentoService;

	@GetMapping("/disponiveis")
	public List<CompartimentoDisponivelResponse> disponiveis(@RequestParam TipoIngrediente tipo,
			@RequestParam BigDecimal quantidade) {
		return compartimentoService.disponiveis(tipo, quantidade);
	}

	@GetMapping("/disponiveis-para-venda")
	public List<CompartimentoVendaResponse> disponiveisParaVenda(@RequestParam TipoIngrediente tipo) {
		return compartimentoService.disponiveisParaVenda(tipo);
	}
}
