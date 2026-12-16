#!/usr/bin/env bash
# ==============================================================================
#  Demonstração automatizada - Sistema de Chamados v2 (DSC / IFRN)
#
#  Executa o fluxo pedido na entrevista:
#    login -> abrir chamado -> técnico assume -> interação -> encerramento
#  e os casos de acesso negado (401, 403), além de 400 e 409.
#
#  Uso (com a API no ar: docker compose up -d):
#    ./demo_professor.sh                  # roda tudo de uma vez
#    PAUSAR=1 ./demo_professor.sh         # espera ENTER entre as etapas (bom p/ falar)
#    BASE_URL=http://localhost:8080 ./demo_professor.sh
#
#  Requisitos: bash e curl. Não usa jq.
#  Observação: cada execução cria 1 usuário e 1 chamado de teste novos.
#  Para voltar ao estado inicial: docker compose down -v
# ==============================================================================
set -u

BASE_URL="${BASE_URL:-http://localhost:8080}"
SENHA_SEED="${SENHA_SEED:-password}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@chamados.local}"
PAUSAR="${PAUSAR:-0}"

# ---------- cores (só se for terminal) ----------
if [[ -t 1 ]]; then
    VERDE=$'\033[32m'; VERMELHO=$'\033[31m'; AMARELO=$'\033[33m'
    AZUL=$'\033[36m'; NEGRITO=$'\033[1m'; RESET=$'\033[0m'
else
    VERDE=""; VERMELHO=""; AMARELO=""; AZUL=""; NEGRITO=""; RESET=""
fi

TMP="$(mktemp)"; TODAS="$(mktemp)"
trap 'rm -f "$TMP" "$TODAS"' EXIT

OK=0; FALHAS=0
STATUS=""; BODY=""

# ---------- utilitários ----------
etapa() {
    printf '\n%s%s== %s ==%s\n' "$NEGRITO" "$AZUL" "$1" "$RESET"
    if [[ "$PAUSAR" == "1" ]]; then read -r -p "   [Enter para continuar] " _; fi
}

registrar() { # registrar <ok|falha> <mensagem>
    if [[ "$1" == "ok" ]]; then
        OK=$((OK + 1)); printf '  %s[ OK ]%s %s\n' "$VERDE" "$RESET" "$2"
    else
        FALHAS=$((FALHAS + 1)); printf '  %s[FALHA]%s %s\n' "$VERMELHO" "$RESET" "$2"
    fi
}

# req <descrição> <status esperado> <MÉTODO> <caminho> [token] [corpo-json]
req() {
    local desc="$1" esperado="$2" metodo="$3" caminho="$4" token="${5:-}" corpo="${6:-}"
    local args=(-s -o "$TMP" -w '%{http_code}' -X "$metodo" "$BASE_URL$caminho")
    [[ -n "$token" ]] && args+=(-H "Authorization: Bearer $token")
    [[ -n "$corpo" ]] && args+=(-H 'Content-Type: application/json' -d "$corpo")

    if ! STATUS="$(curl "${args[@]}")"; then
        printf '\n%sNão consegui conectar em %s.%s\nSuba a API com: docker compose up -d\n' \
            "$VERMELHO" "$BASE_URL" "$RESET"
        exit 2
    fi
    BODY="$(cat "$TMP")"
    cat "$TMP" >> "$TODAS"; echo >> "$TODAS"

    if [[ "$STATUS" == "$esperado" ]]; then
        registrar ok "$metodo $caminho -> $STATUS  ${AMARELO}($desc)${RESET}"
    else
        registrar falha "$metodo $caminho -> recebido $STATUS, esperado $esperado ($desc)"
        printf '         resposta: %s\n' "$BODY"
    fi
}

# confere se a última resposta contém um padrão (regex estendida)
corpo_contem() { # corpo_contem <descrição> <regex>
    if grep -Eq "$2" <<<"$BODY"; then registrar ok "$1"; else
        registrar falha "$1"; printf '         resposta: %s\n' "$BODY"; fi
}

campo_texto() { sed -n 's/.*"'"$1"'" *: *"\([^"]*\)".*/\1/p' <<<"$BODY" | head -n 1; }
campo_numero() { grep -Eo '"'"$1"'" *: *[0-9]+' <<<"$BODY" | head -n 1 | grep -Eo '[0-9]+$'; }

login() { # login <email> <senha>  -> imprime o token
    local corpo="{\"email\":\"$1\",\"senha\":\"$2\"}"
    req "login de $1" 200 POST /auth/login "" "$corpo" >&2
    campo_texto token
}

