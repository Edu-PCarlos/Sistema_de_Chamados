# Sistema de Chamados — V2

API REST para gerenciamento de chamados de suporte, setores, categorias, usuários e interações. Projeto individual da disciplina **DSC** do **IFRN**, evoluído para a versão 2.

---

## Identificação

- **Autor:** Eduardo Pereira
- **Disciplina:** DSC — Desenvolvimento de Sistemas Corporativos (Tecnologia em Análise e Desenvolvimento de Sistemas, 2026.2)
- **Professor:** Jeferson Queiroga
- **Instituição:** IFRN, Campus Pau dos Ferros
- **Pacote base:** `br.edu.ifrn.chamados`

---

## Stack

- Java 21, Spring Boot 4, Maven
- Spring Web, Spring Data JPA, Bean Validation, Lombok
- **MapStruct** (DTOs ↔ entidades, nenhum controller expõe JPA)
- **Spring Security + JWT** (stateless, CSRF desabilitado, senhas BCrypt)
- PostgreSQL 16, Flyway (esquema apenas por migrations, `ddl-auto=validate`)
- Docker / Docker Compose

---

## Pacotes

`controller`, `service`, `repository`, `model`, `dto`, `mapper`, `security`, `exception`.

---

## Como subir

```bash
git clone https://github.com/Edu-PCarlos/Sistema_de_Chamados.git sistema_chamados
cd sistema_chamados
docker compose up --build
```

