package com.desafio.armazem.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.desafio.armazem.controllers.dto.EntradaRequest;
import com.desafio.armazem.controllers.dto.IngredienteResponse;
import com.desafio.armazem.controllers.dto.SaidaRequest;
import com.desafio.armazem.controllers.dto.VolumeResponse;
import com.desafio.armazem.services.IngredienteService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/ingredientes")
public class IngredienteController {

	@Autowired
	private IngredienteService ingredienteService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public IngredienteResponse entrada(@Valid @RequestBody EntradaRequest request) {
		return ingredienteService.entrada(request);
	}

	@GetMapping
	public List<IngredienteResponse> listar() {
		return ingredienteService.listar();
	}

	@GetMapping("/volume")
	public List<VolumeResponse> volume() {
		return ingredienteService.volumePorTipo();
	}

	@GetMapping("/{id}")
	public IngredienteResponse buscar(@PathVariable Long id) {
		return ingredienteService.buscar(id);
	}

	@PostMapping("/{id}/saida")
	public IngredienteResponse saida(@PathVariable Long id, @Valid @RequestBody SaidaRequest request) {
		return ingredienteService.saida(id, request);
	}
}
