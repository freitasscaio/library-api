# Controle de Livros (API)

API REST para gestão de uma biblioteca: cadastro de autores e livros, controle de estoque de exemplares, empréstimos com prazo de devolução e cálculo de multa por atraso.

## Tecnologias

- Java 21
- Spring Boot (4.2)
- PostgreSQL
- Spring Data JPA
- Maven
- Bean Validation
- Postman

## Funcionalidades

- Filtro de livros por disponibilidade
- Filtro de empréstimos por status
- Consulta de empréstimos atrasados
- Cálculo automático de multa na devolução

## Endpoints

| Método | Rota | Descrição |
| --- | --- | --- |
| GET | `/authors` | Lista todos os autores |
| GET | `/authors/{id}` | Busca um autor pelo id |
| POST | `/authors` | Cadastra um novo autor |
| PUT | `/authors/{id}` | Atualiza os dados de um autor |
| DELETE | `/authors/{id}` | Remove um autor sem livros cadastrados |
| GET | `/books` | Lista os livros, com filtro opcional por disponibilidade (`?available=true` ou `?available=false`) |
| GET | `/books/{id}` | Busca um livro pelo id |
| POST | `/books` | Cadastra um novo livro, com ISBN único |
| PUT | `/books/{id}` | Atualiza os dados de um livro (o ISBN não pode ser alterado) |
| DELETE | `/books/{id}` | Remove um livro sem empréstimos ativos, junto com o histórico |
| GET | `/loans` | Lista os empréstimos, com filtro opcional por status (`?status=ACTIVE` ou `?status=RETURNED`) |
| GET | `/loans/{id}` | Busca um empréstimo pelo id |
| GET | `/loans/late` | Lista os empréstimos ativos com prazo vencido |
| POST | `/loans` | Registra um empréstimo, com prazo de 7 dias |
| PUT | `/loans/{id}/return` | Registra a devolução e calcula a multa por atraso |

## Regras de negócio

- O ISBN de um livro é único e não pode ser alterado depois do cadastro
- Um livro só pode ser emprestado se tiver exemplar disponível
- Cada leitor pode ter no máximo 3 empréstimos ativos
- O prazo de devolução é de 7 dias
- Multa de R$ 2,00 por dia de atraso, calculada na devolução
- A quantidade total de um livro não pode ser menor que a quantidade emprestada
- Autor com livros cadastrados não pode ser excluído
- Livro com empréstimo ativo não pode ser excluído

## Tratamento de erros

| Status | Quando acontece |
| --- | --- |
| 400 | Campos obrigatórios vazios ou inválidos |
| 404 | Recurso não encontrado |
| 422 | Regra de negócio violada |

## Como rodar

**Pré-requisitos:** Java 21, PostgreSQL e IntelliJ IDEA.

1. Clone o repositório:

```bash
git clone git@github.com:freitasscaio/library-api.git
```

2. No PostgreSQL, crie um banco vazio:
```sql
CREATE DATABASE library;
```

As tabelas são criadas automaticamente quando a aplicação sobe.

3. Abra o projeto no IntelliJ (**File → Open** e selecione a pasta). As dependências do Maven são baixadas automaticamente.

4. Configure as variáveis de ambiente: abra a classe `LibraryApplication`, clique na seta verde ao lado do `main` → **Modify Run Configuration** → em **Environment variables**, adicione:
```
DB_URL=jdbc:postgresql://localhost:5432/library;DB_USER=postgres;DB_PASSWORD=sua_senha
```
5. Rode a `LibraryApplication`. A API fica disponível em `http://localhost:8080`.

Para testar os endpoints, importe no Postman a coleção que está na pasta `postman`.

## Arquitetura

![Arquitetura](docs/arquitetura.png)

## Modelo de domínio

![Modelo de domínio](docs/dominio.png)

## O que aprendi

- Fazer relacionamento de banco (ManyToOne e OneToMany)
- Filtrar o retorno por status (sendo um parâmetro opcional)
- Implementar toda a lógica no Service
- Criar exceções personalizadas
- Criar retorno de erro na requisição mais detalhada, usando o padrão (timestamp, status, error, message, path)

## Quer fazer este projeto?

A especificação completa, com as classes, regras e critérios de aceite, está em [docs/desafio/DESAFIO.md](docs/desafio/DESAFIO.md).