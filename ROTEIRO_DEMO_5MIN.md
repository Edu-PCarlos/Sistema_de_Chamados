# ROTEIRO DE DEMONSTRAÇÃO — 5 MINUTOS (V2)

Sequência executável em shell Fish contra `http://localhost:8080`, sem `.env`. Use `jq` para extrair os campos JSON. Na primeira execução, a build pode levar mais de cinco minutos; se a rede estiver lenta, construa a imagem antes da apresentação.

## 0. Subir a aplicação (0:40)

```fish
docker compose up --build -d
docker compose ps
```

Confirme `db` como `healthy` e `api` como `Up`. Se necessário, aguarde `Started ChamadosApplication` em `docker compose logs --tail=40 api`.

## 1. Login dos perfis seed (0:40)

```fish
set -gx ADMIN_TOKEN (curl -fsS -X POST http://localhost:8080/auth/login -H 'Content-Type: application/json' -d '{"email":"admin@chamados.local","senha":"password"}' | jq -r '.token')
set -gx SOL_TOKEN (curl -fsS -X POST http://localhost:8080/auth/login -H 'Content-Type: application/json' -d '{"email":"ana.silva@example.edu.br","senha":"password"}' | jq -r '.token')
set -gx TEC_TOKEN (curl -fsS -X POST http://localhost:8080/auth/login -H 'Content-Type: application/json' -d '{"email":"carla.souza@example.edu.br","senha":"password"}' | jq -r '.token')
```

Os logins são públicos e retornam token JWT e perfil. Não imprima os tokens durante a apresentação.

## 2. Solicitante abre chamado (0:35)

```fish
set OPENED (curl -fsS -X POST http://localhost:8080/chamados -H "Authorization: Bearer $SOL_TOKEN" -H 'Content-Type: application/json' -d '{"titulo":"Falha no Wi-Fi","descricao":"Sem conexão no laboratório.","local":"Lab 1","prioridade":"ALTA","categoriaId":1}')
set -gx CHAMADO_ID (printf '%s\n' "$OPENED" | jq -r '.id')
printf '%s\n' "$OPENED" | jq '{id,status,solicitanteNome,categoriaNome}'
```

Esperado: HTTP 201 e `status: ABERTO`.

## 3. Técnico assume o chamado (0:35)

```fish
curl -fsS -X PATCH "http://localhost:8080/chamados/$CHAMADO_ID/assumir" -H "Authorization: Bearer $TEC_TOKEN" | jq '{id,status,tecnicoNome}'
```

Esperado: HTTP 200 e `status: EM_ATENDIMENTO`.

## 4. Interação no chamado (0:30)

```fish
curl -fsS -X POST "http://localhost:8080/chamados/$CHAMADO_ID/interacoes" -H "Authorization: Bearer $SOL_TOKEN" -H 'Content-Type: application/json' -d '{"texto":"Ainda estou sem acesso à rede."}' | jq '{id,texto,autorNome}'
```

Esperado: HTTP 201 e `autorNome: Ana Silva`.

## 5. Técnico encerra com solução (0:35)

```fish
curl -fsS -X PATCH "http://localhost:8080/chamados/$CHAMADO_ID/resolver" -H "Authorization: Bearer $TEC_TOKEN" -H 'Content-Type: application/json' -d '{"solucao":"Ponto de acesso reiniciado e conexão restabelecida."}' | jq '{id,status,solucao,dataFechamento}'
```

Esperado: HTTP 200 e `status: RESOLVIDO`.

## 6. Acesso negado: sem token (0:20)

```fish
curl -i http://localhost:8080/chamados
```

Esperado: HTTP 401 e JSON com `timestamp`, `status`, `mensagem` e `caminho`.

## 7. Acesso negado: perfil errado (0:20)

```fish
curl -i -X POST http://localhost:8080/setores -H "Authorization: Bearer $SOL_TOKEN" -H 'Content-Type: application/json' -d '{"nome":"Setor indevido","sigla":"NAO"}'
```

Esperado: HTTP 403 e o mesmo formato JSON padronizado. A solicitante está autenticada, mas não autorizada a administrar setores.

**Tempo estimado de execução:** 4:15, com margem para mostrar as respostas. O primeiro build pode exceder os cinco minutos.