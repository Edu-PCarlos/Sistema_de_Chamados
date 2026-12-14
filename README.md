# Sistema de Chamados

API REST para gerenciamento de chamados de suporte, setores, categorias, usuários e interações. O projeto foi desenvolvido para a disciplina DSC do IFRN.

## Stack

- Java 21 e Spring Boot 4
- Maven, Spring Web, Spring Data JPA, Bean Validation e MapStruct
- Spring Security com JWT stateless e senhas BCrypt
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

Pacotes: `controller`, `service`, `repository`, `model`, `dto`, `mapper`, `security` e `exception`.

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
| `JWT_SECRET` | chave local de desenvolvimento no Compose | Chave HMAC do JWT; use valor aleatório com ao menos 32 bytes fora do ambiente local |
| `JWT_EXPIRATION_MS` | `3600000` | Validade dos tokens em milissegundos |

Os valores de host, porta e nome também têm defaults no `application.properties`. Usuário e senha da conexão Spring não têm defaults nessa configuração; o Compose os fornece pelo ambiente. O Compose usa um segredo JWT somente para desenvolvimento local; configure `JWT_SECRET` forte antes de compartilhar ou publicar o serviço.

### Acesso inicial

Em uma instalação limpa, a migration V3 cria `admin@chamados.local` com a senha `password`. As contas seed existentes da V2 também recebem essa senha para permitir o primeiro login. Essas credenciais são exclusivas para desenvolvimento local; altere-as e substitua `JWT_SECRET` em qualquer ambiente compartilhado.

`POST /auth/registrar` cria sempre um usuário `SOLICITANTE`; `POST /auth/login` retorna `token`, `tipoToken`, `expiraEm` (segundos) e `perfil`. Envie o JWT nas demais requisições com `Authorization: Bearer <token>`. O arquivo [requests.http](requests.http) contém logins e um fluxo completo para os três perfis.

Para encerrar sem apagar os dados persistidos: `docker compose down`. Evite `docker compose down -v` se quiser conservar o volume do PostgreSQL.

## Endpoints

Todas as listagens são paginadas com `page`, `size` e `sort`; o padrão é 10 itens e o máximo é 50. Os filtros de listagem podem ser combinados.

| Método e rota | Acesso | Descrição |
| --- | --- | --- |
| `POST /auth/registrar` | Público | Registrar solicitante; retorna 201 |
| `POST /auth/login` | Público | Autenticar e obter JWT; retorna 200 |
| `/setores/**`, `/categorias/**` | ADMIN | CRUD e listagens paginadas |
| `/usuarios/**` | ADMIN | Cadastrar, editar, desativar e consultar técnicos/usuários |
| `GET /usuarios/{id}/chamados` | ADMIN ou próprio usuário | Chamados do solicitante ou técnico autenticado |
| `POST /chamados` | SOLICITANTE | Abrir chamado; o dono vem do token |
| `GET /chamados`, `GET /chamados/{id}` | ADMIN, SOLICITANTE, TECNICO | Admin vê todos; solicitante vê os próprios; técnico vê o próprio setor |
| `PATCH /chamados/{id}/assumir` | TECNICO | Assumir chamado ABERTO do seu setor |
| `PATCH /chamados/{id}/resolver` | TECNICO atribuído | Resolver chamado em atendimento |
| `PATCH /chamados/{id}/cancelar` | SOLICITANTE dono | Cancelar chamado ABERTO próprio |
| `POST /chamados/{id}/interacoes` | SOLICITANTE dono ou TECNICO atribuído | Registrar interação |

Erros padronizados em JSON (`timestamp`, `status`, `mensagem`, `caminho`): `400` dados/filtros inválidos, `401` token ausente/inválido ou credenciais incorretas, `403` perfil/dono/setor sem permissão, `404` recurso ausente, `409` conflito ou transição de estado inválida, `500` erro interno sem stack trace na resposta.

## Exemplos

Login de administrador:

```bash
curl -s -X POST http://localhost:8080/auth/login \
	-H 'Content-Type: application/json' \
	-d '{"email":"admin@chamados.local","senha":"password"}'
```

Registro público de solicitante:

```bash
curl -i -X POST http://localhost:8080/auth/registrar \
	-H 'Content-Type: application/json' \
	-d '{"nome":"Ana Silva","email":"ana.nova@example.edu.br","matricula":"20269999","senha":"senha-segura-123"}'
```

Abrir um chamado com a identidade extraída do token:

```bash
curl -i -X POST http://localhost:8080/chamados \
	-H 'Authorization: Bearer <TOKEN_SOLICITANTE>' \
	-H 'Content-Type: application/json' \
	-d '{"titulo":"Falha no Wi-Fi","descricao":"Sem conexao no laboratorio","local":"Lab 1","prioridade":"ALTA","categoriaId":1}'
```

Combinar filtros, paginação e ordenação:

```bash
curl -i 'http://localhost:8080/chamados?status=ABERTO&prioridade=ALTA&setorId=1&categoriaId=1&page=0&size=10&sort=dataAbertura,desc' \
	-H 'Authorization: Bearer <TOKEN>'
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

Em uma criação limpa pelas migrations, os IDs existentes seguem: setores COTIC `1` e MANUT `2`; categorias Rede/Wi-Fi `1`, Equipamentos de TI `2`, Elétrica `3` e Hidráulica `4`; usuários Ana solicitante `1`, Bruno solicitante `2`, Carla técnica `3` e Diego técnico `4`; administrador seed `5`. O arquivo [requests.http](requests.http) usa esses dados. Volumes anteriores podem ter IDs diferentes; consulte o banco antes de usar IDs em chamadas administrativas.

## Regras de negócio

1. Chamado novo recebe status `ABERTO`, data de abertura do sistema e prioridade `MEDIA` quando não informada.
2. Somente usuário `SOLICITANTE` pode abrir chamado; o solicitante é sempre o usuário autenticado.
3. Técnico lista chamados do próprio setor e só assume chamados `ABERTO` de categoria pertencente ao seu setor.
4. Apenas o técnico atribuído resolve chamado em atendimento; solução é obrigatória e a resolução registra `dataFechamento`.
5. Apenas o próprio solicitante cancela chamado aberto; cancelamento também preenche `dataFechamento`.
6. Chamados `RESOLVIDO` ou `CANCELADO` não aceitam alterações nem interações.
7. Interações são permitidas ao solicitante dono ou ao técnico atribuído; autor é sempre o usuário autenticado.
8. Categoria com chamado vinculado não pode ser excluída. Setor com chamados por suas categorias também não; além disso, a exclusão do setor é bloqueada enquanto houver categorias ou usuários associados.

## Migrations e Flyway

O Flyway executa as migrations versionadas em `src/main/resources/db/migration` e registra cada versão aplicada, descrição, checksum e resultado na tabela `flyway_schema_history`.

Na inicialização, o Flyway valida o checksum das migrations já aplicadas. Se o conteúdo de uma migration aplicada mudar, a validação falha e a aplicação não inicia normalmente. Não edite uma migration aplicada: faça a correção em uma nova versão (`V3__...sql`, `V4__...sql` etc.).

`spring.jpa.hibernate.ddl-auto=update` não é usado porque altera o schema sem histórico versionado e revisão explícita, pode produzir mudanças imprevisíveis, não oferece rollback/auditoria adequada e pode causar perda de dados. O projeto usa `validate`; a evolução do schema é responsabilidade do Flyway. A V3 acrescenta senha, estado ativo e perfil ADMIN sem modificar V1 ou V2.
