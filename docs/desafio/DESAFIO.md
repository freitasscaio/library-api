# Desafio: API de Biblioteca com Spring Boot

Construa uma API REST que cadastra autores e livros, controla o estoque de exemplares e registra empréstimos e devoluções, com multa por atraso.

Este documento é a especificação completa. Ele diz **quais classes criar, o que cada uma tem e quais regras cada uma cumpre**. A implementação é sua. Uma solução de referência está na pasta `src` deste repositório: consulte só depois de terminar.

**Nível:** estágio / júnior.

---

## Sumário

1. [Antes de começar](#1-antes-de-começar)
2. [Visão geral](#2-visão-geral)
3. [Entidades](#3-entidades)
4. [DTOs](#4-dtos)
5. [Autor](#5-autor-author)
6. [Livro](#6-livro-book)
7. [Empréstimo](#7-empréstimo-loan)
8. [Exceções e erros](#8-exceções-e-erros)
9. [Ordem de desenvolvimento](#9-ordem-de-desenvolvimento)
10. [Critérios de aceite](#10-critérios-de-aceite)

---

## 1. Antes de começar

**Stack**

- Java 21
- Spring Boot 4
- Dependências: Spring Web, Spring Data JPA, Validation, PostgreSQL Driver
- PostgreSQL
- Postman ou Insomnia para testar

**Regras do desafio**

- Sem Lombok: escreva construtores, getters, setters, `equals` e `hashCode` (só pelo `id`).
- O Controller **nunca** devolve uma entidade: sempre um DTO.
- Toda regra de negócio fica no **Service** ou na **própria entidade**. O Controller não tem `if`.
- A senha do banco não vai para o código: use variáveis de ambiente.

**Configuração** (`application.properties`)

```properties
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
```

**Pacotes**

```text
com.seunome.library
├── controllers     AuthorController, BookController, LoanController
├── dtos            *RequestDTO e *ResponseDTO
├── exceptions      exceções, StandardError, ValidationError, FieldMessage, handler
├── models          Author, Book, Loan, LoanStatus
├── repositories    AuthorRepository, BookRepository, LoanRepository
└── services        AuthorService, BookService, LoanService
```

---

## 2. Visão geral

Um **autor** escreve vários **livros**. Cada livro pode ter vários **empréstimos** ao longo do tempo.

![Modelo de domínio](img/dominio.png)

Toda requisição percorre o mesmo caminho:

```text
Cliente ──JSON──> Controller ──DTO──> Service ──entidade──> Repository ──> PostgreSQL
                                         │
                                         └── lança exceção ──> ResourceExceptionHandler ──> JSON de erro
```

---

## 3. Entidades

Pacote `models`. Todas as entidades usam `@Id` com `@GeneratedValue(strategy = GenerationType.IDENTITY)`.

### 3.1 `Author`

Tabela `tb_author`.

| Atributo | Tipo | Observação |
| --- | --- | --- |
| `id` | `Long` | Gerado pelo banco |
| `name` | `String` | |
| `nationality` | `String` | |
| `books` | `List<Book>` | `@OneToMany(mappedBy = "author")`, já inicializada com `new ArrayList<>()`, só getter |

Sem métodos de regra de negócio.

### 3.2 `Book`

Tabela `tb_book`.

| Atributo | Tipo | Observação |
| --- | --- | --- |
| `id` | `Long` | Gerado pelo banco |
| `title` | `String` | |
| `isbn` | `String` | `@Column(unique = true)` |
| `yearOfPublication` | `Integer` | |
| `totalQuantity` | `Integer` | Quantos exemplares a biblioteca tem |
| `availableQuantity` | `Integer` | Quantos estão na estante agora |
| `author` | `Author` | `@ManyToOne` + `@JoinColumn(name = "author_id")` |
| `loans` | `List<Loan>` | `@OneToMany(mappedBy = "book", cascade = CascadeType.REMOVE)`, só getter |

**Métodos**

| Método | O que faz |
| --- | --- |
| `boolean isAvailable()` | Devolve `true` se `availableQuantity` for maior que zero |
| `void removeCopy()` | Tira um exemplar da estante. Se o livro **não** estiver disponível, lança `BusinessException("Livro indisponível")`. Senão, diminui `availableQuantity` em 1 |
| `void returnCopy()` | Devolve um exemplar à estante: aumenta `availableQuantity` em 1 |

> Um **livro** é o título cadastrado. Um **exemplar** é cada cópia física. Retirar um exemplar não apaga o livro: só diminui a quantidade na estante.

### 3.3 `Loan`

Tabela `tb_loan`.

| Atributo | Tipo | Observação |
| --- | --- | --- |
| `id` | `Long` | Gerado pelo banco |
| `readerName` | `String` | Nome de quem pegou o livro |
| `loanDate` | `LocalDate` | Dia do empréstimo |
| `expectedReturnDate` | `LocalDate` | **Prazo**: quando o livro deveria voltar |
| `returnDate` | `LocalDate` | Quando o livro **voltou de fato**. Fica `null` enquanto não for devolvido |
| `loanStatus` | `LoanStatus` | `@Enumerated(EnumType.STRING)` |
| `book` | `Book` | `@ManyToOne` + `@JoinColumn(name = "book_id")` |

**Métodos**

| Método | O que faz |
| --- | --- |
| `boolean isLate()` | `true` quando o status é `ACTIVE` **e** hoje é depois do `expectedReturnDate` |
| `Double calculateFine()` | Se `returnDate` for `null`, devolve `0.0`. Senão, conta os dias entre `expectedReturnDate` e `returnDate`: se for maior que zero, devolve dias × 2.0; senão, `0.0` |

> **Atenção às duas datas:** `expectedReturnDate` é o prazo, preenchido na criação. `returnDate` é a devolução real, preenchida só na devolução. Trocar uma pela outra é o erro mais comum deste desafio.

### 3.4 `LoanStatus` (enum)

`ACTIVE` · `RETURNED`

---

## 4. DTOs

Pacote `dtos`. O cliente **nunca** envia `id` próprio, datas ou quantidade disponível: quem calcula esses valores é o sistema.

| DTO | Campos | Validações |
| --- | --- | --- |
| `AuthorRequestDTO` | `name`, `nationality` | `@NotBlank` nos dois |
| `AuthorResponseDTO` | `id`, `name`, `nationality` | — |
| `BookRequestDTO` | `title`, `isbn`, `yearOfPublication`, `totalQuantity`, `authorId` | `@NotBlank` em `title` e `isbn` · `@NotNull` em `yearOfPublication` e `authorId` · `@NotNull` + `@Positive` em `totalQuantity` |
| `BookResponseDTO` | `id`, `isbn`, `title`, `yearOfPublication`, `totalQuantity`, `availableQuantity`, `authorName` | — |
| `LoanRequestDTO` | `bookId`, `readerName` | `@NotNull` em `bookId` · `@NotBlank` em `readerName` |
| `LoanResponseDTO` | `id`, `bookTitle`, `readerName`, `loanDate`, `expectedReturnDate`, `returnDate`, `loanStatus`, `fine` | — |

> `authorId` e `bookId` não são o id do recurso que está sendo criado. São **referências** a outro registro: o cliente precisa dizer de qual autor é o livro, e qual livro está sendo emprestado.

---

## 5. Autor (`Author`)

![Camadas do autor](img/author.png)

### `AuthorRepository`

Interface que estende `JpaRepository<Author, Long>`. Não precisa de métodos extras.

### `AuthorService`

| Método | Recebe | Devolve | O que faz |
| --- | --- | --- | --- |
| `insert` | `AuthorRequestDTO` | `AuthorResponseDTO` | Cria o `Author` com `id` nulo, salva e devolve o DTO do autor **salvo** |
| `findAll` | — | `List<AuthorResponseDTO>` | Lista todos |
| `findById` | `Long id` | `AuthorResponseDTO` | Busca um |
| `update` | `Long id`, `AuthorRequestDTO` | `AuthorResponseDTO` | **Busca** o autor existente, altera só os campos do DTO com os setters e salva |
| `delete` | `Long id` | `void` | Aplica a regra A2 e apaga |
| `findEntityById` | `Long id` | `Author` | Busca a **entidade** ou lança `ResourceNotFoundException`. Usado pelos outros métodos e pelo `BookService` |

**Regras**

| Código | Regra | Se violar |
| --- | --- | --- |
| A1 | Autor inexistente | `ResourceNotFoundException` → 404 |
| A2 | Autor com livros cadastrados não pode ser excluído | `BusinessException` → 422 |

`update` e `delete` usam `@Transactional`.

### `AuthorController` — `/authors`

| Método | Rota | Corpo | Sucesso |
| --- | --- | --- | --- |
| GET | `/authors` | — | 200 |
| GET | `/authors/{id}` | — | 200 |
| POST | `/authors` | `AuthorRequestDTO` com `@Valid` | 201 |
| PUT | `/authors/{id}` | `AuthorRequestDTO` com `@Valid` | 200 |
| DELETE | `/authors/{id}` | — | 204, sem corpo |

---

## 6. Livro (`Book`)

![Camadas do livro](img/book.png)

### `BookRepository`

Interface que estende `JpaRepository<Book, Long>`, com mais um método:

| Método | Para quê |
| --- | --- |
| `boolean existsByIsbn(String isbn)` | Saber se o ISBN já existe, sem trazer o livro do banco |

### `BookService`

Depende de `BookRepository` e de `AuthorService`.

| Método | Recebe | Devolve | O que faz |
| --- | --- | --- | --- |
| `insert` | `BookRequestDTO` | `BookResponseDTO` | Valida B2, busca o autor (B1), cria o livro com `availableQuantity = totalQuantity` (B3) e salva |
| `findAll` | `Boolean available` | `List<BookResponseDTO>` | Filtro **opcional**: `null` devolve todos; `true` ou `false` devolve só os livros cujo `isAvailable()` é igual ao filtro |
| `findById` | `Long id` | `BookResponseDTO` | Busca um |
| `update` | `Long id`, `BookRequestDTO` | `BookResponseDTO` | Valida B4 e B5, busca o autor e **depois** altera os campos |
| `delete` | `Long id` | `void` | Valida B6 e apaga. A cascata apaga junto o histórico de empréstimos |
| `findEntityById` | `Long id` | `Book` | Busca a entidade ou lança `ResourceNotFoundException`. Usado pelo `LoanService` |

**Regras**

| Código | Regra | Se violar |
| --- | --- | --- |
| B1 | O `authorId` precisa existir | 404 |
| B2 | O ISBN é único no cadastro | `BusinessException` → 422 |
| B3 | Todo livro novo começa com a quantidade disponível igual à total | — |
| B4 | O ISBN não pode ser alterado depois do cadastro | 422 |
| B5 | O total novo não pode ser menor que a quantidade emprestada | 422 |
| B6 | Livro com empréstimo `ACTIVE` não pode ser excluído | 422 |

**Como calcular a B5 no `update`.** Os exemplares emprestados não estão salvos em lugar nenhum, mas podem ser calculados:

```text
emprestados       = total atual (banco) − disponível atual (banco)
disponível novo   = total novo (requisição) − emprestados
```

Se o disponível novo for **negativo**, lance a exceção. Zero é válido: todos os exemplares estão com leitores. Calcule os emprestados **antes** de alterar o total.

| Banco: total / disponível | Requisição: total | Emprestados | Disponível novo | Resultado |
| --- | --- | --- | --- | --- |
| 3 / 1 | 5 | 2 | 3 | OK: total 5, disponível 3 |
| 3 / 1 | 2 | 2 | 0 | OK: total 2, disponível 0 |
| 3 / 1 | 1 | 2 | −1 | 422 |

`update` e `delete` usam `@Transactional`.

### `BookController` — `/books`

| Método | Rota | Corpo | Sucesso |
| --- | --- | --- | --- |
| GET | `/books` | — · filtro opcional `?available=true` ou `false` | 200 |
| GET | `/books/{id}` | — | 200 |
| POST | `/books` | `BookRequestDTO` com `@Valid` | 201 |
| PUT | `/books/{id}` | `BookRequestDTO` com `@Valid` | 200 |
| DELETE | `/books/{id}` | — | 204 |

O filtro é lido com `@RequestParam(required = false)`. Sem ele na URL, o parâmetro chega `null`.

---

## 7. Empréstimo (`Loan`)

![Camadas do empréstimo](img/loan.png)

### `LoanRepository`

Interface que estende `JpaRepository<Loan, Long>`, com mais um método:

| Método | Para quê |
| --- | --- |
| `long countByReaderNameAndLoanStatus(String readerName, LoanStatus status)` | Contar quantos empréstimos ativos um leitor tem |

### `LoanService`

Depende de `LoanRepository` e de `BookService`.

| Método | Recebe | Devolve | O que faz |
| --- | --- | --- | --- |
| `perform` | `LoanRequestDTO` | `LoanResponseDTO` | Registra um empréstimo (passo a passo abaixo) |
| `returnBook` | `Long id` | `LoanResponseDTO` | Registra a devolução (passo a passo abaixo) |
| `findAll` | `LoanStatus status` | `List<LoanResponseDTO>` | Filtro **opcional**: `null` devolve todos; senão, só os daquele status |
| `findById` | `Long id` | `LoanResponseDTO` | Busca um |
| `searchDelayed` | — | `List<LoanResponseDTO>` | Devolve só os empréstimos em que `isLate()` é `true`. Sem nenhum atrasado, devolve lista vazia, e **não** erro |
| `findEntityById` | `Long id` | `Loan` | Busca a entidade ou lança `ResourceNotFoundException` |

**Regras**

| Código | Regra | Se violar |
| --- | --- | --- |
| L1 | O `bookId` precisa existir | 404 |
| L2 | Cada leitor pode ter no máximo **3** empréstimos `ACTIVE` | 422 |
| L3 | Só empresta se houver exemplar disponível. Essa regra já está no `removeCopy()` | 422 |
| L4 | O prazo é de **7 dias** a partir de hoje | — |
| L5 | Só devolve empréstimo com status `ACTIVE` | 422 |
| L6 | A multa é de **R$ 2,00 por dia** de atraso, calculada na devolução | — |

**Passo a passo do `perform`**, com `@Transactional`:

| # | Passo | Se der errado |
| --- | --- | --- |
| 1 | Buscar o livro com `bookService.findEntityById` | 404 (L1) |
| 2 | Contar os empréstimos ativos do leitor. Se já tiver 3, parar | 422 (L2) |
| 3 | Chamar `book.removeCopy()` | 422 (L3) |
| 4 | Criar o `Loan`: `loanDate` = hoje, `expectedReturnDate` = hoje + 7, `returnDate` = `null`, status `ACTIVE`, o leitor e o livro | — |
| 5 | Salvar e devolver o DTO do empréstimo **salvo** | — |

**Passo a passo do `returnBook`**, com `@Transactional`:

| # | Passo | Se der errado |
| --- | --- | --- |
| 1 | Buscar o empréstimo | 404 |
| 2 | Se o status não for `ACTIVE`, parar | 422 (L5) |
| 3 | Preencher `returnDate` com hoje e mudar o status para `RETURNED` | — |
| 4 | Chamar `loan.getBook().returnCopy()`. O livro vem pelo relacionamento, sem buscar de novo | — |
| 5 | Salvar e devolver o DTO. Como o `returnDate` já está preenchido, a multa é calculada de verdade | — |

> **Por que `@Transactional`?** O `perform` altera o livro e cria o empréstimo. Se o segundo passo falhar, o primeiro precisa ser desfeito, senão um exemplar some da estante sem empréstimo registrado.

### `LoanController` — `/loans`

| Método | Rota | Corpo | Sucesso |
| --- | --- | --- | --- |
| GET | `/loans` | — · filtro opcional `?status=ACTIVE` ou `RETURNED` | 200 |
| GET | `/loans/{id}` | — | 200 |
| GET | `/loans/late` | — | 200 |
| POST | `/loans` | `LoanRequestDTO` com `@Valid` | 201 |
| PUT | `/loans/{id}/return` | — | 200 |

---

## 8. Exceções e erros

![Exceções](img/excecoes.png)

| Classe | O que é |
| --- | --- |
| `ResourceNotFoundException` | Estende `RuntimeException`. Recebe a mensagem no construtor. Inclua o id na mensagem |
| `BusinessException` | Estende `RuntimeException`. Recebe a mensagem no construtor |
| `StandardError` | `timestamp` (`Instant`), `status` (`Integer`), `error`, `message`, `path` (`String`) |
| `FieldMessage` | `fieldName` e `message` |
| `ValidationError` | Estende `StandardError` e acrescenta `List<FieldMessage> errors`, com o método `addError` |
| `ResourceExceptionHandler` | Anotada com `@ControllerAdvice`. Um método `@ExceptionHandler` para cada exceção abaixo |

| Exceção | Lançada por | Status |
| --- | --- | --- |
| `MethodArgumentNotValidException` | O Spring, quando o `@Valid` falha | **400** |
| `ResourceNotFoundException` | Os `findEntityById` | **404** |
| `BusinessException` | Services e entidades | **422** |

> As exceções estendem `RuntimeException` (unchecked) por dois motivos: o compilador não obriga a tratá-las em cada camada, e o `@Transactional` desfaz a transação quando uma delas sai do método.

**Exemplo de 422**

```json
{
  "timestamp": "2026-12-03T14:30:00Z",
  "status": 422,
  "error": "Regra de negócio violada",
  "message": "Livro indisponível",
  "path": "/loans"
}
```

**Exemplo de 400**

```json
{
  "timestamp": "2026-12-03T14:30:00Z",
  "status": 400,
  "error": "Erro de validação",
  "message": "Um ou mais campos estão inválidos",
  "path": "/authors",
  "errors": [
    { "fieldName": "name", "message": "must not be blank" }
  ]
}
```

---

## 9. Ordem de desenvolvimento

Faça um commit por etapa e teste antes de seguir.

- [ ] **1.** Criar o projeto, configurar o banco e subir a aplicação vazia
- [ ] **2.** Entidades, enum e relacionamentos. Conferir as tabelas no banco
- [ ] **3.** Métodos de regra das entidades. Testar `calculateFine()` num `main`, com e sem atraso
- [ ] **4.** DTOs com as validações
- [ ] **5.** Repositories
- [ ] **6.** `AuthorService` e `AuthorController`. Testar no Postman
- [ ] **7.** `StandardError` e o handler para 404 e 422
- [ ] **8.** `BookService` e `BookController`
- [ ] **9.** `LoanService` e `LoanController`
- [ ] **10.** `ValidationError`, `FieldMessage` e o handler para 400
- [ ] **11.** Todos os critérios de aceite abaixo passando

**Dica:** antes de escrever um método do Service, escreva o passo a passo **em português**, com o que acontece se cada passo der errado. Depois, transforme cada passo em uma linha de Java.

---

## 10. Critérios de aceite

Use estes cenários no Postman. Todos precisam devolver o status esperado.

| # | Cenário | Esperado |
| --- | --- | --- |
| 1 | Cadastrar autor válido | 201 com `id` |
| 2 | Cadastrar autor com `name` vazio | 400 listando o campo |
| 3 | Buscar autor com id inexistente | 404 em JSON |
| 4 | Cadastrar livro com `totalQuantity` 3 | 201 com `availableQuantity` 3 |
| 5 | Cadastrar livro com ISBN repetido | 422 |
| 6 | Cadastrar livro com `authorId` inexistente | 404 |
| 7 | Alterar o ISBN de um livro | 422 |
| 8 | Total 3, 2 emprestados, alterar o total para 1 | 422 |
| 9 | Emprestar livro disponível | 201, prazo de hoje + 7, status `ACTIVE`, multa 0.0 |
| 10 | Emprestar até zerar o estoque e tentar mais uma vez | 422 "Livro indisponível" |
| 11 | Mesmo leitor tentar o 4º empréstimo ativo | 422 |
| 12 | Devolver empréstimo ativo | 200, status `RETURNED`, `returnDate` preenchido |
| 13 | Devolver o mesmo empréstimo de novo | 422 |
| 14 | `GET /books?available=false` | Só livros com disponível 0 |
| 15 | `GET /loans?status=RETURNED` | Só empréstimos devolvidos |
| 16 | `GET /loans/late` sem nenhum atrasado | 200 com `[]` |
| 17 | Excluir autor que tem livros | 422 |
| 18 | Excluir livro com empréstimo ativo | 422 |
| 19 | Excluir livro com empréstimos só devolvidos | 204 |

**Desafio extra:** como testar a multa (cenário com atraso) sem esperar 7 dias? Pense em como criar um empréstimo com datas no passado só para teste.
