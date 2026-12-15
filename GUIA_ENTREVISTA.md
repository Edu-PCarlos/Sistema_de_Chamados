# GUIA DE ESTUDO — ENTREVISTA (V2)

Respostas curtas (30 a 60 s) para cada item, com referência precisa aos **MEUS arquivos** (classe e método).

---

## 1) Projeto — Sistema de Chamados

### 1.1 Onde está a regra que impede técnico de outro setor assumir um chamado?

**Resposta:** Em `ChamadoService.validarAcessoChamado(Chamado, Usuario)`, linhas 225-239. O método compara `chamado.getCategoria().getSetor().getId()` com `ator.getSetor().getId()`. Se não bater, lança `AcessoNegadoException` (403). É chamado por `assumir()` (linha 171) e `resolver()` (linha 186). Assim, um técnico do setor MANUT não pode assumir um chamado de categoria do COTIC.

**Arquivo:** `src/main/java/br/edu/ifrn/chamados/service/ChamadoService.java`  
**Método:** `validarAcessoChamado` (linha 225)  
**Tempo:** ~45 s

---

### 1.2 Onde está o código gerado pelo MapStruct e o que ele faz?

**Resposta:** Após `./mvnw compile`, fica em `target/generated-sources/annotations/br/edu/ifrn/chamados/mapper/`. As classes geradas (ex.: `ChamadoMapperImpl`) fazem a cópia campo a campo entre entidade JPA e DTO record, aplicando os `@Mapping` (campos achatados como `categoriaNome`, `ignore` de `id`/`senha`/`dataAbertura`/`status`, `@MappingTarget` para atualização parcial). Nada é escrito à mão.

**Arquivo gerado:** `target/generated-sources/annotations/br/edu/ifrn/chamados/mapper/*Impl.java`  
**Mapper fonte:** `src/main/java/br/edu/ifrn/chamados/mapper/ChamadoMapper.java`  
**Tempo:** ~45 s

---

### 1.3 Como o filtro JWT identifica o usuário, passo a passo?

**Resposta:**
1. `JwtAuthenticationFilter.doFilterInternal()` (linha 27) é executado em toda requisição (`OncePerRequestFilter`).
2. Lê o cabeçalho `Authorization: Bearer <token>` (linha 32-33).
3. Extrai o email (subject) do token via `jwtService.extrairEmail(token)` (linha 52).
4. Carrega o usuário pelo email com `usuarioDetailsService.loadUserByUsername(email)` (linha 37), que consulta `UsuarioRepository.findByEmail()`.
5. Valida o token com `jwtService.validoPara(token, usuario)` (linha 38): verifica assinatura, expiração, email e perfil.
6. Se válido, monta `UsernamePasswordAuthenticationToken` com as authorities do usuário e coloca no `SecurityContextHolder` (linhas 39-42).

**Arquivo:** `src/main/java/br/edu/ifrn/chamados/security/JwtAuthenticationFilter.java`  
**Método:** `doFilterInternal` (linha 27)  
**Tempo:** ~60 s

---

### 1.4 Onde o dono do recurso é verificado?

**Resposta:** Em `ChamadoService.validarAcessoChamado(Chamado, Usuario)`, linhas 225-239. Para `SOLICITANTE`, verifica `chamado.getSolicitante().getId().equals(ator.getId())` (linha 230) — ou seja, o dono vem do usuário autenticado no token, nunca de um `id` enviado pelo cliente. Também usado em `buscarPorId` (linha 123), `registrarInteracao` (linha 130), `assumir` (linha 171), `resolver` (linha 186) e `cancelar` (linha 203).

**Arquivo:** `src/main/java/br/edu/ifrn/chamados/service/ChamadoService.java`  
**Método:** `validarAcessoChamado` (linha 225)  
**Tempo:** ~45 s

---

### 1.5 Por que 403 e não 409?

**Resposta:** 403 (Forbidden) significa "você está autenticado, mas não tem permissão para esse recurso/ação" — usado para violação de **perfil, dono ou setor** (`AcessoNegadoException`, mapeado em `GlobalExceptionHandler.tratarAcessoNegado`, linha 31). 409 (Conflict) significa "a requisição não pode ser concluída por conflito de estado" — usado para violação de **estado do chamado** ou integridade (`RegraNegocioException`, mapeado em `GlobalExceptionHandler.tratarRegraNegocio`, linha 55, retorna `HttpStatus.CONFLICT`). Ex.: tentar interagir em chamado já RESOLVIDO é 409; solicitante acessar chamado alheio é 403.

**Arquivo:** `src/main/java/br/edu/ifrn/chamados/exception/GlobalExceptionHandler.java`  
**Métodos:** `tratarAcessoNegado` (linha 31) e `tratarRegraNegocio` (linha 55)  
**Tempo:** ~45 s