package com.desafio.armazem.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.desafio.armazem.controllers.dto.MovimentacaoResponse;
import com.desafio.armazem.services.MovimentacaoService;

@RestController
@RequestMapping("/historico")
public class HistoricoController {

	@Autowired
	private MovimentacaoService movimentacaoService;

	@GetMapping
	public List<MovimentacaoResponse> historico(@RequestParam(defaultValue = "date") String sortBy,
			@RequestParam(defaultValue = "desc") String order) {
		return movimentacaoService.historico(sortBy, order);
	}
}
