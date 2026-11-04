# Sistema de Chamados

API REST para gerenciamento de chamados de suporte, setores, categorias, usuários e interações. O projeto foi desenvolvido para a disciplina DSC do IFRN.

## Stack

- Java 21 e Spring Boot 4
- Maven, Spring Web, Spring Data JPA e Bean Validation
- PostgreSQL 16, Flyway e Hibernate
- Docker Compose para executar a API e o banco

## Arquitetura

O controller recebe HTTP e delega. O service aplica regras e transações. O repository acessa dados. DTOs records formam o contrato da API; entidades JPA não são expostas.

```mermaid
flowchart LR
    Cliente --> Controller
    Controller --> Service
    Service --> Repository
    Repository --> PostgreSQL
    Service --> DTO
    DTO --> Cliente
    Flyway --> PostgreSQL
```

Pacotes: `controller`, `service`, `repository`, `model`, `dto` e `exception`.

## Executar

Após clonar o repositório, na pasta do projeto:

```bash
git clone <URL_DO_REPOSITORIO>
cd sistema_chamados
docker compose up --build
```

A API ficará disponível em [http://localhost:8080](http://localhost:8080). Para iniciar em segundo plano, use `docker compose up --build -d`; para acompanhar a aplicação, `docker compose logs -f api db`.

O Compose usa defaults de desenvolvimento, portanto não exige `.env` para uma primeira execução. Para personalizar, copie `.env.example` para `.env` e ajuste as variáveis antes de iniciar. A senha padrão do Compose é somente para desenvolvimento local; defina uma senha forte e externa ao código em ambientes compartilhados ou de produção.

| Variável | Default local | Uso |
| --- | --- | --- |
| `DB_HOST` | `localhost` na configuração local; `db` no Compose | Host PostgreSQL |
| `DB_PORT` | `5432` | Porta PostgreSQL |
| `DB_NAME` | `chamados` | Banco |
| `DB_USER` | `chamados` no Compose | Usuário do banco |
| `DB_PASSWORD` | `chamados_local_dev` no Compose | Senha local de desenvolvimento |

Os valores de host, porta e nome também têm defaults no `application.properties`. Usuário e senha da conexão Spring não têm defaults nessa configuração; o Compose os fornece pelo ambiente.

Para encerrar sem apagar os dados persistidos: `docker compose down`. Evite `docker compose down -v` se quiser conservar o volume do PostgreSQL.

## Endpoints

Todas as listagens são paginadas com `page`, `size` e `sort`; o padrão é 10 itens e o máximo é 50. Os filtros de listagem podem ser combinados.

| Método e rota | Sucesso | Descrição |
| --- | --- | --- |
| `POST /setores` | 201 | Criar setor |
| `GET /setores` | 200 | Listar setores; filtro `nome` |
| `GET /setores/{id}` | 200 | Consultar setor |
| `PUT /setores/{id}` | 200 | Atualizar setor |
| `DELETE /setores/{id}` | 204 | Excluir setor sem dependências |
| `GET /setores/{id}/categorias` | 200 | Categorias do setor |
| `POST /categorias` | 201 | Criar categoria |
| `GET /categorias` | 200 | Listar; filtros `nome`, `setorId` |
| `GET /categorias/{id}` | 200 | Consultar categoria |
| `PUT /categorias/{id}` | 200 | Atualizar categoria |
| `DELETE /categorias/{id}` | 204 | Excluir categoria sem chamados |
| `POST /usuarios` | 201 | Criar usuário |
| `GET /usuarios` | 200 | Listar; filtros `nome`, `tipo`, `setorId` |
| `GET /usuarios/{id}` | 200 | Consultar usuário |
| `PUT /usuarios/{id}` | 200 | Atualizar usuário |
| `GET /usuarios/{id}/chamados` | 200 | Chamados abertos pelo solicitante ou atribuídos ao técnico; filtro `status` |
| `POST /chamados` | 201 | Abrir chamado |
| `GET /chamados` | 200 | Listar chamados; filtros `status`, `prioridade`, `setorId`, `categoriaId`, `solicitanteId`, `tecnicoId`, `dataInicio`, `dataFim` |
| `GET /chamados/{id}` | 200 | Consultar detalhes e interações |
| `PATCH /chamados/{id}/assumir` | 200 | Técnico assume chamado |
| `PATCH /chamados/{id}/resolver` | 200 | Técnico atribuído resolve chamado |
| `PATCH /chamados/{id}/cancelar` | 200 | Solicitante cancela chamado |
| `POST /chamados/{id}/interacoes` | 201 | Solicitante ou técnico atribuído registra interação |

Erros padronizados em JSON: `400` dados/filtros inválidos, `404` recurso ausente, `409` conflito ou regra de negócio, `500` erro interno sem stack trace na resposta.

## Exemplos

Criar um setor:

```bash
curl -i -X POST http://localhost:8080/setores \
	-H 'Content-Type: application/json' \
	-d '{"nome":"Suporte de TI","sigla":"STI"}'
```

Abrir um chamado usando os dados iniciais de um banco criado do zero:

```bash
curl -i -X POST http://localhost:8080/chamados \
	-H 'Content-Type: application/json' \
	-d '{"titulo":"Falha no Wi-Fi","descricao":"Sem conexao no laboratorio","local":"Lab 1","prioridade":"ALTA","solicitanteId":1,"categoriaId":1}'
```

Combinar filtros, paginação e ordenação:

```bash
curl -i 'http://localhost:8080/chamados?status=ABERTO&prioridade=ALTA&setorId=1&categoriaId=1&solicitanteId=1&page=0&size=10&sort=dataAbertura,desc'
```

Exemplo de resposta paginada:

```json
{
	"content": [
		{
			"id": 1,
			"titulo": "Falha no Wi-Fi",
			"descricao": "Sem conexao no laboratorio",
			"local": "Lab 1",
			"prioridade": "ALTA",
			"status": "ABERTO",
			"dataAbertura": "2026-10-27T12:00:00",
			"dataFechamento": null,
			"solucao": null,
			"solicitante": {
				"id": 1,
				"nome": "Ana Silva",
				"email": "ana.silva@example.edu.br",
				"matricula": "20260001",
				"tipo": "SOLICITANTE",
				"setor": null
			},
			"categoria": {
				"id": 1,
				"nome": "Rede/Wi-Fi",
				"descricao": "Problemas de conectividade, rede cabeada ou acesso Wi-Fi.",
				"setor": {
					"id": 1,
					"nome": "Tecnologia da Informação e Comunicação",
					"sigla": "COTIC"
				}
			},
			"tecnico": null
		}
	],
	"pagina": 0,
	"tamanho": 10,
	"totalElementos": 1,
	"totalPaginas": 1
}
```

Exemplo de erro de validação (`400`):

```json
{
	"timestamp": "2026-10-27T12:00:00Z",
	"status": 400,
	"mensagem": "titulo: Título é obrigatório",
	"caminho": "/chamados"
}
```

Exemplos adicionais: um ID inexistente retorna `404`; e-mail/sigla duplicados, exclusão com dependências ou transição inválida retornam `409`.

## IDs dos dados iniciais

Em uma criação limpa do banco pelas migrations, os IDs são: setores COTIC `1` e MANUT `2`; categorias Rede/Wi-Fi `1`, Equipamentos de TI `2`, Elétrica `3` e Hidráulica `4`; usuários Ana solicitante `1`, Bruno solicitante `2`, Carla técnica `3` e Diego técnico `4`. O arquivo [requests.http](requests.http) usa esses IDs. Volumes já existentes podem ter IDs diferentes; consulte o banco antes de usar os exemplos.

## Regras de negócio

1. Chamado novo recebe status `ABERTO`, data de abertura do sistema e prioridade `MEDIA` quando não informada.
2. Somente usuário `SOLICITANTE` pode abrir chamado.
3. Técnico só assume chamado de categoria pertencente ao seu setor.
4. Apenas o técnico atribuído resolve chamado em atendimento; solução é obrigatória e a resolução registra `dataFechamento`.
5. Apenas o próprio solicitante cancela chamado aberto; cancelamento também preenche `dataFechamento`.
6. Chamados `RESOLVIDO` ou `CANCELADO` não aceitam alterações nem interações.
7. Interações são permitidas ao solicitante ou ao técnico atribuído; sem técnico, somente ao solicitante.
8. Categoria com chamado vinculado não pode ser excluída. Setor com chamados por suas categorias também não; além disso, a exclusão do setor é bloqueada enquanto houver categorias ou usuários associados.

## Migrations e Flyway

O Flyway executa as migrations versionadas em `src/main/resources/db/migration` e registra cada versão aplicada, descrição, checksum e resultado na tabela `flyway_schema_history`.

Na inicialização, o Flyway valida o checksum das migrations já aplicadas. Se o conteúdo de uma migration aplicada mudar, a validação falha e a aplicação não inicia normalmente. Não edite uma migration aplicada: faça a correção em uma nova versão (`V3__...sql`, `V4__...sql` etc.).

`spring.jpa.hibernate.ddl-auto=update` não é usado em produção porque altera o schema sem histórico versionado e revisão explícita, pode produzir mudanças imprevisíveis, não oferece rollback/auditoria adequada e pode causar perda de dados. O projeto usa `validate`; a evolução do schema é responsabilidade do Flyway.
