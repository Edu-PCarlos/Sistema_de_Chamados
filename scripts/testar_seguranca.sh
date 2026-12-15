#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@chamados.local}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-password}"
RESPONSE=""

fail() {
    printf 'FAIL: %s\n' "$1" >&2
    exit 1
}

request() {
    local expected_status="$1"
    shift

    local response_file actual_status
    response_file="$(mktemp)"
    if ! actual_status="$(curl --silent --show-error --output "$response_file" --write-out '%{http_code}' "$@")"; then
        rm -f "$response_file"
        fail "curl falhou para: $*"
    fi
    RESPONSE="$(cat "$response_file")"
    rm -f "$response_file"

    if [[ "$actual_status" != "$expected_status" ]]; then
        printf 'Resposta recebida: %s\n%s\n' "$actual_status" "$RESPONSE" >&2
        fail "esperado HTTP $expected_status"
    fi

    if [[ -n "$RESPONSE" ]] && jq -e '[.. | objects | has("senha")] | any' <<<"$RESPONSE" >/dev/null 2>&1; then
        fail "uma resposta incluiu a propriedade senha"
    fi
}

assert_error_json() {
    local expected_status="$1"
    local expected_path="$2"
    jq -e --argjson status "$expected_status" --arg path "$expected_path" \
        '.status == $status and (.timestamp | type == "string") and (.mensagem | type == "string") and .caminho == $path' \
        <<<"$RESPONSE" >/dev/null || fail "JSON de erro inválido em $expected_path"
}

login() {
    local email="$1"
    local password="$2"
    local body
    body="$(jq -nc --arg email "$email" --arg senha "$password" '{email: $email, senha: $senha}')"
    request 200 -X POST "$BASE_URL/auth/login" -H 'Content-Type: application/json' -d "$body"
    jq -er '.token' <<<"$RESPONSE"
}

base64url() {
    openssl base64 -A | tr '+/' '-_' | tr -d '='
}

create_expired_token() {
    local secret="$1"
    local email="$2"
    local key_length now issued_at expires_at algorithm digest header payload signing_input signature

    key_length="${#secret}"
    if (( key_length < 32 )); then
        fail "JWT_SECRET do container tem menos de 256 bits"
    elif (( key_length >= 64 )); then
        algorithm="HS512"
        digest="sha512"
    elif (( key_length >= 48 )); then
        algorithm="HS384"
        digest="sha384"
    else
        algorithm="HS256"
        digest="sha256"
    fi

    now="$(date +%s)"
    issued_at="$((now - 7200))"
    expires_at="$((now - 3600))"
    header="$(printf '{\"alg\":\"%s\",\"typ\":\"JWT\"}' "$algorithm" | base64url)"
    payload="$(jq -nc --arg sub "$email" --argjson iat "$issued_at" --argjson exp "$expires_at" \
        '{sub: $sub, perfil: "ADMIN", iat: $iat, exp: $exp}' | base64url)"
    signing_input="$header.$payload"
    signature="$(printf '%s' "$signing_input" | openssl dgst "-$digest" -hmac "$secret" -binary | base64url)"
    printf '%s.%s' "$signing_input" "$signature"
}

for tool in curl jq openssl docker; do
    command -v "$tool" >/dev/null 2>&1 || fail "dependência ausente: $tool"
done

if ! curl --silent --show-error --output /dev/null "$BASE_URL/auth/login"; then
    fail "API indisponível em $BASE_URL; inicie-a com docker compose up -d"
fi

admin_token="$(login "$ADMIN_EMAIL" "$ADMIN_PASSWORD")"

printf '[1/10] Sem token, adulterado e expirado retornam 401 JSON...\n'
request 401 "$BASE_URL/usuarios/me"
assert_error_json 401 /usuarios/me

tampered_token="${admin_token%?}A"
if [[ "$tampered_token" == "$admin_token" ]]; then
    tampered_token="${admin_token%?}B"
fi
request 401 -H "Authorization: Bearer $tampered_token" "$BASE_URL/usuarios/me"
assert_error_json 401 /usuarios/me

jwt_secret="$(docker compose exec -T api printenv JWT_SECRET | tr -d '\r\n')"
expired_token="$(create_expired_token "$jwt_secret" "$ADMIN_EMAIL")"
request 401 -H "Authorization: Bearer $expired_token" "$BASE_URL/usuarios/me"
assert_error_json 401 /usuarios/me

printf '[2/10] Registro público, login e token...\n'
tag="$(date +%s)-$$-${RANDOM}"
requester_a_email="solicitante.a.$tag@example.edu.br"
requester_b_email="solicitante.b.$tag@example.edu.br"
requester_password="senha-segura-$tag"
register_body="$(jq -nc --arg nome 'Solicitante A' --arg email "$requester_a_email" \
    --arg matricula "SA${RANDOM}${RANDOM}" --arg senha "$requester_password" \
    '{nome: $nome, email: $email, matricula: $matricula, senha: $senha, tipo: "ADMIN", setorId: 999999}')"
