package com.desafio.armazem;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.desafio.armazem.controllers.dto.SaidaRequest;
import com.desafio.armazem.repositories.IngredienteRepository;
import com.desafio.armazem.repositories.MovimentacaoRepository;
import com.desafio.armazem.services.IngredienteService;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class ArmazemApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private IngredienteRepository ingredienteRepository;

	@Autowired
	private MovimentacaoRepository movimentacaoRepository;

	@Autowired
	private IngredienteService ingredienteService;

	@BeforeEach
	void limpar() {
		movimentacaoRepository.deleteAll();
		ingredienteRepository.deleteAll();
	}

	private MvcResult entrada(String nome, int tipo, int quantidade, int compartimentoId) throws Exception {
		String body = """
				{"nome": "%s", "tipo": %d, "quantidade": %d, "compartimentoId": %d, "responsavel": "pedro"}
				""".formatted(nome, tipo, quantidade, compartimentoId);
		return mockMvc.perform(post("/ingredientes").contentType(MediaType.APPLICATION_JSON).content(body))
				.andReturn();
	}

	private long criarLote(String nome, int tipo, int quantidade, int compartimentoId) throws Exception {
		MvcResult result = entrada(nome, tipo, quantidade, compartimentoId);
		assertEquals(201, result.getResponse().getStatus(), result.getResponse().getContentAsString());
		return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
	}

	private void saida(long id, int quantidade, int expectedStatus) throws Exception {
		String body = """
				{"quantidade": %d, "responsavel": "maria"}
				""".formatted(quantidade);
		mockMvc.perform(post("/ingredientes/{id}/saida", id).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().is(expectedStatus));
	}

	@Test
	void entradaCriaLoteCom201() throws Exception {
		mockMvc.perform(post("/ingredientes").contentType(MediaType.APPLICATION_JSON).content("""
				{"nome": "Farinha de Trigo", "tipo": 1, "quantidade": 400, "compartimentoId": 1, "responsavel": "pedro"}
				"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.nome").value("Farinha de Trigo"))
				.andExpect(jsonPath("$.tipo").value("SECO"))
				.andExpect(jsonPath("$.quantidade").value(400))
				.andExpect(jsonPath("$.compartimentoId").value(1));

		assertEquals(1, movimentacaoRepository.count());
		assertEquals("ENTRADA", movimentacaoRepository.findAll().get(0).getOperacao().name());
	}

	@Test
	void entradaRejeitaTipoComoString() throws Exception {
		mockMvc.perform(post("/ingredientes").contentType(MediaType.APPLICATION_JSON).content("""
				{"nome": "Farinha", "tipo": "SECO", "quantidade": 100, "compartimentoId": 1, "responsavel": "pedro"}
				"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").exists());
	}

	@Test
	void entradaRejeitaTipoDivergenteRN1() throws Exception {
		criarLote("Farinha", 1, 100, 1);
		MvcResult result = entrada("Óleo", 2, 100, 1);
		assertEquals(400, result.getResponse().getStatus());
		assertTrue(result.getResponse().getContentAsString().contains("já armazena SECO"));
	}

	@Test
	void compartimentoZeradoLiberaOutroTipoRN3() throws Exception {
		long loteId = criarLote("Farinha", 1, 100, 1);
		saida(loteId, 100, 200);
		// estoque zerado: LIQUIDO deve ser aceito imediatamente (RN3)
		criarLote("Óleo", 2, 200, 1);
	}

	@Test
	void entradaRejeitaCapacidadeExcedidaRN2() throws Exception {
		criarLote("Farinha", 1, 500, 1);
		MvcResult result = entrada("Açúcar", 1, 200, 1);
		assertEquals(400, result.getResponse().getStatus());
		assertTrue(result.getResponse().getContentAsString().contains("Capacidade excedida"));
	}

	@Test
	void entradaRejeitaCompartimentoInexistente() throws Exception {
		MvcResult result = entrada("Farinha", 1, 100, 99);
		assertEquals(404, result.getResponse().getStatus());
	}

	@Test
	void saidaDecrementaLoteEAplicaRN5() throws Exception {
		long loteId = criarLote("Farinha", 1, 100, 1);
		saida(loteId, 40, 200);
		assertEquals(0, new BigDecimal("60")
				.compareTo(ingredienteRepository.findById(loteId).orElseThrow().getQuantidade()));

		saida(loteId, 200, 400); // acima do estoque (RN5)
		saida(999L, 10, 404);
		assertEquals(2, movimentacaoRepository.count()); // ENTRADA + SAIDA
		assertEquals("SAIDA", movimentacaoRepository.findAll().get(1).getOperacao().name());
	}

	@Test
	void listagemEBuscaPorId() throws Exception {
		long loteId = criarLote("Farinha", 1, 100, 1);
		mockMvc.perform(get("/ingredientes"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));
		mockMvc.perform(get("/ingredientes/{id}", loteId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Farinha"));
		mockMvc.perform(get("/ingredientes/{id}", 999L))
				.andExpect(status().isNotFound());
	}

	@Test
	void volumeSempreRetornaOs3Tipos() throws Exception {
		mockMvc.perform(get("/ingredientes/volume"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(3)));

		criarLote("Farinha", 1, 400, 1);
		mockMvc.perform(get("/ingredientes/volume"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[2].type").value("SECO"))
				.andExpect(jsonPath("$[2].totalQuantity").value(400));
	}

	@Test
	void disponiveisFiltraPorTipoECapacidade() throws Exception {
		criarLote("Farinha", 1, 500, 1); // C1 com SECO, espaco 100

		mockMvc.perform(get("/compartimentos/disponiveis").param("tipo", "SECO").param("quantidade", "50"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(5))); // C1 (mesmo tipo, cabe) + C2-C5 vazios

		mockMvc.perform(get("/compartimentos/disponiveis").param("tipo", "LIQUIDO").param("quantidade", "50"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(4))); // C1 excluído (outro tipo)

		mockMvc.perform(get("/compartimentos/disponiveis").param("tipo", "SECO").param("quantidade", "200"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(4))); // C1 não cabe 200 (espaco 100)

		mockMvc.perform(get("/compartimentos/disponiveis").param("tipo", "SECO"))
				.andExpect(status().isBadRequest()); // quantidade ausente
	}

	@Test
	void disponiveisParaVendaSoComVolumePositivo() throws Exception {
		criarLote("Farinha", 1, 400, 1);

		mockMvc.perform(get("/compartimentos/disponiveis-para-venda").param("tipo", "SECO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].codigo").value("C1"))
				.andExpect(jsonPath("$[0].volumeDisponivel").value(400));

		mockMvc.perform(get("/compartimentos/disponiveis-para-venda").param("tipo", "LIQUIDO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void historicoOrdenadoPorDataDesc() throws Exception {
		long loteId = criarLote("Farinha", 1, 100, 1);
		saida(loteId, 10, 200);

		mockMvc.perform(get("/historico"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].operacao").value("SAIDA")) // mais recente primeiro (desc)
				.andExpect(jsonPath("$[0].responsavel").value("maria"))
				.andExpect(jsonPath("$[0].tipo").value("SECO"))
				.andExpect(jsonPath("$[0].nomeIngrediente").value("Farinha"))
				.andExpect(jsonPath("$[1].operacao").value("ENTRADA"));

		mockMvc.perform(get("/historico").param("sortBy", "invalido"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void saidasConcorrentesNoMesmoLoteNaoFuramEstoqueRN8() throws Exception {
		long loteId = criarLote("Farinha", 1, 100, 1);

		int threads = 2;
		CountDownLatch largada = new CountDownLatch(1);
		ConcurrentLinkedQueue<Object> resultados = new ConcurrentLinkedQueue<>();
		ExecutorService executor = Executors.newFixedThreadPool(threads);
		for (int i = 0; i < threads; i++) {
			executor.submit(() -> {
				try {
					largada.await();
					resultados.add(ingredienteService.saida(loteId, new SaidaRequest(new BigDecimal("60"), "maria")));
				} catch (Exception e) {
					resultados.add(e);
				}
			});
		}
		largada.countDown();
		executor.shutdown();
		assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));

		long sucessos = resultados.stream().filter(r -> !(r instanceof Exception)).count();
		assertEquals(1, sucessos, "apenas uma saída de 60 cabe no estoque de 100");
		assertEquals(0, new BigDecimal("40")
				.compareTo(ingredienteRepository.findById(loteId).orElseThrow().getQuantidade()));
		assertEquals(2, movimentacaoRepository.count(), "1 ENTRADA + 1 SAIDA");
	}

	@Test
	void lotesZeradosPermanecemNaListagem() throws Exception {
		long loteId = criarLote("Farinha", 1, 100, 1);
		saida(loteId, 100, 200);
		mockMvc.perform(get("/ingredientes"))
				.andExpect(jsonPath("$[0].quantidade").value(0));
	}
}
