# CHECKLIST — VERSÃO 2 (Sistema de Chamados)

Checklist itemizado contra o enunciado da V2. Cada item indica: **status** (OK / AJUSTE NECESSÁRIO), **evidência** (arquivo:linha:método) e **observação/correção aplicada**.

---

## 1) Camadas, JPA, validação, erros padronizados, injeção por construtor (10 pts)

| Item | Status | Evidência | Observação |
|------|--------|-----------|------------|
| Controller só delega (zero negócio) | OK | `controller/*Controller.java` → chama apenas `service.*` | Ex.: `ChamadoController.criar` delega para `ChamadoService.criar` |
| Regras de negócio no Service | OK | `service/*Service.java` | `ChamadoService`, `UsuarioService`, etc. |
| Injeção por construtor | OK | `@RequiredArgsConstructor` (Lombok) em todos os `@Service` e `@Controller` | Ex.: `UsuarioService` linha 26 |
| `spring.jpa.hibernate.ddl-auto=validate` | OK | `application.properties` linha 4 | |
| Esquema só por Flyway (não editar migrations já aplicadas) | OK | `src/main/resources/db/migration/V1__...sql` a `V5__...sql` | Sequência única V1–V5 validada em banco vazio; volumes históricos foram preservados |
| Config por variáveis de ambiente | OK | `application.properties` usa `${DB_HOST}`, `${JWT_SECRET}`, etc. | `docker-compose.yml` fornece defaults |
| Listagens paginadas (Pageable, padrão 10, máx 50) | OK | `application.properties` linhas 6-7; controllers recebem `Pageable` | |
| Filtros opcionais combináveis | OK | `ChamadoRepository.buscarPaginado` com booleanos `filtrar*` | |
| Resposta com metadados da página | OK | `dto/PaginaResponse.java` (`content`, `pagina`, `tamanho`, `totalElementos`, `totalPaginas`) | |
| Erros JSON padronizados (timestamp, status, mensagem, caminho) | OK | `dto/ErroResponse.java` + `exception/GlobalExceptionHandler.java` | `@RestControllerAdvice` |

**Correções aplicadas neste ponto:** Nenhuma (já estava OK).

---

## 2) DTOs com MapStruct (12 pts)

| Item | Status | Evidência | Observação |
|------|--------|-----------|------------|
| Nenhum controller recebe/devolve entidade JPA | OK | `controller/*Controller.java` usam apenas DTOs (record) | |
| Um mapper por entidade, `@Mapper(componentModel = "spring")` | OK | `mapper/UsuarioMapper.java`, `SetorMapper.java`, `CategoriaMapper.java`, `ChamadoMapper.java`, `InteracaoMapper.java` | |
| Mapper injetado no service | OK | `@RequiredArgsConstructor` injeta o mapper em cada `@Service` | Ex.: `ChamadoService` linha 45 |
| Conversão de listas | OK | `toResponseList(...)` em todos os mappers | |
| Campo achatado (ex.: `categoria.nome` → `categoriaNome`) | OK | `ChamadoMapper.java` linhas 17-20 (`categoriaNome`, `setorSigla`, `solicitanteNome`, `tecnicoNome`) | |
| `@Mapping(target = "...", ignore = true)` para id, senha, dataAbertura, status | OK | `ChamadoMapper.java` linhas 38-40; `UsuarioMapper.java` linhas 26-30 | |
| Atualização parcial com `@MappingTarget` no PUT/PATCH | OK | `UsuarioMapper.atualizar` (linha 58), `SetorMapper.atualizar` (linha 35), `CategoriaMapper.atualizar` (linha 34), `ChamadoMapper.atualizar` (linha 60) | |
| Nenhuma conversão manual entidade↔DTO | OK | Controllers e services usam apenas os mappers MapStruct | Sem métodos `from()`/`toEntity()` nos DTOs |
| Senha NUNCA aparece em resposta | OK | `dto/UsuarioResponse.java` não tem campo `senha` | |

**Correções aplicadas neste ponto:** Nenhuma (já estava OK).

---

## 3) Spring Security + JWT (12 pts)

