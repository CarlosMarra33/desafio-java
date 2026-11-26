# Roadmap — Desafio Armazém de Ingredientes
## Roteiro de gravação: você orquestra, o Devin executa

> **Tese central da gravação**: sênior não é quem digita mais rápido — é quem
> especifica bem, delega a implementação e verifica com rigor. Você vai usar
> o Devin como um "dev pleno" que você coordena: **você dá o contexto e as
> decisões de negócio, ele escreve o código, você revisa o diff e valida
> o comportamento**. Isso é literalmente o workflow sênior de hoje.
>
> Diga isso na abertura do vídeo. É honesto, é moderno e é defensável.

---

## O loop que você repete em todas as fases

```
1. PROMPT   → você dá contexto + decisão + restrições (não "faz um CRUD")
2. AGENTE   → Devin implementa enquanto você narra o que ele está fazendo
3. REVIEW   → você lê o diff em voz alta, aponta o que gostou e o que mandaria mudar
4. VERIFY   → você roda o app/testes você mesmo e confirma o comportamento
5. COMMIT   → commit com mensagem que conta a história
```

> 💬 **Frase-âncora para repetir durante o vídeo**: *"O agente escreve o
> código, mas a responsabilidade é minha. Eu só aceito o output depois de
> revisar o diff e verificar o comportamento — igual faria com PR de um
> colega pleno."*

---

## Pré-gravação

- [ ] Docker rodando (✔ verificado: Docker 29 + Compose v5 — MySQL E o app sobem via `docker compose up`; JDK local é opcional, mas ajuda a IDE)
- [ ] JDK 21 instalado só pra IDE dar autocomplete/compilação rápida (o build oficial acontece dentro do Docker)
- [ ] Devin aberto nesta pasta do projeto
- [ ] Texto do desafio extraído (`_desafio_texto.txt` já existe aqui)
- [ ] `gh` autenticado para o repo no final
- [ ] Postman/Insomnia ou navegador para testar endpoints manualmente

---

## FASE 0 — Decisões de negócio: VOCÊ decide, não o agente (~10 min)

**Não peça código ainda.** A parte mais sênior do vídeo é você ditando as
decisões que o agente vai implementar. Digite as decisões no chat do Devin
(viram instrução permanente) — assim a especificação aparece na gravação.

### Ação de abertura da gravação:

O **`AGENTS.md` já existe na raiz do projeto** — é o arquivo de contexto e
regras que o Devin lê automaticamente em toda sessão. Abra-o na tela e
narrre: você escreveu a constituição do projeto ANTES de qualquer código.
Ele contém: stack fechada, as decisões de negócio, arquitetura, convenções
obrigatórias e o que o agente não pode fazer.

> 💬 *"Antes do primeiro commit de código, eu defino o AGENTS.md — contexto,
> decisões fechadas e limites pro agente. É o mesmo onboarding que eu faria
> com um dev novo: contexto primeiro, código depois. E fica versionado — a
> especificação viaja junto com o projeto."*

### As 5 decisões (já escritas no AGENTS.md — confirme-as em voz alta):

1. **Enum**: PDF usa `"SECOS"` num exemplo e `"SECO"`/`"LIQUIDO"`/`"REFRIGERADO"`
   noutro → padronizar **`SECO`, `LIQUIDO`, `REFRIGERADO`**.
2. **Regra do dia**: compartimento fica vinculado ao último tipo que ocupou
   até o fim do dia da última movimentação. Virou o dia → aceita qualquer tipo.
3. **Saída não tem endpoint no PDF** → criar `POST /ingredientes/{id}/saida`
   (ou `POST /movimentacoes` — sua escolha, documente).
4. **Múltiplos ingredientes por compartimento**: sim, se mesmo tipo e couber.
5. **`POST /ingredientes` = operação de ENTRADA** (gera histórico na mesma
   transação).

### PROMPT 0 (cole adaptado ao chat do Devin):

