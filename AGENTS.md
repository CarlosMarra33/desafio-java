# Regras do projeto — Armazém de Ingredientes

## Contexto

API RESTful para gerenciar estoque e armazenamento de ingredientes de uma
fábrica de alimentos. Funcionalidades: cadastro, movimentação (entrada/saída)
e consulta de ingredientes, com histórico de movimentações.

### Regras de negócio do armazém

- O armazém tem exatamente 5 compartimentos: `C1`, `C2`, `C3`, `C4` e `C5`.
- Cada compartimento tem capacidade máxima definida por tipo de ingrediente
  (ex.: secos, líquidos, refrigerados).
- Um compartimento só pode armazenar **um tipo de ingrediente por vez**.

## Stack

- Java 21 + Spring Boot 3.5 (Web, Data JPA, Validation)
- MySQL 8.4 (produção) via Docker Compose; H2 nos testes
- Maven Wrapper (`./mvnw`)
- Banco sobe com `docker compose up db`; app com `docker compose up` ou
  `./mvnw spring-boot:run`

## Arquitetura

Arquitetura em camadas, pacote base `com.desafio.armazem`:

- `controllers` — endpoints REST, sem lógica de negócio
- `controllers.dto` — request/response da API, dentro do pacote de
  controllers (não expor entidades diretamente)
- `services` — regras de negócio e validações de domínio
- `repositories` — acesso a dados (Spring Data JPA)
- `entities` — entidades JPA
- `exception` — exceções de domínio + handler global

## Padrões obrigatórios

- Usar anotações Spring: `@RestController`, `@Service`, `@Repository`,
  `@Transactional` (nos métodos de service que alteram estado).
- Toda resposta com status HTTP adequado: `201` no create, `204` no delete,
  `400` validação, `404` não encontrado, `409`/`422` regra de negócio.
- Todos os erros tratados em um `@RestControllerAdvice` global, retornando
  corpo JSON consistente com mensagem clara e legível (nunca stack trace).
- Validação de entrada com `spring-boot-starter-validation` (`@Valid`,
  `@NotNull`, `@NotBlank` etc.) nos DTOs.
- Toda decisão de desenvolvimento/arquitetura deve ser documentada no README.
- O agente sempre deve pensar em casos de concorrencia e garantir a integridade dos dados.
- O agente deve sempre pensar na performance e otimizar o código.

## Testes

- **Testes de integração (H2)** — `@SpringBootTest` com banco H2. Cenários
  obrigatórios: entrada, saída, trava por estoque (RN3), capacidade,
  histórico e saídas concorrentes no mesmo lote (RN8).
- **Testes unitários** — usar **Mockito** (`@ExtendWith(MockitoExtension.class)`
  ou `@WebMvcTest` com `@MockitoBean`), sem H2. Isolar a camada testada
  mockando repositories/services.