| Item | Status | Evidência | Observação |
|------|--------|-----------|------------|
| `Usuario implements UserDetails` | OK | `model/Usuario.java` linha 29 | `getUsername()` retorna email (linha 69) |
| `UserDetailsService` carrega por email | OK | `security/UsuarioDetailsService.java` linha 18 (`findByEmail`) | |
| Senha com BCrypt | OK | `security/PasswordEncoderConfig.java` (`BCryptPasswordEncoder`) | |
| `POST /auth/registrar` (sempre SOLICITANTE) | OK | `service/AuthService.java` linha 40 (`usuario.setTipo(TipoUsuario.SOLICITANTE)`) | Público |
| `POST /auth/login` (email+senha → token) | OK | `service/AuthService.java` linhas 47-60 | Público |
| Todo o resto exige `Authorization: Bearer <token>` | OK | `security/SecurityConfig.java` linhas 30-51 (`.anyRequest().authenticated()`) | |
| Token com subject=email, perfil, expiração | OK | `security/JwtService.java` linhas 39-42 (`.subject()`, `.claim("perfil", ...)`, `.expiration()`) | |
| STATELESS | OK | `SecurityConfig.java` linha 26 (`SESSION_CREATE_POLICY = STATELESS`) | |
| CSRF desabilitado | OK | `SecurityConfig.java` linha 25 (`.csrf(csrf -> csrf.disable())`) | |
| Filtro valida token a cada requisição | OK | `security/JwtAuthenticationFilter.java` (`OncePerRequestFilter`, linha 27) | |
| Chave e expiração por variável de ambiente | OK | `application.properties` linhas 9-10 (`${JWT_SECRET}`, `${JWT_EXPIRATION}`); `JwtService.java` construtor usa `@Value` | |
| Sem token/inválido = 401 JSON | OK | `security/JsonAuthenticationEntryPoint.java` + `SecurityErrorWriter.escrever` | |
| Sem permissão = 403 JSON | OK | `security/JsonAccessDeniedHandler.java` + `SecurityErrorWriter.escrever` | |
| Seed de usuário ADMIN documentado | OK | `V4__autenticacao_e_perfis.sql` insere `admin@chamados.local`; README documenta | |

**Correção aplicada:** `SecurityErrorWriter` injeta `tools.jackson.databind.ObjectMapper`, fornecido pela autoconfiguração Jackson 3 do Spring Boot 4. A dependência direta Jackson 2 foi removida após a inicialização revelar que não existia bean `com.fasterxml.jackson.databind.ObjectMapper`.

---

## 4) Perfis e regras de negócio (8 pts)

| Item | Status | Evidência | Observação |
|------|--------|-----------|------------|
| ADMIN: CRUD de setor e categoria | OK | `SecurityConfig.java` linhas 37-39 (`hasRole("ADMIN")`) | |
| ADMIN: cadastrar/editar/desativar técnicos vinculando a um setor | OK | `service/UsuarioService.java` (`criar` linha 43-45, `atualizar` linha 87-88, `desativar` linha 103) | |
| ADMIN: listar todos os chamados | OK | `ChamadoService.validarAcessoChamado` linha 226-228 (ADMIN tem acesso irrestrito) | |
| SOLICITANTE: abrir chamado | OK | `SecurityConfig.java` linha 41 (`.hasRole("SOLICITANTE")`); `ChamadoService.criar` linha 50 (`exigirPerfil(SOLICITANTE)`) | |
| SOLICITANTE: listar/consultar só os próprios | OK | `ChamadoService.listar` linhas 79-80 (sobrepõe `solicitanteId = ator.getId()`) | |
| SOLICITANTE: interagir nos próprios | OK | `validarAcessoChamado` linha 229-232 (verifica `solicitante.id == ator.id`) | |
| TECNICO: listar chamados do seu setor | OK | `ChamadoService.listar` linhas 81-86 (sobrepõe `setorId = ator.setor.id`) | |
| TECNICO: assumir ABERTO | OK | `ChamadoService.assumir` linhas 168-179 | |
| TECNICO: interagir | OK | `ChamadoService.registrarInteracao` linhas 133-136 (só técnico atribuído) | |
| TECNICO: encerrar com solução | OK | `ChamadoService.resolver` linhas 182-197 | |
| TECNICO nunca atua em chamado de outro setor | OK | `validarAcessoChamado` linha 233-236 (compara `categoria.setor.id` com `ator.setor.id`) | |
| Regras por URL em `SecurityFilterChain` | OK | `SecurityConfig.java` linhas 30-51 | |
| Pelo menos um `@PreAuthorize` | OK | `service/UsuarioService.java` linhas 35, 50, 58, 79, 97, 107 (`@PreAuthorize("hasRole('ADMIN')")`) | |
| Pelo menos uma regra verifica DONO com usuário AUTENTICADO | OK | `ChamadoService.validarAcessoChamado` linha 229-231 (`ator.getId()`) | Nunca usa id do cliente |
| Violação de perfil/dono/setor = 403 | OK | `exception/AcessoNegadoException` → `GlobalExceptionHandler.tratarAcessoNegado` → 403 | |
| Violação de estado do chamado = 409 | OK | `exception/RegraNegocioException` → `GlobalExceptionHandler.tratarRegraNegocio` → 409 | |