```
Contexto: desafio técnico Java Pleno — API REST de armazém de ingredientes
(o texto completo está em _desafio_texto.txt nesta pasta, leia ele).

Antes de codar, quero alinhar as decisões de negócio. Analise o texto do
desafio e me devolva: (1) ambiguidades que você encontrou, (2) proposta de
modelo de dados, (3) onde a concorrência é um risco. Não escreva código ainda.
```

> 💬 **Narração enquanto o agente responde**: *"Primeiro eu faço o agente
> pensar comigo sobre o domínio. Se ele encontrar ambiguidade que eu não vi,
> melhor ainda — mas quem decide sou eu."*

### REVIEW da fase 0:
- Compare as ambiguidades que o Devin listou com as suas 5. Mencione as que
  bateram e as que ele achou a mais — isso mostra critério.
- Corrija qualquer decisão dele que divergir da sua, **no chat, em voz alta**.

---

## FASE 1 — Bootstrap (~10 min)

### PROMPT 1:

```
Pode implementar. Decisões fechadas:

- Spring Boot 3.x, Java 21, Maven
- Tudo em Docker: docker-compose.yml com dois serviços —
  `db` (MySQL 8, database `armazem`, volume, healthcheck) e
  `app` (build do Dockerfile, depends_on db healthy, porta 8080)
- Dockerfile multi-stage: stage 1 maven:3.9-eclipse-temurin-21 faz o build;
  stage 2 eclipse-temurin:21-jre roda só o JAR. Imagem final enxuta.
- Datasource via env vars com defaults (SPRING_DATASOURCE_URL etc.) — no
  compose o app aponta pro serviço `db`, localmente aponta pra localhost
- Deps: Spring Web, Spring Data JPA, MySQL Connector, Validation.
  H2 apenas em scope de teste (testes rodam sem Docker).
- Package-by-feature: compartimento/, ingrediente/, movimentacao/, shared/
- Enum TipoIngrediente: SECO(600kg), LIQUIDO(500L), REFRIGERADO(400kg)
- Os 5 compartimentos C1–C5 são seedados na inicialização

Crie o projeto e valide com `docker compose up --build` — quero ver o app
conectando no MySQL. Commit "chore: bootstrap".
```

> 💬 **Narração**: *"O docker-compose é o contrato de execução do projeto:
> quem clona roda `docker compose up` e tem banco + app de pé, sem instalar
> Java nem MySQL. O Dockerfile é multi-stage — Maven compila num stage, o JAR
> roda num JRE enxuto no outro: imagem final pequena, sem toolchain de build.
> E H2 só no scope de teste: testes autocontidos, sem depender do Docker.
> Cada decisão tem um motivo, e eu sei dizer qual é."*

### REVIEW:
- Abra o `pom.xml`: MySQL Connector presente, H2 com `<scope>test</scope>`,
  nenhuma dep extra? Aponte isso.
- Abra o `Dockerfile`: multi-stage real (build com Maven, runtime só JRE)?
  Imagem final não deveria carregar Maven nem JDK.
- Abra o `docker-compose.yml`: `app` com `depends_on` + `condition:
  service_healthy` no `db`? Sem isso o app sobe antes do MySQL aceitar
  conexão e morre no boot — detalhe que parece bobo e derruba muito projeto.
- `application.properties`: credenciais com default + env var — nada hardcoded
  sem fallback, nada de secret commitado.
- `tree`/`ls` da estrutura de pacotes: package-by-feature respeitado?
- Verifique você mesmo: `docker compose up --build` no seu terminal, o app
  conecta no MySQL e responde no 8080?

---

## FASE 2 — Domínio (~15 min)

### PROMPT 2:

```
Modele o domínio:

- Compartimento: nome (C1..C5), tipoAtual (null = vazio), volumeOcupado,
  dataUltimaMovimentacao
- Ingrediente: nome, tipo, quantidade, compartimento
- Movimentacao: dataHora, operacao (ENTRADA/SAIDA), quantidade,
  tipoIngrediente, responsavel, compartimento
- Capacidade mora no enum TipoIngrediente — fonte única de verdade
- Seed dos compartimentos C1–C5 no startup

Commit separado: "feat: modelagem do domínio".
```

