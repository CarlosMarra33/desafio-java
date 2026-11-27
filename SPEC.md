# Especificação — API Armazém de Ingredientes

Fonte de verdade para o desenvolvimento (SDD). Toda ambiguidade encontrada no
descritivo foi resolvida na seção 6 — itens marcados como **DECISÃO PROPOSTA**
podem ser revistos antes da implementação.

## 1. Objetivo

API RESTful para gerenciar o estoque de ingredientes de uma fábrica de
alimentos: cadastro (entrada), retirada (saída) e consultas de ocupação dos
compartimentos, com histórico completo de movimentações.

## 2. Modelo de domínio

### 2.1 Tipos de ingrediente e capacidades

| Tipo (`TipoIngrediente`) | Código | Capacidade por compartimento | Unidade |
|---|---|---|---|
| `SECO` | `1` | 600 | kg |
| `LIQUIDO` | `2` | 500 | L |
| `REFRIGERADO` | `3` | 400 | kg |

A capacidade é uma função do tipo armazenado — todos os compartimentos têm as
mesmas 3 capacidades possíveis. No `POST /ingredientes`, `tipo` é enviado como
o **código inteiro** (strings são rejeitadas com `400`); nas respostas e nos
query params (`?tipo=`) usa-se o nome do enum.

### 2.2 Entidades

- **Compartimento** — `id` (1–5), `codigo` (`C1`–`C5`). Fixos, criados por
  seed na inicialização. O tipo atualmente armazenado é derivado dos lotes com
  `quantidade > 0` (não é campo persistido).
- **Ingrediente** (lote de estoque) — `id`, `nome`, `tipo`, `quantidade`,
  `compartimento` (FK). Cada `POST /ingredientes` cria um lote novo; lotes
  diferentes do **mesmo tipo** podem coexistir no mesmo compartimento.
- **Movimentacao** (histórico) — `id`, `dataHora`, `operacao`
  (`ENTRADA`/`SAIDA`), `quantidade`, `tipo`, `nomeIngrediente`, `responsavel`,
  `compartimento` (FK), `ingrediente` (FK). Gerada obrigatoriamente junto a
  toda entrada/saída, na mesma transação.

`quantidade` é decimal positivo (`BigDecimal`), sem unidade na API — a unidade
é implícita pelo tipo (kg/L).

## 3. Regras de negócio

- **RN1** — Um compartimento só armazena **um tipo por vez**: só aceita
  entrada do tipo T se estiver vazio ou já armazenar T.
- **RN2** — Capacidade: a soma das quantidades dos lotes do compartimento não
  pode exceder a capacidade do tipo armazenado (600/500/400).
- **RN3** — A trava de tipo vale **somente enquanto houver estoque**:
  "vazio" em RN1 significa que nenhum lote do compartimento tem
  `quantidade > 0`. Estoque zerado libera o compartimento para qualquer
  tipo imediatamente, inclusive no mesmo dia — não há trava por
  dia-calendário nem exceção por tipo (`SECO`/`LIQUIDO`/`REFRIGERADO`
  seguem a mesma regra).
- **RN4** — Toda entrada e saída gera `Movimentacao` obrigatoriamente, com:
  data/hora, operação, quantidade, tipo, ingrediente e responsável.
- **RN5** — Saída só é permitida até o limite da quantidade do lote;
  quantidade deve ser > 0.
- **RN6** — Violações de RN1–RN5 retornam `400` com mensagem clara (o
  descritivo manda 400, que prevalece sobre o 409/422 genérico do AGENTS.md).
- **RN7** — Recurso inexistente (ingrediente, compartimento) retorna `404`.
- **RN8** — Concorrência **está no escopo**: entrada e saída devem ser
  atômicas e corretas sob requisições simultâneas. Entradas concorrentes no
  mesmo compartimento não podem furar RN1–RN3; saídas concorrentes no mesmo
  lote não podem retirar mais que o disponível (RN5). Implementação: lock
  pessimista (`PESSIMISTIC_WRITE`) no `Compartimento` para a entrada e no
  `Ingrediente` (lote) para a saída — serializa por recurso, sem retry.

## 4. Endpoints

Formato de erro padrão (todas as respostas de erro):

```json
{ "timestamp": "2026-11-26T20:00:00", "status": 400, "mensagem": "Compartimento C1 já armazena SECO" }
```

### 4.1 `POST /ingredientes` — entrada de estoque

```json
{ "nome": "Farinha de Trigo", "tipo": 1, "quantidade": 400, "compartimentoId": 1, "responsavel": "pedro" }
```

- Validações: `nome`/`responsavel` `@NotBlank`; `tipo` ∈ {1,2,3} (código do
  enum); `quantidade`
  > 0; `compartimentoId` existe.
- Aplica RN1, RN2, RN3 → `400`. Cria `Ingrediente` + `Movimentacao(ENTRADA)`
  atomicamente.
- **201** → `{ "id", "nome", "tipo", "quantidade", "compartimentoId" }`.

### 4.2 `GET /ingredientes` / `GET /ingredientes/{id}`

- **200** — lista todos os lotes (inclusive `quantidade = 0`, que permanecem
  para integridade do histórico) / um lote por id.
- `404` se o id não existir.

`GET /ingredientes` — **200**:

```json
[ { "id": 1, "nome": "Farinha de Trigo", "tipo": "SECO", "quantidade": 400, "compartimentoId": 1 } ]
```

`GET /ingredientes/{id}` — **200** (mesmo objeto, sem o array):

```json
{ "id": 1, "nome": "Farinha de Trigo", "tipo": "SECO", "quantidade": 400, "compartimentoId": 1 }
```