printf '%s%sDemonstração automatizada - Sistema de Chamados v2%s\n' "$NEGRITO" "$AZUL" "$RESET"
printf 'API: %s\n' "$BASE_URL"

# ------------------------------------------------------------------------------
etapa "1. Segurança: sem token ou token inválido -> 401"
req "sem token" 401 GET /usuarios/me
corpo_contem "erro em JSON padronizado (timestamp/status/mensagem/caminho)" \
    '"timestamp".*"status".*401|"status".*401.*"mensagem"'
req "token inválido" 401 GET /usuarios/me "abc.def.ghi"

# ------------------------------------------------------------------------------
etapa "2. Cadastro público e login"
STAMP="$(date +%s)"
EMAIL_DEMO="demo.$STAMP@example.edu.br"
SENHA_DEMO="senha-demo-$STAMP"
req "registrar novo solicitante" 201 POST /auth/registrar "" \
    "{\"nome\":\"Solicitante Demo\",\"email\":\"$EMAIL_DEMO\",\"matricula\":\"DEMO$STAMP\",\"senha\":\"$SENHA_DEMO\"}"
corpo_contem "perfil criado é SOLICITANTE" '"tipo" *: *"SOLICITANTE"'
req "e-mail duplicado" 409 POST /auth/registrar "" \
    "{\"nome\":\"Outro\",\"email\":\"$EMAIL_DEMO\",\"matricula\":\"X$STAMP\",\"senha\":\"$SENHA_DEMO\"}"
req "dados inválidos (e-mail mal formatado)" 400 POST /auth/registrar "" \
    '{"nome":"X","email":"invalido","matricula":"1","senha":"12345678"}'
req "senha errada" 401 POST /auth/login "" "{\"email\":\"$EMAIL_DEMO\",\"senha\":\"errada\"}"

TK_SOL="$(login "$EMAIL_DEMO" "$SENHA_DEMO")"
TK_OUTRO="$(login "bruno.costa@example.edu.br" "$SENHA_SEED")"
TK_TEC="$(login "carla.souza@example.edu.br" "$SENHA_SEED")"
TK_TEC2="$(login "diego.lima@example.edu.br" "$SENHA_SEED")"
TK_ADMIN="$(login "$ADMIN_EMAIL" "$SENHA_SEED")"
for t in "$TK_SOL" "$TK_OUTRO" "$TK_TEC" "$TK_TEC2" "$TK_ADMIN"; do
    if [[ -z "$t" ]]; then
        printf '\n%sFalha ao obter tokens. Banco criado do zero? Tente: docker compose down -v && docker compose up --build%s\n' "$VERMELHO" "$RESET"
        exit 2
    fi
done

req "quem sou eu (solicitante)" 200 GET /usuarios/me "$TK_SOL"
req "quem sou eu (técnico, com setor)" 200 GET /usuarios/me "$TK_TEC"

# ------------------------------------------------------------------------------
etapa "3. Solicitante abre um chamado"
req "listar categorias (qualquer autenticado)" 200 GET "/categorias?nome=Rede&size=50" "$TK_SOL"
CATEGORIA_ID="$(campo_numero id)"
if [[ -z "$CATEGORIA_ID" ]]; then CATEGORIA_ID=1; fi
req "abrir chamado" 201 POST /chamados "$TK_SOL" \
    "{\"titulo\":\"Wi-Fi caiu no laboratório\",\"descricao\":\"Sem conexão desde cedo\",\"local\":\"Lab 1\",\"prioridade\":\"ALTA\",\"categoriaId\":$CATEGORIA_ID}"
CHAMADO_ID="$(campo_numero id)"
corpo_contem "nasce com status ABERTO" '"status" *: *"ABERTO"'
if [[ -z "$CHAMADO_ID" ]]; then
    printf '\n%sNão consegui o id do chamado criado.%s\n' "$VERMELHO" "$RESET"; exit 2
fi
printf '  chamado criado: id %s\n' "$CHAMADO_ID"
req "campos obrigatórios vazios" 400 POST /chamados "$TK_SOL" \
    "{\"titulo\":\"\",\"descricao\":\"\",\"local\":\"\",\"categoriaId\":$CATEGORIA_ID}"

# ------------------------------------------------------------------------------
etapa "4. Acesso negado (403): perfil e dono do recurso"
req "solicitante tenta criar setor (só ADMIN)" 403 POST /setores "$TK_SOL" '{"nome":"Teste","sigla":"TST"}'
req "outro solicitante tenta ver o chamado" 403 GET "/chamados/$CHAMADO_ID" "$TK_OUTRO"
req "técnico de OUTRO setor tenta assumir" 403 PATCH "/chamados/$CHAMADO_ID/assumir" "$TK_TEC2"
req "solicitante tenta assumir (só técnico)" 403 PATCH "/chamados/$CHAMADO_ID/assumir" "$TK_SOL"