request 201 -X POST "$BASE_URL/auth/registrar" -H 'Content-Type: application/json' -d "$register_body"
requester_a_id="$(jq -er '.id' <<<"$RESPONSE")"
jq -e '.tipo == "SOLICITANTE" and .setorId == null' <<<"$RESPONSE" >/dev/null \
    || fail "registro público não forçou perfil SOLICITANTE"

register_body="$(jq -nc --arg nome 'Solicitante B' --arg email "$requester_b_email" \
    --arg matricula "SB${RANDOM}${RANDOM}" --arg senha "$requester_password" \
    '{nome: $nome, email: $email, matricula: $matricula, senha: $senha}')"
request 201 -X POST "$BASE_URL/auth/registrar" -H 'Content-Type: application/json' -d "$register_body"
requester_b_id="$(jq -er '.id' <<<"$RESPONSE")"
requester_a_token="$(login "$requester_a_email" "$requester_password")"
requester_b_token="$(login "$requester_b_email" "$requester_password")"

printf '[3/10] SOLICITANTE não pode criar setor...\n'
request 403 -X POST "$BASE_URL/setores" -H "Authorization: Bearer $requester_a_token" \
    -H 'Content-Type: application/json' -d '{"nome":"Negado pelo teste","sigla":"NEG"}'
assert_error_json 403 /setores

printf '[4/10] Preparar chamados de solicitantes diferentes e validar dono...\n'
admin_body="$(jq -nc --arg email "$ADMIN_EMAIL" --arg senha "$ADMIN_PASSWORD" '{email: $email, senha: $senha}')"
request 200 -X POST "$BASE_URL/auth/login" -H 'Content-Type: application/json' -d "$admin_body"
admin_token="$(jq -er '.token' <<<"$RESPONSE")"

sectors_body=""
request 200 "$BASE_URL/setores?page=0&size=50" -H "Authorization: Bearer $admin_token"
cotic_id="$(jq -er '[.content[] | select(.sigla == "COTIC")][0].id' <<<"$RESPONSE")"
manut_id="$(jq -er '[.content[] | select(.sigla == "MANUT")][0].id' <<<"$RESPONSE")"
request 200 "$BASE_URL/categorias?setorId=$cotic_id&page=0&size=50" -H "Authorization: Bearer $admin_token"
cotic_category_id="$(jq -er '.content[0].id' <<<"$RESPONSE")"
request 200 "$BASE_URL/categorias?setorId=$manut_id&page=0&size=50" -H "Authorization: Bearer $admin_token"
manut_category_id="$(jq -er '.content[0].id' <<<"$RESPONSE")"

ticket_body="$(jq -nc --arg categoria "$manut_category_id" --arg title "Chamado de B $tag" \
    '{titulo: $title, descricao: "Ticket do segundo solicitante", local: "Sala B", categoriaId: ($categoria | tonumber)}')"
request 201 -X POST "$BASE_URL/chamados" -H "Authorization: Bearer $requester_b_token" \
    -H 'Content-Type: application/json' -d "$ticket_body"
ticket_b_id="$(jq -er '.id' <<<"$RESPONSE")"
request 403 "$BASE_URL/chamados/$ticket_b_id" -H "Authorization: Bearer $requester_a_token"
assert_error_json 403 "/chamados/$ticket_b_id"

printf '[5/10] SOLICITANTE abre e lista somente os próprios chamados...\n'
ticket_body="$(jq -nc --arg categoria "$cotic_category_id" --arg title "Chamado de A $tag" \
    '{titulo: $title, descricao: "Ticket do primeiro solicitante", local: "Sala A", categoriaId: ($categoria | tonumber)}')"
request 201 -X POST "$BASE_URL/chamados" -H "Authorization: Bearer $requester_a_token" \
    -H 'Content-Type: application/json' -d "$ticket_body"
ticket_a_id="$(jq -er '.id' <<<"$RESPONSE")"
request 200 "$BASE_URL/chamados?solicitanteId=$requester_b_id&page=0&size=50&sort=id,desc" \
    -H "Authorization: Bearer $requester_a_token"
jq -e --argjson own "$ticket_a_id" --argjson other "$ticket_b_id" \
    '([.content[].id] | index($own) != null) and ([.content[].id] | index($other) == null)' \
    <<<"$RESPONSE" >/dev/null || fail "a listagem do solicitante não foi limitada ao próprio id"

printf '[6/10] Técnicos não cruzam setores; o técnico correto assume...\n'
create_technician() {
    local name="$1" email="$2" sector_id="$3" suffix="$4" password matricula body
    password="senha-tecnico-$suffix-$tag"
    matricula="T${suffix^^}${RANDOM}"
    body="$(jq -nc --arg nome "$name" --arg email "$email" --arg matricula "$matricula" \
        --arg senha "$password" --arg setor "$sector_id" \
        '{nome: $nome, email: $email, matricula: $matricula, senha: $senha, setorId: ($setor | tonumber)}')"
    request 201 -X POST "$BASE_URL/usuarios" -H "Authorization: Bearer $admin_token" \
        -H 'Content-Type: application/json' -d "$body"
    CREATED_TECH_ID="$(jq -er '.id' <<<"$RESPONSE")"
    CREATED_TECH_PASSWORD="$password"
}