> 💬 **Narração**: *"Duas decisões aqui valem ouro na avaliação: capacidade
> no enum (um lugar só pra mudar a regra) e a movimentação como log de
> auditoria imutável — o estado pode até ser recalculado a partir dela."*

### REVIEW (faça na tela, é conteúdo):
- Abra o enum e as entities. Comente: *"Ele separou Movimentacao de
  Ingrediente — certo, um é evento e outro é estado."*
- Procure o que mandaria mudar: campo faltando? `dataUltimaMovimentacao` no
  lugar certo? **Diga pelo menos um ponto de atenção** — review passiva de
  tudo parece desatenção, não confiança.

---

## FASE 3 — Regras de negócio + concorrência (~25 min, o clímax)

### PROMPT 3:

```
Agora as regras de negócio no service, com estas exigências:

1. Entrada (POST /ingredientes): valida compartimento existe, tipo compatível
   (mesmo tipo do compartimento OU compartimento livre porque virou o dia),
   capacidade (ocupado + quantidade <= capacidade do tipo). Erro = 400 com
   mensagem que diz os números ("disponível 150, solicitado 400").
2. Saída (POST /ingredientes/{id}/saida): valida quantidade suficiente.
3. Não existe movimentação sem histórico: ingrediente + atualização do
   compartimento + movimentacao na MESMA transação (@Transactional).
4. Concorrência: lock pessimista (PESSIMISTIC_WRITE) na leitura do
   compartimento. Justificativa: só 5 linhas de contenção, correção >
   throughput aqui.
5. Mensagens de erro claras via @RestControllerAdvice + ProblemDetail (RFC 7807).

Commit: "feat: regras de negócio com lock e tratamento de erros".
```

> 💬 **Narração (essa é a cena)**: *"O caso que mata esse sistema sem lock:
> duas entradas de 400kg simultâneas num compartimento de 600kg. As duas leem
> 0 ocupado, as duas passam, e você vendeu 800kg num espaço de 600. Lock
> pessimista no compartimento: contenção em 5 linhas é barata, e correção vale
> mais que throughput aqui. Num sistema com milhares de compartimentos eu
> repensaria para lock otimista — trade-off sempre tem contexto."*

### REVIEW:
- Peça pro Devin te mostrar o método da entrada e leia em voz alta.
- Confirme: as 3 escritas estão dentro de **um** `@Transactional`?
- Confirme: o lock está na **leitura** do compartimento (repository), não
  depois?
- Se algo divergir, corrija pelo chat na hora — *isso* é a parte que mais
  parece sênior na gravação.

---

## FASE 4 — Endpoints restantes (~15 min)

### PROMPT 4:

```
Complete a API:

- GET /ingredientes e GET /ingredientes/{id}
- GET /ingredientes/volume → total por tipo
- GET /compartimentos/disponiveis?quantidade=&tipo= → com espaço livre
  suficiente (respeitando a regra do tipo/dia)
- GET /compartimentos/disponiveis-para-venda?tipo= → volume > 0 daquele tipo
- GET /historico com sortBy (data/compartimento) e order (asc/desc) —
  whitelist nos campos de sort, nada de sort arbitrário
- DTOs separados das entities; Bean Validation nos requests

Commit: "feat: endpoints de consulta".
```

> 💬 **Narração**: *"Dois detalhes que pleno deixa passar: entity não vaza pra
> API (DTO separado) e o sortBy é whitelist — parâmetro de ordenação solto é
> vetor de injection."*

### REVIEW + VERIFY:
- **Aqui você testa manualmente.** Suba o app e faça no terminal/navegador:
  `POST /ingredientes` com 400kg de seco → depois tente 300kg → veja o 400
  com a mensagem. Erro bonito na tela é a melhor prova de qualidade.
- GET /ingredientes/volume deve bater com o que você inseriu.

---

## FASE 5 — Testes (~20 min)

### PROMPT 5:

