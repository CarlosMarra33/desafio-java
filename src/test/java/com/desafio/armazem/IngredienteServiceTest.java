package com.desafio.armazem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.desafio.armazem.controllers.dto.EntradaRequest;
import com.desafio.armazem.controllers.dto.SaidaRequest;
import com.desafio.armazem.entities.Compartimento;
import com.desafio.armazem.entities.Ingrediente;
import com.desafio.armazem.entities.TipoIngrediente;
import com.desafio.armazem.exception.RecursoNaoEncontradoException;
import com.desafio.armazem.exception.RegraNegocioException;
import com.desafio.armazem.repositories.CompartimentoRepository;
import com.desafio.armazem.repositories.IngredienteRepository;
import com.desafio.armazem.repositories.MovimentacaoRepository;
import com.desafio.armazem.services.IngredienteService;

@ExtendWith(MockitoExtension.class)
class IngredienteServiceTest {

	@Mock
	private IngredienteRepository ingredienteRepository;

	@Mock
	private CompartimentoRepository compartimentoRepository;

	@Mock
	private MovimentacaoRepository movimentacaoRepository;

	@InjectMocks
	private IngredienteService service;

	private final Compartimento c1 = new Compartimento(1L, "C1");

	private EntradaRequest entrada(int tipo, int quantidade) {
		return new EntradaRequest("Farinha", tipo, new BigDecimal(quantidade), 1L, "pedro");
	}

	@Test
	void entradaEmCompartimentoVazioAceitaQualquerTipo() {
		when(compartimentoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(c1));
		when(ingredienteRepository.findByCompartimentoIdAndQuantidadeGreaterThan(1L, BigDecimal.ZERO))
				.thenReturn(List.of());
		when(ingredienteRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		service.entrada(entrada(1, 400));

		verify(movimentacaoRepository).save(any());
	}

	@Test
	void entradaRejeitaTipoDivergenteDoArmazenado() {
		Ingrediente loteSeco = new Ingrediente("Farinha", TipoIngrediente.SECO, new BigDecimal("100"), c1);
		when(compartimentoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(c1));
		when(ingredienteRepository.findByCompartimentoIdAndQuantidadeGreaterThan(1L, BigDecimal.ZERO))
				.thenReturn(List.of(loteSeco));

		RegraNegocioException ex = assertThrows(RegraNegocioException.class, () -> service.entrada(entrada(2, 50)));
		assertEquals("Compartimento C1 já armazena SECO", ex.getMessage());
		verify(ingredienteRepository, never()).save(any());
	}

	@Test
	void entradaRejeitaQuandoCapacidadeExcedida() {
		Ingrediente loteSeco = new Ingrediente("Farinha", TipoIngrediente.SECO, new BigDecimal("500"), c1);
		when(compartimentoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(c1));
		when(ingredienteRepository.findByCompartimentoIdAndQuantidadeGreaterThan(1L, BigDecimal.ZERO))
				.thenReturn(List.of(loteSeco));

		assertThrows(RegraNegocioException.class, () -> service.entrada(entrada(1, 200)));
		verify(ingredienteRepository, never()).save(any());
	}

	@Test
	void entradaRetorna404ParaCompartimentoInexistente() {
		when(compartimentoRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

		assertThrows(RecursoNaoEncontradoException.class,
				() -> service.entrada(new EntradaRequest("Farinha", 1, new BigDecimal("10"), 99L, "pedro")));
	}

	@Test
	void entradaRejeitaCodigoDeTipoInvalido() {
		assertThrows(RegraNegocioException.class, () -> service.entrada(entrada(9, 100)));
	}

	@Test
	void saidaDecrementaLoteEGeraMovimentacao() {
		Ingrediente lote = new Ingrediente("Farinha", TipoIngrediente.SECO, new BigDecimal("100"), c1);
		when(ingredienteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(lote));

		service.saida(1L, new SaidaRequest(new BigDecimal("40"), "maria"));

		assertEquals(new BigDecimal("60"), lote.getQuantidade());
		verify(movimentacaoRepository).save(any());
	}

	@Test
	void saidaRejeitaQuantidadeAcimaDoEstoque() {
		Ingrediente lote = new Ingrediente("Farinha", TipoIngrediente.SECO, new BigDecimal("100"), c1);
		when(ingredienteRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(lote));

		assertThrows(RegraNegocioException.class,
				() -> service.saida(1L, new SaidaRequest(new BigDecimal("101"), "maria")));
		assertEquals(new BigDecimal("100"), lote.getQuantidade());
		verify(movimentacaoRepository, never()).save(any());
	}

	@Test
	void saidaRetorna404ParaLoteInexistente() {
		when(ingredienteRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

		assertThrows(RecursoNaoEncontradoException.class,
				() -> service.saida(99L, new SaidaRequest(new BigDecimal("10"), "maria")));
	}
}
