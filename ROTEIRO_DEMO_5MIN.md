# ROTEIRO DE DEMONSTRAÇÃO — 5 MINUTOS (V2)

Fluxo completo usando `curl` contra `http://localhost:8080`.  
Pré-requisito: `docker compose up --build` já executado e API respondendo.

---

## Passo 0 — Subir a API (0:30)

```bash
docker compose up --build
```
Aguardar logs mostra `Started ChamadosApplication` e banco saudável.

---

## Passo 1 — Login do administrador (0:30)

```bash
curl -s -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@chamados.local","senha":"password"}'
```

**Resposta esperada (200):**
```json
{"token":"eyJ...","tipo":"Bearer","expiraEm":3600,"perfil":"ADMIN","email":"admin@chamados.local"}
```

Guarde o valor de `token` na variável `$ADMIN_TOKEN`.

---

## Passo 2 — Login de um solicitante (0:30)

```bash
curl -s -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"ana.silva@example.edu.br","senha":"password"}'
```

**Resposta esperada (200):** token com `perfil":"SOLICITANTE"`.  
Guarde em `$SOL_TOKEN`.

---

## Passo 3 — Abrir um chamado (SOLICITANTE) (0:30)

```bash
curl -s -X POST http://localhost:8080/chamados \
  -H "Authorization: Bearer $SOL_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"titulo":"Falha no Wi-Fi","descricao":"Sem conexão no laboratório.","local":"Lab 1","prioridade":"ALTA","categoriaId":1}'
```

**Resposta esperada (201):** `ChamadoResponse` com `status:"ABERTO"`, `solicitanteNome:"Ana Silva"`, `tecnicoNome:null`.  
Guarde o `id` retornado em `$CHAMADO_ID`.

---

## Passo 4 — Técnico lista chamados do próprio setor (0:30)

```bash
curl -s -X GET "http://localhost:8080/chamados?status=ABERTO&setorId=1" \
  -H "Authorization: Bearer $TEC_TOKEN"
```

Onde `$TEC_TOKEN` é o login de `carla.souza@example.edu.br` (TECNICO, setor COTIC = 1).  
**Resposta esperada (200):** lista paginada contendo o chamado recém-aberto.

---

## Passo 5 — Técnico assume o chamado (0:30)

```bash
curl -s -X PATCH "http://localhost:8080/chamados/$CHAMADO_ID/assumir" \
  -H "Authorization: Bearer $TEC_TOKEN"
```

**Resposta esperada (200):** `status:"EM_ATENDIMENTO"`, `tecnicoNome:"Carla Souza"`.

---

## Passo 6 — Técnico registra interação (0:30)

```bash
curl -s -X POST "http://localhost:8080/chamados/$CHAMADO_ID/interacoes" \
  -H "Authorization: Bearer $TEC_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"texto":"Estou verificando o ponto de acesso."}'
```

**Resposta esperada (201):** `InteracaoResponse` com `autorNome:"Carla Souza"`.

---

## Passo 7 — Técnico resolve o chamado (0:30)

```bash
curl -s -X PATCH "http://localhost:8080/chamados/$CHAMADO_ID/resolver" \
  -H "Authorization: Bearer $TEC_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"solucao":"Ponto de acesso reiniciado e conexão restabelecida."}'
```

**Resposta esperada (200):** `status:"RESOLVIDO"`, `dataFechamento` preenchido, `solucao` com o texto.

---

## Passo 8 — Caso de acesso negado: 401 (sem token) (0:30)

```bash
curl -s -i -X GET http://localhost:8080/chamados
```

**Resposta esperada (401):**
```json
{"timestamp":"...","status":401,"mensagem":"Autenticação necessária ou token inválido","caminho":"/chamados"}
```

---

## Passo 9 — Caso de acesso negado: 403 (perfil inadequado) (0:30)

Solicitante tentando criar um setor (apenas ADMIN):

```bash
curl -s -i -X POST http://localhost:8080/setores \
  -H "Authorization: Bearer $SOL_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"nome":"Setor indevido","sigla":"NAO"}'
```

**Resposta esperada (403):**
```json
{"timestamp":"...","status":403,"mensagem":"Acesso negado para este perfil","caminho":"/setores"}
```

---

## Passo 10 — Caso de acesso negado: 403 (dono de recurso) (0:30)

Solicitante Ana tentando acessar chamado de outro solicitante (Bruno):

```bash
# Primeiro Bruno abre um chamado (com $BRU_TOKEN), depois Ana tenta acessar:
curl -s -i -X GET "http://localhost:8080/chamados/$CHAMADO_ID_BRUNO" \
  -H "Authorization: Bearer $SOL_TOKEN"
```

**Resposta esperada (403):** `mensagem:"Você não tem acesso a este chamado"`.

---

## Passo 11 — Caso de conflito de estado: 409 (0:30)

Tentar interação em chamado já RESOLVIDO:

```bash
curl -s -i -X POST "http://localhost:8080/chamados/$CHAMADO_ID/interacoes" \
  -H "Authorization: Bearer $SOL_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"texto":"Depois da resolução."}'
```

**Resposta esperada (409):** `mensagem:"Chamados resolvidos ou cancelados não aceitam alterações"`.

---

## Tempo total estimado: ~5 minutos

| Etapa | Ação | Comando chave |
|-------|------|---------------|
| 1 | Subir | `docker compose up --build` |
| 2 | Login admin | `POST /auth/login` |
| 3 | Abrir chamado | `POST /chamados` |
| 4 | Técnico assume | `PATCH /chamados/{id}/assumir` |
| 5 | Interação | `POST /chamados/{id}/interacoes` |
| 6 | Resolver | `PATCH /chamados/{id}/resolver` |
| 7 | 401 | `GET /chamados` sem token |
| 8 | 403 | `POST /setores` como SOLICITANTE |
| 9 | 409 | `POST /chamados/{id}/interacoes` em chamado RESOLVIDO |