```
Testes, nessa ordem de prioridade:

1. Integração (@SpringBootTest + MockMvc/TestRestTemplate): fluxo feliz de
   cada endpoint + os erros 400 principais
2. Unidade do service: capacidade excedida, tipo misto, regra do dia seguinte,
   saída maior que estoque
3. Concorrência: ExecutorService com N threads de entrada simultânea no mesmo
   compartimento; assert final: volume nunca excede capacidade

Nomes descritivos em português ou inglês, padroniza. Commit: "test: regras
de negócio e concorrência". Rode tudo e me mostra verde.
```

> 💬 **Narração**: *"O teste de concorrência é o diferencial explícito do
> PDF e o que quase ninguém entrega. 'Funciona na minha máquina' vs 'funciona
> sob contenção' — o teste prova o segundo."*

### VERIFY:
- Não aceite "os testes passam" no texto — **você roda `mvn test` no seu
  terminal** e mostra verde na gravação.

---

## FASE 6 — Polish (~15 min)

### PROMPT 6:

```
Acabamento:

1. springdoc-openapi (Swagger UI) — documentação viva da API
2. Se der pra fazer rápido e simples: uma página HTML/JS estática servida
   pelo Spring consumindo os endpoints. Sem framework, sem build — uma
   página só. Se ficar complexo, corta e me avisa.
3. README: como rodar com UM comando (`docker compose up --build`), mais a
   opção de dev local, decisões de negócio que eu passei, arquitetura, e uma
   seção honesta "o que faria com mais tempo"

Commit: "docs: README e Swagger".
```

> 💬 **Narração**: *"Frontend: decido deliberadamente por uma página estática.
> React aqui seria over-engineering pra um desafio de backend — dizer o que
> você NÃO fez e por quê também é decisão de arquitetura."*

---

## FASE 7 — Entrega (~10 min)

### PROMPT 7:

```
Crie o repo no GitHub com gh (privado ou público), faça push de tudo e me
mostra o histórico de commits.
```

- Mostre `git log --oneline` na tela: a sequência bootstrap → domínio →
  regras → API → testes → docs **é a história que você conta**.
- **Teste final de verdade**: clone o repo em outra pasta, rode só
  `docker compose up --build`, espere os dois serviços subirem e faça uma
  requisição. Na câmera. É a prova mais forte de reprodutibilidade que existe.
  > 💬 *"O README só está pronto quando uma máquina limpa roda o projeto
  > só com ele — e aqui 'só com ele' significa literalmente um comando."*
- Adicione o colaborador/e-mail informado na entrevista.

---

## Regras de ouro para orquestrar o agente na gravação

1. **Um prompt por fase, nunca "faz o desafio inteiro".** Prompts pequenos
   com decisões fechadas = output revisável. Prompt gigante = você perde o
   controle e a gravação fica sem narrativa.
2. **Reveja todo diff em voz alta antes de aceitar.** Encontre pelo menos um
   ponto para questionar por fase — "aqui eu faria diferente, ajusta X".
   Review que não acha nada é review mal feita.
3. **Corrija o agente publicamente quando errar.** Quando o Devin fizer algo
   fora da spec, corrija no chat explicando por quê. Esse é o momento mais
   sênior do vídeo inteiro.
4. **Você executa os comandos de verificação**, não o agente: sobe o app,
  roda `mvn test`, faz as requisições. Autoridade demonstrada.
5. **Commits são seus e contam história** — peça pro agente fazer commit por
   fase com mensagens descritivas.
6. **Seja honesto sobre a ferramenta.** "Uso agente de IA como multiplicador;
   minha contribuição é spec, decisão e verificação." Empresas boas valorizam
   isso; fingir que não usou e não saber explicar o código depois é o único
   cenário em que você perde.

## Se o tempo apertar, corte nesta ordem

frontend → Swagger → teste de concorrência → testes de integração.
**Nunca** corte: regras de negócio corretas, tratamento de erro, README.

## Estimativa

~2h30 a 3h30 (o agente acelera a implementação; o tempo vai pra spec, review
e verificação — que é exatamente o que você quer mostrar).