### 4.3 `POST /ingredientes/{id}/saida` — retirada/venda *(endpoint criado para cobrir gap do descritivo)*

```json
{ "quantidade": 50, "responsavel": "maria" }
```

- `404` se o lote não existir; `400` se `quantidade` > disponível ou <= 0.
- Decrementa o lote e grava `Movimentacao(SAIDA)` na mesma transação.
- **200** → lote atualizado.

### 4.4 `GET /ingredientes/volume`

- **200** — sempre os 3 tipos, mesmo com total zero. Formato conforme o
  exemplo do descritivo:

```json
[
  { "type": "LIQUIDO", "totalQuantity": 200.0 },
  { "type": "REFRIGERADO", "totalQuantity": 150.0 },
  { "type": "SECO", "totalQuantity": 400.0 }
]
```

### 4.5 `GET /compartimentos/disponiveis?tipo=&quantidade=`

- Ambos os parâmetros obrigatórios (`400` se ausentes/inválidos).
- **200** — compartimentos que podem receber `quantidade` de `tipo`: vazio
  (sem lotes com `quantidade > 0`, conforme RN3) ou já com o mesmo tipo, e
  com `espacoDisponivel >= quantidade`.

```json
[ { "id": 2, "codigo": "C2", "tipoArmazenado": null, "capacidade": 600, "espacoDisponivel": 600 } ]
```

### 4.6 `GET /compartimentos/disponiveis-para-venda?tipo=`

- `tipo` obrigatório.
- **200** — apenas compartimentos com `volume > 0` do tipo:

```json
[ { "id": 1, "codigo": "C1", "tipoArmazenado": "SECO", "volumeDisponivel": 400 } ]
```

### 4.7 `GET /historico?sortBy=&order=`

- `sortBy`: `date` (padrão) | `compartimento`. `order`: `asc` | `desc`
  (padrão `desc`). Ordenação secundária: compartimento asc, depois id.
- **200**:

```json
[ { "id": 7, "dataHora": "...", "operacao": "ENTRADA", "quantidade": 400,
    "tipo": "SECO", "nomeIngrediente": "Farinha de Trigo",
    "responsavel": "pedro", "compartimentoId": 1 } ]
```

## 5. Fora de escopo

Autenticação/autorização (`responsavel` é string livre), paginação, edição e
remoção de ingredientes/compartimentos, unidades de medida explícitas na API.

## 6. Ambiguidades do descritivo e decisões

| # | Furo / ambiguidade | Decisão proposta |
|---|---|---|
| A1 | POST usa `"tipo": "SECOS"`; volume usa `"SECO"`/`"LIQUIDO"`/`"REFRIGERADO"` | Enum canônico `SECO`, `LIQUIDO`, `REFRIGERADO`. POST recebe **código int** (`1`/`2`/`3`); respostas serializam o nome do enum; strings rejeitadas no POST (`400`) |
| A2 | `/ingredientes/volume` tem campos em inglês (`type`/`totalQuantity`) e o resto em PT | Seguir o exemplo literalmente — parece contrato fixo do desafio. **Alternativa:** padronizar PT |
| A3 | **Não existe endpoint de saída**, mas o histórico exige `SAIDA` e há consulta "para venda" | Criar `POST /ingredientes/{id}/saida` (seção 4.3). **Alternativa:** `POST /movimentacoes` genérico |
| A4 | "Mesmo período" / "só pode outro tipo amanhã" é indefinido | **Travar só enquanto houver estoque** (decidido): compartimento com estoque zerado aceita qualquer tipo imediatamente; sem dia-calendário e sem exceção para `SECO`. A opção descartada era trava diária apenas para `SECO` |
| A5 | Exemplo usa `"compartimentoId": 1`, mas regras falam em C1–C5 | Compartimentos seed com `id` 1–5 e `codigo` C1–C5; API usa o id numérico |
| A6 | "Ingrediente" não é definido: lote ou catálogo | Lote: cada POST cria um registro; o compartimento agrega a soma dos lotes do mesmo tipo |
| A7 | Conflito de status: descritivo manda `400` para violação de regra; AGENTS.md sugere `409/422` | `400` — o contrato do desafio prevalece |
| A8 | Histórico exige "tipo de ingrediente" — pode ser `tipo` (SECO) ou `nome` (Farinha) | Registrar os dois: `tipo` + `nomeIngrediente` |
| A9 | Ordenação padrão do `/historico` não especificada | `sortBy=date&order=desc`, secundário compartimento |
| A10 | `/ingredientes/volume` deve listar tipos sem estoque? | Sim, sempre os 3 tipos com total 0 |
| A11 | O que acontece com lote zerado por saída total | Permanece com `quantidade = 0` (integridade do histórico); sai das consultas de disponibilidade |
| A12 | Saída por compartimento abrangendo vários lotes | Não implementada — saída é por lote (`ingrediente.id`); venda consulta compartimentos mas retira de um lote |

## 7. Passos de implementação

1. Entidades JPA + enum + seed dos 5 compartimentos
2. DTOs com validação (`@NotBlank`, `@NotNull`, `@Positive`)
3. `IngredienteService` — entrada (RN1–RN3) e saída (RN4–RN5) `@Transactional`,
   com lock pessimista conforme RN8
4. Consultas — volume por tipo, disponíveis, disponíveis-para-venda, histórico
5. Controllers + `@RestControllerAdvice` com formato de erro da seção 4
6. Testes de integração (H2): entrada, saída, trava por estoque (RN3),
   capacidade, histórico, saídas concorrentes no mesmo lote (RN8)
7. README com as decisões de arquitetura (obrigatório pelo AGENTS.md)