A API ficará disponível em [http://localhost:8080](http://localhost:8080).  
Segundo plano: `docker compose up --build -d`. Acompanhar logs: `docker compose logs -f api db`.  
Parar sem apagar dados: `docker compose down`. Evite `docker compose down -v` se quiser conservar o volume do PostgreSQL.

O Compose usa o volume `chamados_postgres_data_v2` para a cadeia corrigida de migrations. Volumes antigos permanecem no Docker sem serem apagados, mas não são conectados automaticamente por esta configuração.

O Compose usa defaults de desenvolvimento, portanto não exige `.env` para a primeira execução. Para personalizar, copie `.env.example` para `.env` e ajuste antes de iniciar. **Os valores abaixo são apenas para desenvolvimento local; não os use em ambientes compartilhados ou de produção.** Configure credenciais fortes e um segredo JWT próprio fora do repositório nesses ambientes.

| Variável | Default local | Uso |
| --- | --- | --- |
| `DB_HOST` | `localhost` (local) / `db` (Compose) | Host PostgreSQL |
| `DB_PORT` | `5432` | Porta PostgreSQL |
| `DB_NAME` | `chamados` | Banco |
| `DB_USER` | `chamados` | Usuário do banco |
| `DB_PASSWORD` | `chamados_local_dev` | Senha do banco (dev) |
| `JWT_SECRET` | segredo de desenvolvimento definido no Compose e em `.env.example` | Chave HMAC do JWT (mínimo 32 bytes; substitua fora do ambiente local) |
| `JWT_EXPIRATION` | `3600000` | Validade do token em milissegundos |

Host, porta e nome também têm defaults no `application.properties`. Usuário e senha da conexão Spring não têm defaults; o Compose os fornece pelo ambiente.

---

## Credenciais do seed

Em uma instalação limpa, as migrations criam os usuários abaixo. Todas as contas seed usam a senha **`password`** para o primeiro login. Altere-as em qualquer ambiente compartilhado.

| Email | Perfil | Matrícula | Setor | Uso |
| --- | --- | --- | --- | --- |
| `admin@chamados.local` | `ADMIN` | `ADMIN001` | — | Acesso total (ADMIN) |
| `ana.silva@example.edu.br` | `SOLICITANTE` | `20260001` | — | Abre e consulta próprios chamados |
| `bruno.costa@example.edu.br` | `SOLICITANTE` | `20260002` | — | Outro solicitante (para testar dono) |
| `carla.souza@example.edu.br` | `TECNICO` | `TECNICO001` | COTIC | Assume/resolve chamados do setor COTIC |
| `diego.lima@example.edu.br` | `TECNICO` | `TECNICO002` | MANUT | Técnico de outro setor (403 em COTIC) |

### Fluxo de autenticação com curl

Registre um solicitante. O endpoint sempre atribui o perfil `SOLICITANTE`, independentemente de campos extras enviados pelo cliente:

```bash
EMAIL="solicitante.$(date +%s)@example.edu.br"
MATRICULA="DOC$(date +%s)"

curl -i -X POST http://localhost:8080/auth/registrar \
  -H 'Content-Type: application/json' \
  -d "{\"nome\":\"Pessoa de Teste\",\"email\":\"${EMAIL}\",\"matricula\":\"${MATRICULA}\",\"senha\":\"senha-segura-123\"}"
```

Faça login e extraia o JWT da resposta (o exemplo usa `jq`):

```bash
TOKEN=$(curl -sS -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d "{\"email\":\"${EMAIL}\",\"senha\":\"senha-segura-123\"}" \
  | jq -r '.token')

curl -i http://localhost:8080/usuarios/me \
  -H "Authorization: Bearer ${TOKEN}"
```

O login retorna `token`, `tipo`, `expiraEm` (segundos), `perfil` e `email`. Para autenticar como administrador seed, use `admin@chamados.local` e a senha `password`:

```bash
curl -sS -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@chamados.local","senha":"password"}'
```

O arquivo [requests.http](requests.http) contém exemplos de requisição. A [collection Postman](postman/chamados-v2.postman_collection.json) cobre autenticação, fluxo completo, administração, casos negativos e listagens.


---

## Endpoints

Todas as listagens são paginadas com `page`, `size` e `sort` (padrão 10, máximo 50). Filtros opcionais são combináveis.

| Método e rota | Perfil exigido | Regra de dono / escopo | Descrição |
| --- | --- | --- | --- |
| `POST /auth/registrar` | Público | — | Cria sempre `SOLICITANTE`; retorna 201 |
| `POST /auth/login` | Público | — | Email + senha → token JWT; retorna 200 |
| `GET /setores` | Qualquer autenticado | — | Listar setores paginados |
| `GET /setores/{id}` | Qualquer autenticado | — | Detalhe de setor |
| `GET /setores/{id}/categorias` | Qualquer autenticado | — | Categorias de um setor |
| `GET /categorias` | Qualquer autenticado | — | Listar categorias (filtro opcional `setorId`) |
| `GET /categorias/{id}` | Qualquer autenticado | — | Detalhe de categoria |
| `POST /setores` | `ADMIN` | — | Criar setor |
| `PUT /setores/{id}` | `ADMIN` | — | Atualizar setor |
| `DELETE /setores/{id}` | `ADMIN` | — | Excluir setor (bloqueado se houver dependências) |
| `POST /categorias` | `ADMIN` | — | Criar categoria |
| `PUT /categorias/{id}` | `ADMIN` | — | Atualizar categoria |
| `DELETE /categorias/{id}` | `ADMIN` | — | Excluir categoria (bloqueado se houver chamados) |
| `POST /usuarios` | `ADMIN` | — | Cadastra técnico vinculado a um setor (nunca ADMIN) |
| `PUT /usuarios/{id}` | `ADMIN` | — | Editar técnico (nome, matrícula, setorId, senha opcional) |
| `PATCH /usuarios/{id}/ativar` | `ADMIN` | — | Reativar técnico |
| `PATCH /usuarios/{id}/desativar` | `ADMIN` | — | Desativar técnico (bloqueia login/tokens) |
| `GET /usuarios` | `ADMIN` | — | Listar técnicos; filtros `nome`, `tipo`, `setorId`, `ativo` |
| `GET /usuarios/{id}` | `ADMIN` | — | Detalhe de usuário |
| `GET /usuarios/me` | Qualquer autenticado | Próprio registro | Consultar o próprio perfil |
| `GET /usuarios/{id}/chamados` | `ADMIN` ou o próprio | ADMIN = qualquer ID; outros = só próprio | Chamados de um usuário |
| `POST /chamados` | `SOLICITANTE` | Dono = usuário do token | Abrir chamado (status `ABERTO`) |
| `GET /chamados` | `ADMIN` / `SOLICITANTE` / `TECNICO` | ADMIN = todos; Solicitante = próprios; Técnico = seu setor | Listar chamados paginados com filtros |
| `GET /chamados/{id}` | `ADMIN` / `SOLICITANTE` / `TECNICO` | Mesmo escopo da listagem | Detalhe de chamado |
| `PATCH /chamados/{id}/assumir` | `TECNICO` | Chamado `ABERTO` de categoria do seu setor | Assumir chamado |
| `PATCH /chamados/{id}/resolver` | `TECNICO` atribuído | Só o técnico atribuído | Resolver com solução obrigatória |
| `PATCH /chamados/{id}/cancelar` | `SOLICITANTE` dono | Só o próprio solicitante, chamado `ABERTO` | Cancelar chamado |
| `POST /chamados/{id}/interacoes` | `SOLICITANTE` dono ou `TECNICO` atribuído | Autor = usuário autenticado | Registrar interação |

Erros padronizados em JSON (`timestamp`, `status`, `mensagem`, `caminho`):

- `400` — dados/filtros inválidos
- `401` — token ausente/inválido ou credenciais incorretas
- `403` — perfil/dono/setor sem permissão
- `404` — recurso ausente
- `409` — conflito ou transição de estado inválida
- `500` — erro interno (sem stack trace na resposta)

Exemplo `401` (sem token):

```json
{
  "timestamp": "2026-12-14T12:00:00Z",
  "status": 401,
  "mensagem": "Autenticação necessária ou token inválido",
  "caminho": "/chamados"
}
```

Exemplo `403` (solicitante tentando criar setor):

```json
{
  "timestamp": "2026-12-14T12:05:00Z",
  "status": 403,
  "mensagem": "Acesso negado para este perfil",
  "caminho": "/setores"
}
```

Exemplo de abertura de chamado (SOLICITANTE):

```bash
curl -i -X POST http://localhost:8080/chamados   -H 'Authorization: Bearer <TOKEN_SOLICITANTE>'   -H 'Content-Type: application/json'   -d '{"titulo":"Falha no Wi-Fi","descricao":"Sem conexão no laboratório.","local":"Lab 1","prioridade":"ALTA","categoriaId":1}'
```

Resposta paginada de chamados:

```json
{
  "content": [
    {
      "id": 1,
      "titulo": "Falha no Wi-Fi",
      "descricao": "Sem conexão no laboratório.",
      "local": "Lab 1",
      "prioridade": "ALTA",
      "status": "ABERTO",
      "dataAbertura": "2026-10-27T12:00:00",
      "dataFechamento": null,
      "solucao": null,
      "categoriaNome": "Rede/Wi-Fi",
      "setorSigla": "COTIC",
      "solicitanteNome": "Ana Silva",
      "tecnicoNome": null,
      "interacoes": []
    }
  ],
  "pagina": 0,
  "tamanho": 10,
  "totalElementos": 1,
  "totalPaginas": 1
}
```


---

## DTOs e MapStruct

Os mappers ficam em `br.edu.ifrn.chamados.mapper`, um por entidade, anotados com `@Mapper(componentModel = "spring")` e injetados nos services:

- `UsuarioMapper`, `SetorMapper`, `CategoriaMapper`, `ChamadoMapper`, `InteracaoMapper`

Nenhum controller recebe ou devolve entidade JPA. A conversão entidade ↔ DTO é feita exclusivamente pelos mappers MapStruct (proibido conversão manual, métodos estáticos `from()`/`toEntity()` nos DTOs).

Recursos usados pelos mappers:

- Conversão de listas: `toResponseList(...)`
- Campo achatado: `categoria.nome` → `categoriaNome`, `autor.nome` → `autorNome`, etc.
- `@Mapping(target = "...", ignore = true)` para `id`, `senha`, `dataAbertura`, `status`
- Atualização parcial com `@MappingTarget` no PUT/PATCH
- A senha **nunca** aparece em resposta (`UsuarioResponse` não tem campo `senha`)

O código gerado pelo MapStruct fica em `target/generated-sources/annotations/` após a compilação (`./mvnw compile`).

---

## Segurança

- `Usuario` implementa `UserDetails` (username = email, authorities = `ROLE_<TIPO>`, `ativo` controla `enabled`)
- `UserDetailsService` carrega o usuário por **email**
- Senha com **BCrypt** (`PasswordEncoder` Bean)
- `POST /auth/registrar` e `POST /auth/login` são públicos; todo o resto exige `Authorization: Bearer <token>`
- JWT emitido e validado pela própria API: `subject` = email, claim `perfil` = tipo do usuário, expiração via `JWT_EXPIRATION`
- Chave HMAC e expiração vêm de variáveis de ambiente (`JWT_SECRET`, `JWT_EXPIRATION`) — nenhum segredo no código
- **Stateless**, CSRF desabilitado, filtro valida o token a cada requisição
- Sem token / token inválido → `401` com corpo JSON padronizado
- Sem permissão → `403` com corpo JSON padronizado
- Regras por URL em `SecurityFilterChain` e, em pelo menos um ponto, `@PreAuthorize` (métodos administrativos de `UsuarioService`)
- Pelo menos uma verifica o **dono** do recurso usando o usuário **autenticado** (nunca um `id` enviado pelo cliente)


---

## Ciclo de vida do chamado

```
ABERTO ──→ EM_ATENDIMENTO ──→ RESOLVIDO
   └────────────────────────→ CANCELADO
```

- `ABERTO` → `EM_ATENDIMENTO`: técnico assume (apenas do seu setor)
- `ABERTO` → `CANCELADO`: solicitante dono cancela
- `EM_ATENDIMENTO` → `RESOLVIDO`: técnico atribuído resolve, com solução obrigatória e `dataFechamento`
- `RESOLVIDO` e `CANCELADO` são finais: não aceitam alterações nem interações

---

## Regras de negócio

1. Chamado novo recebe status `ABERTO`, data de abertura do sistema e prioridade `MEDIA` quando não informada.
2. Somente `SOLICITANTE` pode abrir chamado; o solicitante é sempre o usuário autenticado (dono vem do token, nunca do corpo da requisição).
3. Técnico lista chamados do próprio setor e só assume chamados `ABERTO` de categoria pertencente ao seu setor.
4. Apenas o técnico atribuído resolve chamado em atendimento; solução é obrigatória e registra `dataFechamento`.
5. Apenas o próprio solicitante cancela chamado aberto; cancelamento também preenche `dataFechamento`.
6. Chamados `RESOLVIDO` ou `CANCELADO` não aceitam alterações nem interações (`409`).
7. Interações são permitidas ao solicitante dono ou ao técnico atribuído; autor é sempre o usuário autenticado.
8. Categoria com chamado vinculado não pode ser excluída. Setor com chamados por suas categorias também não; além disso, a exclusão do setor é bloqueada enquanto houver categorias ou usuários associados.
9. ADMIN pode cadastrar, editar, ativar e desativar técnicos; não pode criar outro ADMIN pelo endpoint `/usuarios`.
10. Desativar técnico não remove nem reassocia chamados já em atendimento; `ativo=false` impede novas autenticações e invalida tokens já emitidos.
11. Solicitantes listam e consultam somente chamados próprios; técnicos consultam o próprio setor. Filtros de dono/setor enviados pelo cliente são sobrescritos pelo service conforme o usuário autenticado.

---

## Decisões (403 × 409, cancelamento, técnico desativado)

- **403** — violação de perfil, dono ou setor (ex.: solicitante de outro chamado, técnico de outro setor, solicitação sem o perfil exigido).
- **409** — violação de estado do chamado (ex.: transição inválida, alteração/interação em chamado finalizado) ou conflito de integridade (ex.: e-mail/sigla duplicado, exclusão com dependências).
- **Cancelamento:** apenas o solicitante dono de um chamado `ABERTO` pode cancelar; preenche `dataFechamento`.
- **Técnico desativado:** não pode logar nem usar tokens já emitidos (`ativo=false` → `isEnabled() = false`), mas mantém chamados já atribuídos; não pode assumir novos chamados enquanto inativo.

---

## IDs dos dados iniciais

Em uma criação limpa pelas migrations, os IDs existentes seguem:

- Setores: COTIC `1`, MANUT `2`
- Categorias: Rede/Wi-Fi `1`, Equipamentos de TI `2`, Eletrica `3`, Hidraulica `4`
- Usuários: Ana solicitante `1`, Bruno solicitante `2`, Carla técnica `3`, Diego técnico `4`
- Administrador seed: `5` (`admin@chamados.local`)

O arquivo [requests.http](requests.http) usa esses IDs. Volumes anteriores podem ter IDs diferentes; consulte o banco antes de usar IDs em chamadas administrativas.

---

## Migrations e Flyway

O Flyway executa as migrations versionadas em `src/main/resources/db/migration` e registra cada versão aplicada, descrição, checksum e resultado na tabela `flyway_schema_history`.

Na inicialização, o Flyway valida o checksum das migrations já aplicadas. Se o conteúdo de uma migration aplicada mudar, a validação falha e a aplicação não inicia. **Não edite uma migration já aplicada:** faça a correção em uma nova versão (`V6__...sql` ou superior, conforme o histórico do banco).

`spring.jpa.hibernate.ddl-auto=update` não é usado porque altera o schema sem histórico versionado, pode produzir mudanças imprevisíveis, não oferece rollback/auditoria adequada e pode causar perda de dados. O projeto usa `validate`; a evolução do schema é responsabilidade do Flyway.

- `V1__criar_tabelas.sql` — tabelas iniciais (setor, categoria, usuario, chamado, interacao)
- `V2__inserir_dados_iniciais.sql` — seed de setores, categorias e usuários
- `V3__permitir_perfil_admin.sql` — atualiza o CHECK de `tipo` para aceitar `ADMIN`
- `V4__autenticacao_e_perfis.sql` — adiciona `senha` e `ativo`, ajusta CHECK e cria o ADMIN seed
- `V5__corrigir_senhas_seed.sql` — corrige os hashes BCrypt das contas seed

A antiga colisão de duas migrations `V2` foi corrigida na cadeia usada pelo Compose. A sequência foi validada em banco vazio; volumes antigos permanecem preservados e não são conectados automaticamente. Para migrar uma instalação antiga, confira `flyway_schema_history` e não renomeie migrations já aplicadas.

---

## Fluxo completo (resumo)

1. `docker compose up --build`
2. Login admin: `POST /auth/login` → token
3. (Opcional) Registrar solicitante: `POST /auth/registrar` → login → token
4. Abrir chamado: `POST /chamados` (SOLICITANTE)
5. Listar chamados: `GET /chamados` (escopo pelo perfil/dono)
6. Técnico assume: `PATCH /chamados/{id}/assumir` (TECNICO, seu setor)
7. Técnico resolve: `PATCH /chamados/{id}/resolver` com `solucao`
8. Interações: `POST /chamados/{id}/interacoes` (dono ou técnico atribuído)
9. Encerrar: `docker compose down`