**Correções aplicadas neste ponto:** Nenhuma (já estava OK).

---

## 5) Infraestrutura e documentação (8 pts)

| Item | Status | Evidência | Observação |
|------|--------|-----------|------------|
| `docker compose up` funciona sem `.env` | OK | `docker-compose.yml`, novo volume `chamados_postgres_data_v2` | Testado em banco vazio: Flyway aplicou V1–V5, DB healthy e API iniciou |
| README completo | OK | `README.md` | Stack, perfis, credenciais, ambiente, endpoints, fluxo, Flyway e limitações documentados |
| Coleção de testes | OK | `postman/chamados-v2.postman_collection.json` + `requests.http` | Collection v2.1, tokens gravados em variáveis e requests protegidos com Bearer |
| Roteiro de demonstração de 5 min | OK | `ROTEIRO_DEMO_5MIN.md` | Login, abertura, assunção, interação, resolução, 401 e 403 na ordem |
| Guia de entrevista | OK | `GUIA_ENTREVISTA.md` | Projeto e fundamentos da disciplina com referência a classes/métodos |

**Lacunas encontradas e corrigidas nesta revisão:**
- Duas migrations tinham versão `V2`, impedindo resolução consistente pelo Flyway. O SQL foi preservado numa sequência única V1–V5; o Compose agora usa um novo volume, sem apagar os anteriores.
- A aplicação compilava, mas não iniciava porque o writer de erro dependia de um `ObjectMapper` Jackson 2 não criado pelo Spring Boot 4. A integração foi alinhada ao Jackson 3 do Boot.
- O roteiro não obtinha `$TEC_TOKEN`, tinha etapas extras e excedia a ordem solicitada. Foi refeito como fluxo sequencial executável em Fish.
- O guia de entrevista cobria somente perguntas de projeto. Foram adicionadas respostas curtas para os fundamentos de IoC, JPA, HTTP, JWT, Docker e BCrypt.

---

## Resumo das correções desta revisão

| Arquivo | Alteração |
|---------|-----------|
| `src/main/resources/db/migration/V3__permitir_perfil_admin.sql` a `V5__corrigir_senhas_seed.sql` | Versões únicas e ordenadas; conteúdo SQL preservado |
| `docker-compose.yml` | Volume novo e isolado para a cadeia limpa |
| `src/main/java/br/edu/ifrn/chamados/security/SecurityErrorWriter.java`, `pom.xml` | Jackson 3 do Spring Boot 4; dependência Jackson 2 removida |
| `README.md`, `ROTEIRO_DEMO_5MIN.md`, `GUIA_ENTREVISTA.md` | Corrigidos/expandidos conforme os requisitos da Parte A–C |

**Validação:** `docker compose up --build -d` em banco vazio aplicou V1–V5, iniciou API e PostgreSQL; o smoke test concluiu login ADMIN/SOLICITANTE/TECNICO, chamado até RESOLVIDO, 401 e 403. Testes Maven: `./mvnw clean verify`.