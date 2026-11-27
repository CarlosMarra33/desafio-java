package com.desafio.armazem.controllers.dto;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;

public record ErroResponse(LocalDateTime timestamp, int status, String mensagem) {

	public static ErroResponse of(HttpStatus status, String mensagem) {
		return new ErroResponse(LocalDateTime.now(), status.value(), mensagem);
	}
}
