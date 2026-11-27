# Armazém de Ingredientes

API RESTful para gerenciar o estoque de ingredientes de uma fábrica de
alimentos: entrada, saída e consultas de ocupação dos compartimentos, com
histórico completo de movimentações.

Implementação da especificação em [SPEC.md](SPEC.md) (fonte de verdade; as
ambiguidades do descritivo foram resolvidas na seção 6 da SPEC).

## Stack

- Java 21 + Spring Boot 3.5 (Web, Data JPA, Validation)
- MySQL 8.4 via Docker Compose; H2 nos testes
- Maven Wrapper (`./mvnw`)

## Como rodar

```bash
docker compose up db        # sobe o MySQL
./mvnw spring-boot:run      # sobe a API em http://localhost:8080
# ou tudo de uma vez:
docker compose up
```

Testes:

```bash
./mvnw test
```

## Arquitetura

Camadas em `com.desafio.armazem`:

- `controllers` — endpoints REST + `controllers.dto` (records de
  request/response; entidades nunca são expostas)
- `services` — regras de negócio (RN1–RN8) e consultas
- `repositories` — Spring Data JPA
- `entities` — `Compartimento`, `Ingrediente` (lote), `Movimentacao` e o enum
  `TipoIngrediente`
- `exception` — `RegraNegocioException` (400), `RecursoNaoEncontradoException`
  (404) e `GlobalExceptionHandler` (`@RestControllerAdvice`) com o formato de
  erro `{ timestamp, status, mensagem }`
- `config` — seed dos 5 compartimentos (C1–C5, ids 1–5)

## Decisões de desenvolvimento

- **`Ingrediente` é um lote** (A6): cada `POST /ingredientes` cria um registro.
  Lotes do mesmo tipo coexistem no compartimento; lotes zerados permanecem
  com `quantidade = 0` para integridade do histórico e saem das consultas de
  disponibilidade (A11).
- **`tipo` no POST é o código inteiro** (`1`/`2`/`3`) — strings são rejeitadas
  com 400; respostas e query params usam o nome do enum (`SECO`, `LIQUIDO`,
  `REFRIGERADO`) conforme A1.
- **Tipo armazenado é derivado, não persistido**: calculado a partir dos lotes
  com `quantidade > 0`. Estoque zerado libera o compartimento para qualquer
  tipo imediatamente — não há trava por dia-calendário (RN3/A4).
- **Saída é por lote**: `POST /ingredientes/{id}/saida` (endpoint criado em A3;
  saída abrangendo vários lotes não implementada — A12).
- **Concorrência (RN8)**: lock pessimista `PESSIMISTIC_WRITE` no
  `Compartimento` na entrada e no `Ingrediente` (lote) na saída. Serializa por
  recurso, sem retry — entradas concorrentes não furam RN1–RN3 e saídas não
  retiram além do estoque. `Ingrediente` e `Movimentacao` são gravados na
  mesma transação (`@Transactional`), garantindo o histórico obrigatório (RN4).
- **Status HTTP**: `400` para violações de regra de negócio e validação — o
  contrato do desafio prevalece sobre o 409/422 genérico (A7). `404` para
  recursos inexistentes, incluindo `compartimentoId` que não existe no POST
  de entrada (RN7).
- **`/ingredientes/volume` em inglês** (`type`/`totalQuantity`): contrato fixo
  do descritivo (A2). Sempre retorna os 3 tipos, com total 0 quando vazio (A10).
- **Consultas de disponibilidade** (`/compartimentos/disponiveis`,
  `/disponiveis-para-venda`): calculadas em memória a partir de uma única
  query de lotes com `quantidade > 0` agrupados por compartimento — com apenas
  5 compartimentos fixos, isso evita N+1 sem custo relevante.
- **Histórico**: `sortBy=date|compartimento`, `order=asc|desc` (padrão
  `date`/`desc`), desempate por compartimento asc e id (A9). Valores
  inválidos retornam 400.
- **Seed**: `ApplicationRunner` idempotente (`count() == 0`) cria os
  compartimentos — funciona igual em MySQL (`ddl-auto=update`) e H2.

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| POST | `/ingredientes` | Entrada de estoque (201) — `tipo` como código int |
| GET | `/ingredientes` | Lista todos os lotes (inclui zerados) |
| GET | `/ingredientes/{id}` | Um lote por id (404) |
| POST | `/ingredientes/{id}/saida` | Saída de estoque do lote |
| GET | `/ingredientes/volume` | Volume total por tipo (sempre os 3) |
| GET | `/compartimentos/disponiveis?tipo=&quantidade=` | Compartimentos que aceitam a entrada |
| GET | `/compartimentos/disponiveis-para-venda?tipo=` | Compartimentos com volume > 0 do tipo |
| GET | `/historico?sortBy=&order=` | Movimentações ordenadas |

## Testes

- `ArmazemApiIntegrationTest` (`@SpringBootTest` + H2): entrada, saída, trava
  por tipo (RN1), liberação por estoque zerado (RN3), capacidade (RN2),
  histórico, consultas de disponibilidade, saídas concorrentes no mesmo lote
  (RN8) e formato de erro.
- `IngredienteServiceTest` (Mockito): regras RN1–RN5 isoladas com repositories
  mockados.