carla_email="carla.$tag@example.edu.br"
diego_email="diego.$tag@example.edu.br"
other_email="outro.$tag@example.edu.br"
create_technician "Tecnico COTIC Teste" "$carla_email" "$cotic_id" carla
carla_id="$CREATED_TECH_ID"
carla_password="$CREATED_TECH_PASSWORD"
create_technician "Tecnico MANUT Teste" "$diego_email" "$manut_id" diego
diego_id="$CREATED_TECH_ID"
diego_password="$CREATED_TECH_PASSWORD"
create_technician "Tecnico COTIC Outro" "$other_email" "$cotic_id" outro
other_cotic_id="$CREATED_TECH_ID"
other_password="$CREATED_TECH_PASSWORD"
carla_token="$(login "$carla_email" "$carla_password")"
diego_token="$(login "$diego_email" "$diego_password")"
other_cotic_token="$(login "$other_email" "$other_password")"

printf '[7/10] Outro técnico não resolve; técnico atribuído resolve...\n'
request 403 -X PATCH "$BASE_URL/chamados/$ticket_a_id/assumir" \
    -H "Authorization: Bearer $diego_token"
assert_error_json 403 "/chamados/$ticket_a_id/assumir"
request 403 -X PATCH "$BASE_URL/chamados/$ticket_a_id/resolver" \
    -H "Authorization: Bearer $other_cotic_token" -H 'Content-Type: application/json' \
    -d '{"solucao":"Tentativa por técnico não atribuído"}'
assert_error_json 403 "/chamados/$ticket_a_id/resolver"
request 200 -X PATCH "$BASE_URL/chamados/$ticket_a_id/assumir" \
    -H "Authorization: Bearer $carla_token"
jq -e '.status == "EM_ATENDIMENTO"' <<<"$RESPONSE" >/dev/null || fail "técnico correto não assumiu o chamado"

printf '[8/10] Interação alheia 403, dono 201, chamado resolvido 409...\n'
request 403 -X POST "$BASE_URL/chamados/$ticket_a_id/interacoes" \
    -H "Authorization: Bearer $requester_b_token" -H 'Content-Type: application/json' \
    -d '{"texto":"Interação alheia"}'
assert_error_json 403 "/chamados/$ticket_a_id/interacoes"
request 201 -X POST "$BASE_URL/chamados/$ticket_a_id/interacoes" \
    -H "Authorization: Bearer $requester_a_token" -H 'Content-Type: application/json' \
    -d '{"texto":"Interação do dono"}'
request 200 -X PATCH "$BASE_URL/chamados/$ticket_a_id/resolver" \
    -H "Authorization: Bearer $carla_token" -H 'Content-Type: application/json' \
    -d '{"solucao":"Solução aplicada pelo técnico atribuído"}'
jq -e '.status == "RESOLVIDO"' <<<"$RESPONSE" >/dev/null || fail "técnico atribuído não resolveu o chamado"
request 409 -X POST "$BASE_URL/chamados/$ticket_a_id/interacoes" \
    -H "Authorization: Bearer $requester_a_token" -H 'Content-Type: application/json' \
    -d '{"texto":"Interação após resolução"}'
assert_error_json 409 "/chamados/$ticket_a_id/interacoes"

printf '[9/10] ADMIN lista todos e desativa técnico...\n'
request 200 "$BASE_URL/chamados?page=0&size=50&sort=id,desc" -H "Authorization: Bearer $admin_token"
jq -e --argjson first "$ticket_a_id" --argjson second "$ticket_b_id" \
    '([.content[].id] | index($first) != null) and ([.content[].id] | index($second) != null)' \
    <<<"$RESPONSE" >/dev/null || fail "ADMIN não encontrou chamados dos dois solicitantes"

request 200 -X PATCH "$BASE_URL/usuarios/$carla_id/desativar" \
    -H "Authorization: Bearer $admin_token"
jq -e '.ativo == false' <<<"$RESPONSE" >/dev/null || fail "técnico não foi desativado"
request 401 -H "Authorization: Bearer $carla_token" "$BASE_URL/usuarios/me"
assert_error_json 401 /usuarios/me
request 401 -X POST "$BASE_URL/auth/login" -H 'Content-Type: application/json' \
    -d "$(jq -nc --arg email "$carla_email" --arg senha "$carla_password" '{email: $email, senha: $senha}')"
assert_error_json 401 /auth/login
request 200 "$BASE_URL/chamados/$ticket_a_id" -H "Authorization: Bearer $admin_token"
jq -e '.status == "RESOLVIDO" and .tecnicoNome == "Tecnico COTIC Teste"' <<<"$RESPONSE" >/dev/null \
    || fail "chamado resolvido deixou de preservar o técnico atribuído"

printf '[10/10] Todas as respostas verificadas não contêm senha...\n'
printf 'PASS: segurança JWT, matriz de autorização, escopo de dono/setor e ausência de senha.\n'
printf 'Registros e chamados de teste foram criados com tag %s e permanecem no banco.\n' "$tag"