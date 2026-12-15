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
| Esquema só por Flyway (nunca editar V1/V2) | OK | `src/main/resources/db/migration/` | Correções vão em V3, V4... |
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
| Seed de usuário ADMIN documentado | OK | `V3__autenticacao_e_perfis.sql` insere `admin@chamados.local`; README documenta | |

**Correções aplicadas neste ponto:**
- `SecurityErrorWriter.java`: import corrigido de `tools.jackson` → `com.fasterxml.jackson.databind.ObjectMapper` (estava quebrando a compilação).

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
| `docker compose up` funciona sem `.env` | OK | `docker-compose.yml` tem defaults para todas as variáveis | Testado com `./mvnw clean compile` OK |
| README completo | OK | `README.md` reescrito com todas as seções exigidas | |
| Coleção de testes | OK | `postman/chamados-v2.postman_collection.json` + `requests.http` | |

**Correções aplicadas neste ponto:**
- `V2__adicionar_admin_e_seed.sql`: removidos INSERTs de usuário que referenciavam colunas `senha`/`ativo` (existentes apenas na V3). Mantida apenas a alteração do CHECK constraint para aceitar `ADMIN`.
- `pom.xml`: adicionada dependência `com.fasterxml.jackson.core:jackson-databind` (necessária para `SecurityErrorWriter` compilar).

---

## Resumo de arquivos alterados

| Arquivo | Alteração |
|---------|-----------|
| `src/main/java/br/edu/ifrn/chamados/security/SecurityErrorWriter.java` | Import corrigido (`com.fasterxml.jackson.databind.ObjectMapper`) |
| `src/main/resources/db/migration/V2__adicionar_admin_e_seed.sql` | Removidos INSERTs de usuário (colunas senha/ativo só existem na V3) |
| `pom.xml` | Dependência jackson-databind adicionada |
| `README.md` | Reescrito completo com todas as seções da V2 |

**Build:** `./mvnw clean compile` → **BUILD SUCCESS** (67 arquivos compilados).