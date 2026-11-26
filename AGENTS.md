# AGENTS.md — Armazém de Ingredientes

Contexto e regras deste projeto. Leia antes de escrever código.

## O que é este projeto

API REST (desafio técnico) para gerenciar estoque de ingredientes de uma
fábrica de alimentos. 5 compartimentos fixos (C1–C5) que armazenam um tipo
de ingrediente por vez, com controle de capacidade, histórico de
movimentações e regras de negócio específicas. O texto completo do desafio
está em `_desafio_texto.txt`.

## Stack (fechada — não mude sem justificar)

- Java 21 + Spring Boot 3.x + Maven
- Spring Web, Spring Data JPA, Bean Validation, MySQL Connector
- MySQL 8 via `docker-compose.yml` (serviço `db`); app também roda em
  container (serviço `app`, Dockerfile multi-stage)
- H2 **somente em scope de teste** — testes não dependem do Docker
- Não adicionar dependências sem necessidade clara. Se precisar, explique o porquê antes.

## Decisões de negócio (fechadas)

1. Enum de tipos padronizado: `SECO`, `LIQUIDO`, `REFRIGERADO` (o PDF era
   inconsistente: "SECOS" vs "SECO"). Capacidade máxima mora no enum:
   SECO=600, LIQUIDO=500, REFRIGERADO=400.
2. Compartimento armazena **um tipo por vez**. Fica vinculado ao último tipo
   que ocupou até o fim do dia da última movimentação; virou o dia → aceita
   qualquer tipo. Controlado por `tipoAtual` + `dataUltimaMovimentacao`.
3. `POST /ingredientes` é a operação de **ENTRADA** (já carrega quantidade
   e responsável). A saída tem endpoint próprio.
4. Vários ingredientes podem ocupar o mesmo compartimento se forem do mesmo
   tipo e couber na capacidade.
5. Capacidade e ocupação são do **compartimento** (`volumeOcupado`
   materializado, atualizado na mesma transação) — não calculadas por soma.

## Arquitetura

Package-by-feature, monolito em camadas:

```
compartimento/  entity + repository + service + controller
ingrediente/    entity + repository + service + controller + dto/
movimentacao/   entity (log append-only) + repository + controller
shared/         TipoIngrediente (enum), GlobalExceptionHandler, config
```

- `Compartimento` é o agregado de consistência: tipo, capacidade e regra do
  dia são verificados através dele. Lock pessimista (`PESSIMISTIC_WRITE`)
  na leitura do compartimento durante entrada/saída.
- `Movimentacao` é audit log imutável: ENT entrada/SAIDA, data/hora,
  quantidade, tipo, responsável. Toda entrada/saída grava movimentação na
  **mesma transação** — sem histórico, a operação não existe.
- Transações ficam na borda do service (`@Transactional`). Controller delega,
  service decide, repository só persiste.

## Convenções obrigatórias

- **DTOs separados das entities** — entity nunca sai na API.
- Validação de entrada com Bean Validation (`@NotNull`, `@Positive`...) nos DTOs.
- Erros via `@RestControllerAdvice` global retornando **ProblemDetail (RFC 7807)**.
  Violação de regra de negócio = 400 com mensagem que diga os números
  ("disponível 150, solicitado 400").
- `sortBy`/`order` do `/historico` passam por **whitelist** de campos —
  nunca sort arbitrário.
- Commits em Conventional Commits (`feat:`, `test:`, `chore:`, `docs:`).
- Testes para toda regra de negócio nova; nomes descritivos
  (`deveRejeitarEntradaQuandoCapacidadeExcedida`).

## Comandos

```bash
docker compose up --build    # sobe MySQL + app (porta 8080)
./mvnw test                  # testes (H2, sem Docker)
./mvnw spring-boot:run       # dev local (MySQL precisa estar de pé)
```

## O que NÃO fazer

- Não misturar tipos de ingrediente no mesmo compartimento no mesmo dia.
- Não gravar entrada/saída sem gravar a Movimentacao junto.
- Não expor entity em endpoint, não usar `@Autowired` em campo (injeção por construtor).
- Não criar camadas/abstrações "para o futuro" — o PDF pede o que pede.