# ------------------------------------------------------------------------------
etapa "5. Técnico do setor assume e atende"
req "técnico do setor assume" 200 PATCH "/chamados/$CHAMADO_ID/assumir" "$TK_TEC"
corpo_contem "status virou EM_ATENDIMENTO" '"status" *: *"EM_ATENDIMENTO"'
req "técnico registra interação" 201 POST "/chamados/$CHAMADO_ID/interacoes" "$TK_TEC" \
    '{"texto":"Estamos verificando o roteador do laboratório."}'
req "solicitante responde na interação" 201 POST "/chamados/$CHAMADO_ID/interacoes" "$TK_SOL" \
    '{"texto":"Obrigado, aguardo."}'
req "usuário alheio tenta interagir" 403 POST "/chamados/$CHAMADO_ID/interacoes" "$TK_OUTRO" \
    '{"texto":"Intromissão"}'
req "outro técnico tenta resolver" 403 PATCH "/chamados/$CHAMADO_ID/resolver" "$TK_TEC2" \
    '{"solucao":"Tentativa indevida"}'
req "solicitante tenta cancelar chamado em atendimento (transição inválida)" 409 \
    PATCH "/chamados/$CHAMADO_ID/cancelar" "$TK_SOL"

# ------------------------------------------------------------------------------
etapa "6. Encerramento"
req "resolver sem informar a solução" 400 PATCH "/chamados/$CHAMADO_ID/resolver" "$TK_TEC" '{"solucao":""}'
req "técnico atribuído resolve com solução" 200 PATCH "/chamados/$CHAMADO_ID/resolver" "$TK_TEC" \
    '{"solucao":"Roteador reiniciado e firmware atualizado."}'
corpo_contem "status virou RESOLVIDO" '"status" *: *"RESOLVIDO"'
corpo_contem "dataFechamento preenchida" '"dataFechamento" *: *"[0-9]'
req "interação em chamado resolvido" 409 POST "/chamados/$CHAMADO_ID/interacoes" "$TK_SOL" \
    '{"texto":"Mais uma coisa"}'
req "detalhe do chamado com histórico (dono)" 200 GET "/chamados/$CHAMADO_ID" "$TK_SOL"
corpo_contem "interações aparecem no detalhe" 'Estamos verificando'

# ------------------------------------------------------------------------------
etapa "7. Listagens, paginação e visibilidade por perfil"
req "ADMIN lista todos os chamados" 200 GET "/chamados?page=0&size=10&sort=dataAbertura,desc" "$TK_ADMIN"
corpo_contem "resposta traz metadados de página" '"totalElementos"'
req "solicitante lista só os próprios" 200 GET "/chamados?page=0&size=10" "$TK_SOL"
req "filtro combinado (status + prioridade)" 200 GET "/chamados?status=RESOLVIDO&prioridade=ALTA" "$TK_ADMIN"
req "filtro com valor inválido" 400 GET "/chamados?status=XYZ" "$TK_ADMIN"
req "tamanho de página limitado a 50" 200 GET "/setores?size=100" "$TK_ADMIN"
corpo_contem "size=100 vira 50" '"tamanho" *: *50'
req "ADMIN lista usuários" 200 GET /usuarios "$TK_ADMIN"
req "solicitante não lista usuários" 403 GET /usuarios "$TK_SOL"
req "recurso inexistente" 404 GET /chamados/999999 "$TK_ADMIN"

# ------------------------------------------------------------------------------
etapa "8. A senha nunca aparece nas respostas"
if grep -Eiq '"(senha|password)" *:' "$TODAS"; then
    registrar falha "alguma resposta continha o campo senha"
else
    registrar ok "nenhuma resposta continha senha ou hash"
fi

# ---------- resumo ----------
TOTAL=$((OK + FALHAS))
printf '\n%s================ RESUMO ================%s\n' "$NEGRITO" "$RESET"
printf 'Verificações: %s   %sOK: %s%s   %sFalhas: %s%s\n' "$TOTAL" "$VERDE" "$OK" "$RESET" "$VERMELHO" "$FALHAS" "$RESET"
if (( FALHAS == 0 )); then
    printf '%s%sTudo certo para a demonstração.%s\n' "$NEGRITO" "$VERDE" "$RESET"
    exit 0
fi
printf '%s%sHá falhas: confira as linhas [FALHA] acima.%s\n' "$NEGRITO" "$VERMELHO" "$RESET"
exit 1