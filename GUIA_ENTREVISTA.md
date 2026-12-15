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

---

## 2) Disciplina — fundamentos

### 2.1 IoC e injeção de dependência

**Resposta curta (30–45 s):** Inversão de Controle significa que o Spring, e não o código da aplicação, controla a criação e a ligação dos objetos. Injeção de Dependência é a forma de fornecer a um objeto aquilo de que precisa. Neste projeto, `ChamadoService` recebe repositories e mappers pelo construtor, gerado por `@RequiredArgsConstructor`; `@Service` permite ao container descobrir e gerenciar esse bean. Isso reduz acoplamento e facilita testes com dependências substituídas por mocks.

**Referências:** `service/ChamadoService.java`, classe `ChamadoService`; `@Service`, `@RequiredArgsConstructor` e campos finais.

### 2.2 Ciclo de vida de um bean

**Resposta curta (30–45 s):** Durante a inicialização, o `ApplicationContext` encontra componentes como `@Service`, cria os beans, resolve suas dependências e as injeta. Depois executa callbacks de inicialização, quando declarados, e disponibiliza os objetos para uso; no encerramento, executa callbacks de destruição. Beans Spring são singleton por padrão, então uma instância é compartilhada pelo contexto. A aplicação não deve guardar estado de uma requisição em um service singleton.

**Referências:** `ChamadosApplication.java`; classes anotadas com `@Service`, `@Component` e métodos `@Bean`, por exemplo `security/PasswordEncoderConfig.passwordEncoder()`.

### 2.3 LAZY, EAGER e N+1

**Resposta curta (30–50 s):** `LAZY` adia carregar uma associação até ela ser acessada; `EAGER` pede que seja carregada junto com a entidade, o que pode trazer dados desnecessários. N+1 acontece quando uma consulta carrega uma lista e, para cada item, outra consulta busca uma relação. Neste projeto, `Chamado` usa associações `LAZY`; a consulta paginada `buscarPaginado` usa `JOIN FETCH` para solicitante, categoria, setor e técnico, evitando essas consultas repetidas no fluxo de listagem.

**Referências:** `model/Chamado.java`, relações `@ManyToOne` e `@OneToMany`; `repository/ChamadoRepository.buscarPaginado()`.

### 2.4 `@Transactional`

**Resposta curta (30–45 s):** `@Transactional` define uma fronteira de transação: as operações do método são confirmadas juntas se ele termina normalmente e revertidas se ocorre uma exceção que provoca rollback. Isso evita, por exemplo, persistir metade de uma alteração de chamado. `readOnly = true` comunica que a operação é de leitura e permite otimizações do provider. Colocamos a fronteira no service porque é ali que a regra de negócio coordena repositories.

**Referências:** `service/ChamadoService.criar()`, `assumir()`, `resolver()` e métodos marcados `@Transactional(readOnly = true)`.

### 2.5 Por que usar DTO

**Resposta curta (30–45 s):** DTO é um contrato de entrada ou saída da API separado do modelo de persistência. Ele evita expor relações e detalhes internos do JPA, permite validar o que o cliente pode enviar e reduz o risco de vazar campos como senha. Aqui os controllers trabalham com records em `dto/`, e os mappers MapStruct convertem entre DTOs e entidades. Assim, a estrutura do banco pode evoluir sem obrigar a expor a mesma estrutura aos clientes.

**Referências:** `dto/UsuarioResponse.java`, `dto/ChamadoRequest.java`, `mapper/UsuarioMapper.java`, `controller/ChamadoController.java`.

### 2.6 Autenticação x autorização

**Resposta curta (30–45 s):** Autenticação responde “quem é você?”; o login valida email e senha e emite o JWT. Autorização responde “o que você pode fazer?”; depois da identidade estabelecida, roles e regras de dono/setor decidem o acesso. A chain aplica perfis por URL, enquanto `ChamadoService` verifica dono e setor do recurso. Por isso, credenciais válidas não dão automaticamente permissão para qualquer operação.

**Referências:** `service/AuthService.login()`, `security/JwtAuthenticationFilter.doFilterInternal()`, `security/SecurityConfig.securityFilterChain()` e `service/ChamadoService.validarAcessoChamado()`.

### 2.7 Conteúdo do JWT e senha

**Resposta curta (30–45 s):** O token deste sistema tem `sub` com o email, claim `perfil`, `iat` e `exp`, e é assinado pela API. A assinatura permite detectar alteração, mas JWT assinado não é necessariamente criptografado: seu payload pode ser lido por quem possui o token. Por isso não se coloca senha, hash de senha ou dado secreto nas claims. A senha é verificada no login e continua armazenada apenas como BCrypt no banco.

**Referências:** `security/JwtService.emitir()` e `validoPara()`; `service/AuthService.login()`.

### 2.8 Imagem x container

**Resposta curta (30–45 s):** Uma imagem Docker é o artefato imutável que contém a aplicação e suas dependências; um container é uma instância em execução dessa imagem, com processo, rede e filesystem próprios. O `Dockerfile` usa uma etapa Maven para compilar e outra imagem JRE menor para executar o JAR. O Compose instancia a imagem da API e a imagem do PostgreSQL e conecta os serviços numa rede.

**Referências:** `Dockerfile`, estágios `build` e runtime; `docker-compose.yml`, serviços `api` e `db`.

### 2.9 Stateless

**Resposta curta (30–45 s):** Stateless significa que o servidor não guarda uma sessão de autenticação entre requisições. Cada chamada protegida traz o JWT no header `Authorization`; o filtro valida assinatura, expiração, usuário e perfil e monta a autenticação daquele request. Isso simplifica escalar várias instâncias porque elas não precisam compartilhar sessão, embora todas precisem da mesma chave de validação. Neste projeto a política é `STATELESS` e CSRF está desabilitado.

**Referências:** `security/SecurityConfig.securityFilterChain()` e `security/JwtAuthenticationFilter.doFilterInternal()`.

### 2.10 BCrypt: hash, salt e comparação

**Resposta curta (30–45 s):** BCrypt é uma função de hash de senha, não criptografia reversível. Ela incorpora um salt aleatório e um custo computacional; duas codificações da mesma senha podem ser diferentes. No login, o encoder compara a senha apresentada com o hash armazenado, sem recuperar a senha original. Usar criptografia reversível exigiria guardar uma chave para descriptografar todas as senhas, aumentando muito o impacto de um vazamento.

**Referências:** `security/PasswordEncoderConfig.passwordEncoder()`, `service/AuthService.registrar()` e `service/AuthService.login()`.