#!/usr/bin/env bash
set -euo pipefail

MODO="${1:-full}"
BASE_URL="${BASE_URL:-http://localhost:8080}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@instituicao.edu.br}"
ADMIN_SENHA="${ADMIN_SENHA:-}"
ADMIN_SENHA_INICIAL="${ADMIN_SENHA_INICIAL:-Admin1234}"
ADMIN_SENHA_NOVA="${ADMIN_SENHA_NOVA:-AdminSeguro123}"
PROF_SENHA="${PROF_SENHA:-Senha1234}"
ALUNO_SENHA="${ALUNO_SENHA:-Senha1234}"

BODY=""
STATUS=""

die() {
  printf 'ERRO: %s\n' "$*" >&2
  exit 1
}

log() {
  printf '\n==> %s\n' "$*"
}

jstr() {
  python3 -c 'import json,sys; print(json.dumps(sys.argv[1], ensure_ascii=False))' "$1"
}

json_field() {
  local path="$1"
  local json="${2:-$BODY}"
  python3 -c '
import json, sys
value = json.loads(sys.stdin.read())
for part in sys.argv[1].split("."):
    if isinstance(value, dict):
        value = value.get(part)
    elif isinstance(value, list) and part.isdigit():
        index = int(part)
        value = value[index] if index < len(value) else None
    else:
        value = None
    if value is None:
        sys.exit(1)
if isinstance(value, bool):
    print("true" if value else "false")
elif isinstance(value, (dict, list)):
    print(json.dumps(value, ensure_ascii=False))
else:
    print(value)
' "$path" <<<"$json"
}

call() {
  local method="$1"
  local path="$2"
  local token="${3:-}"
  local data="${4:-}"
  local -a args=(-sS -X "$method" "$BASE_URL$path" -H 'Content-Type: application/json')
  if [[ -n "$token" ]]; then
    args+=(-H "Authorization: Bearer $token")
  fi
  if [[ -n "$data" ]]; then
    args+=(--data "$data")
  fi
  local out
  out=$(curl "${args[@]}" -w '\n%{http_code}') || die "falha de rede em $method $path"
  STATUS="${out##*$'\n'}"
  BODY="${out%$'\n'*}"
}

expect_ok() {
  local contexto="$1"
  if [[ ! "$STATUS" =~ ^2 ]]; then
    die "HTTP $STATUS em $contexto: $BODY"
  fi
}

expect_status() {
  local esperado="$1"
  local contexto="$2"
  if [[ "$STATUS" != "$esperado" ]]; then
    die "esperado HTTP $esperado em $contexto, veio $STATUS: $BODY"
  fi
}

token_de_login() {
  local email="$1"
  local senha="$2"
  call POST /auth/login "" "$(printf '{"email":%s,"senha":%s}' "$(jstr "$email")" "$(jstr "$senha")")"
  if [[ ! "$STATUS" =~ ^2 ]]; then
    printf 'ERRO: login falhou para %s (HTTP %s): %s\n' "$email" "$STATUS" "$BODY" >&2
    exit 1
  fi
  json_field accessToken
}

gerar_cpf() {
  python3 - <<'PY'
import random
while True:
    nums = [random.randint(0, 9) for _ in range(9)]
    if len(set(nums)) > 1:
        break

def digito(digits, peso):
    total = sum(n * (peso - i) for i, n in enumerate(digits)) % 11
    return 0 if total < 2 else 11 - total

d1 = digito(nums, 10)
d2 = digito(nums + [d1], 11)
print("".join(map(str, nums + [d1, d2])))
PY
}

assert_resultado() {
  local indice="$1"
  local esperado="$2"
  local atual
  atual=$(json_field "resultados.$indice.status") || die "resposta sem resultados.$indice.status: $BODY"
  if [[ "$atual" != "$esperado" ]]; then
    die "esperado $esperado em resultados.$indice, veio $atual: $BODY"
  fi
}

assert_tem_resultado() {
  local esperado="$1"
  python3 -c '
import json, sys
dados = json.load(sys.stdin)
sys.exit(0 if any(item.get("status") == sys.argv[1] for item in dados.get("resultados", [])) else 1)
' "$esperado" <<<"$BODY" || die "nenhum resultado com status $esperado: $BODY"
}

assert_presenca_ble() {
  local estudante_id="$1"
  python3 -c '
import json, sys
dados = json.load(sys.stdin)
alvo = sys.argv[1]
sys.exit(0 if any(
    item.get("estudante", {}).get("id") == alvo
    and item.get("origem") == "BLE"
    and item.get("situacao") == "PRESENTE"
    for item in dados
) else 1)
' "$estudante_id" <<<"$BODY" || die "presença BLE do estudante não encontrada: $BODY"
}

case "$MODO" in
  full|fixtures) ;;
  *)
    printf 'Uso: %s [full|fixtures]\n' "$0"
    printf '  full     : cria dados e valida o fluxo BLE por HTTP\n'
    printf '  fixtures : cria dados e deixa a chamada para o teste no app\n'
    exit 2
    ;;
esac

command -v curl >/dev/null || die "curl não encontrado"
command -v python3 >/dev/null || die "python3 não encontrado"

log "Aguardando API em $BASE_URL"
for _ in $(seq 1 30); do
  call GET /actuator/health
  if [[ "$STATUS" == "200" && "$(json_field status 2>/dev/null || printf '')" == "UP" ]]; then
    break
  fi
  sleep 2
done
if [[ "$STATUS" != "200" || "$(json_field status 2>/dev/null || printf '')" != "UP" ]]; then
  die "API não ficou saudável em $BASE_URL (último HTTP $STATUS): $BODY"
fi

log "Autenticando administrador"
ADMIN_TOKEN=""
SENHA_ADMIN_ATUAL=""
if [[ -n "$ADMIN_SENHA" ]]; then
  CANDIDATAS=("$ADMIN_SENHA")
else
  CANDIDATAS=("$ADMIN_SENHA_INICIAL" "TrocarNoPrimeiroLogin123")
fi
for candidata in "${CANDIDATAS[@]}"; do
  call POST /auth/login "" "$(printf '{"email":%s,"senha":%s}' "$(jstr "$ADMIN_EMAIL")" "$(jstr "$candidata")")"
  if [[ "$STATUS" =~ ^2 ]]; then
    ADMIN_TOKEN=$(json_field accessToken)
    SENHA_ADMIN_ATUAL="$candidata"
    break
  fi
done
[[ -n "$ADMIN_TOKEN" ]] || die "não foi possível logar como $ADMIN_EMAIL"

SENHA_TEMP=$(json_field senhaTemporaria "$BODY" 2>/dev/null || printf 'false')
if [[ "$SENHA_TEMP" == "true" ]]; then
  log "Trocando senha temporária do administrador"
  call PATCH /me/senha "$ADMIN_TOKEN" "$(printf '{"senhaAntiga":%s,"novaSenha":%s}' "$(jstr "$SENHA_ADMIN_ATUAL")" "$(jstr "$ADMIN_SENHA_NOVA")")"
  expect_ok "troca de senha do admin"
  ADMIN_TOKEN=$(token_de_login "$ADMIN_EMAIL" "$ADMIN_SENHA_NOVA") || die "login após troca de senha falhou"
fi

SUFFIX="$RANDOM$RANDOM"
HOJE=$(date +%F)
INI=$(date -d "$HOJE -1 day" +%F)
FIM=$(date -d "$HOJE +30 days" +%F)
case $(date +%u) in
  1) DIA=MONDAY ;;
  2) DIA=TUESDAY ;;
  3) DIA=WEDNESDAY ;;
  4) DIA=THURSDAY ;;
  5) DIA=FRIDAY ;;
  6) DIA=SATURDAY ;;
  7) DIA=SUNDAY ;;
esac

CURSO_CODIGO="CBLE$SUFFIX"
PROF_EMAIL="prof.ble.$SUFFIX@teste.edu.br"
ALUNO_EMAIL="aluno.ble.$SUFFIX@teste.edu.br"
TURMA_CODIGO="BLE${SUFFIX: -4}"
DISC_CODIGO="DISC-BLE-$SUFFIX"
PERIODO_NOME="BLE-$SUFFIX"
REGISTRO="PROF-$SUFFIX"
SALA="S-${SUFFIX: -5}"
CPF_PROF=$(gerar_cpf)
CPF_ALUNO=$(gerar_cpf)

log "Criando curso"
call POST /cursos "$ADMIN_TOKEN" "$(printf '{"codigo":%s,"nome":%s,"descricao":%s,"duracaoSemestres":8}' "$(jstr "$CURSO_CODIGO")" "$(jstr "Engenharia BLE $SUFFIX")" "$(jstr "Fixture E2E BLE")")"
expect_ok "POST /cursos"
CURSO_ID=$(json_field id)

log "Criando professor"
call POST /usuarios "$ADMIN_TOKEN" "$(printf '{"nome":%s,"email":%s,"senha":%s,"cpf":%s}' "$(jstr "Prof BLE $SUFFIX")" "$(jstr "$PROF_EMAIL")" "$(jstr "$PROF_SENHA")" "$(jstr "$CPF_PROF")")"
expect_ok "POST /usuarios (professor)"
PROF_USUARIO_ID=$(json_field id)
call POST /professores "$ADMIN_TOKEN" "$(printf '{"usuarioId":%s,"registro":%s,"departamento":%s,"titulacao":"MESTRE","dataContratacao":"2026-01-01"}' "$(jstr "$PROF_USUARIO_ID")" "$(jstr "$REGISTRO")" "$(jstr "Computacao")")"
expect_ok "POST /professores"
PROF_ID=$(json_field id)

log "Criando estudante"
call POST /usuarios "$ADMIN_TOKEN" "$(printf '{"nome":%s,"email":%s,"senha":%s,"cpf":%s}' "$(jstr "Ana BLE $SUFFIX")" "$(jstr "$ALUNO_EMAIL")" "$(jstr "$ALUNO_SENHA")" "$(jstr "$CPF_ALUNO")")"
expect_ok "POST /usuarios (aluno)"
ALUNO_USUARIO_ID=$(json_field id)
call POST /estudantes "$ADMIN_TOKEN" "$(printf '{"usuarioId":%s,"cursoId":%s,"dataIngresso":"2026-01-01"}' "$(jstr "$ALUNO_USUARIO_ID")" "$(jstr "$CURSO_ID")")"
expect_ok "POST /estudantes"
ALUNO_ID=$(json_field id)

log "Criando disciplina e período letivo"
call POST /disciplinas "$ADMIN_TOKEN" "$(printf '{"codigo":%s,"nome":%s,"ementa":%s,"cargaHoraria":40}' "$(jstr "$DISC_CODIGO")" "$(jstr "Presenca BLE $SUFFIX")" "$(jstr "Fixture E2E BLE")")"
expect_ok "POST /disciplinas"
DISC_ID=$(json_field id)
call POST /periodos-letivos "$ADMIN_TOKEN" "$(printf '{"nome":%s,"dataInicio":"%s","dataFim":"%s"}' "$(jstr "$PERIODO_NOME")" "$INI" "$FIM")"
expect_ok "POST /periodos-letivos"
PERIODO_ID=$(json_field id)
call POST "/periodos-letivos/$PERIODO_ID/iniciar" "$ADMIN_TOKEN"
expect_ok "POST /periodos-letivos/$PERIODO_ID/iniciar"

log "Criando turma, horário e matrícula"
call POST /turmas "$ADMIN_TOKEN" "$(printf '{"disciplinaId":%s,"periodoLetivoId":%s,"professorId":%s,"codigo":%s,"vagas":10}' "$(jstr "$DISC_ID")" "$(jstr "$PERIODO_ID")" "$(jstr "$PROF_ID")" "$(jstr "$TURMA_CODIGO")")"
expect_ok "POST /turmas"
TURMA_ID=$(json_field id)
call POST "/turmas/$TURMA_ID/horarios" "$ADMIN_TOKEN" "$(printf '{"diaSemana":"%s","horaInicio":"18:00:00","horaFim":"18:40:00","sala":%s}' "$DIA" "$(jstr "$SALA")")"
expect_ok "POST /turmas/$TURMA_ID/horarios"
call POST /matriculas "$ADMIN_TOKEN" "$(printf '{"estudanteId":%s,"turmaId":%s,"extracurricular":true}' "$(jstr "$ALUNO_ID")" "$(jstr "$TURMA_ID")")"
expect_ok "POST /matriculas"
MATRICULA_ID=$(json_field id)
call POST "/turmas/$TURMA_ID/iniciar" "$ADMIN_TOKEN"
expect_ok "POST /turmas/$TURMA_ID/iniciar"

log "Criando aula de hoje"
call POST /aulas "$ADMIN_TOKEN" "$(printf '{"turmaId":%s,"tipo":"EXTRA","data":"%s","horaInicio":"18:00:00","horaFim":"18:40:00","sala":%s}' "$(jstr "$TURMA_ID")" "$HOJE" "$(jstr "$SALA")")"
expect_ok "POST /aulas"
AULA_ID=$(json_field id)

printf '\nCredenciais para o app:\n'
printf '  Professor: %s / %s\n' "$PROF_EMAIL" "$PROF_SENHA"
printf '  Aluno:     %s / %s\n' "$ALUNO_EMAIL" "$ALUNO_SENHA"
printf '  aulaId:    %s\n' "$AULA_ID"
printf '  turmaId:   %s\n' "$TURMA_ID"

if [[ "$MODO" == "fixtures" ]]; then
  printf '\nFixtures prontas. Abra a chamada no app do professor e transmita no app do aluno.\n'
  exit 0
fi

log "Fazendo login do professor e do aluno"
PROF_TOKEN=$(token_de_login "$PROF_EMAIL" "$PROF_SENHA") || die "login do professor falhou"
ALUNO_TOKEN=$(token_de_login "$ALUNO_EMAIL" "$ALUNO_SENHA") || die "login do aluno falhou"

log "Emitindo identificador BLE"
call POST /me/token-ble "$ALUNO_TOKEN"
expect_ok "POST /me/token-ble"
IDENTIFICADOR=$(json_field identificador)

log "Abrindo chamada"
call POST "/aulas/$AULA_ID/abrir-chamada" "$PROF_TOKEN" '{"duracaoMinutos":10}'
expect_ok "POST /aulas/$AULA_ID/abrir-chamada"

log "Detectando presença via BLE"
call POST "/aulas/$AULA_ID/detectar-presenca" "$PROF_TOKEN" "$(printf '{"aulaId":%s,"alunosDetectados":[{"identificador":%s,"rssi":-60}]}' "$(jstr "$AULA_ID")" "$(jstr "$IDENTIFICADOR")")"
expect_ok "POST /aulas/$AULA_ID/detectar-presenca"
assert_resultado 0 REGISTRADA
printf 'Registrada: %s\n' "$BODY"

log "Validando presença consultada por aula"
call GET "/aulas/$AULA_ID/presencas" "$PROF_TOKEN"
expect_ok "GET /aulas/$AULA_ID/presencas"
assert_presenca_ble "$ALUNO_ID"

log "Validando replay do identificador"
call POST "/aulas/$AULA_ID/detectar-presenca" "$PROF_TOKEN" "$(printf '{"aulaId":%s,"alunosDetectados":[{"identificador":%s,"rssi":-60}]}' "$(jstr "$AULA_ID")" "$(jstr "$IDENTIFICADOR")")"
expect_ok "replay"
assert_resultado 0 TOKEN_JA_USADO
printf 'Replay: %s\n' "$BODY"

log "Validando identificador desconhecido"
DESCONHECIDO=$(python3 -c 'import uuid; print(uuid.uuid4())')
call POST "/aulas/$AULA_ID/detectar-presenca" "$PROF_TOKEN" "$(printf '{"aulaId":%s,"alunosDetectados":[{"identificador":%s,"rssi":-60}]}' "$(jstr "$AULA_ID")" "$(jstr "$DESCONHECIDO")")"
expect_ok "identificador desconhecido"
assert_resultado 0 TOKEN_INVALIDO
printf 'Desconhecido: %s\n' "$BODY"

log "Validando identificador repetido no lote"
call POST /me/token-ble "$ALUNO_TOKEN"
expect_ok "POST /me/token-ble (segundo)"
IDENTIFICADOR2=$(json_field identificador)
call POST "/aulas/$AULA_ID/detectar-presenca" "$PROF_TOKEN" "$(printf '{"aulaId":%s,"alunosDetectados":[{"identificador":%s,"rssi":-60},{"identificador":%s,"rssi":-55}]}' "$(jstr "$AULA_ID")" "$(jstr "$IDENTIFICADOR2")" "$(jstr "$IDENTIFICADOR2")")"
expect_ok "identificador repetido no lote"
assert_tem_resultado DUPLICADA
assert_tem_resultado IDENTIFICADOR_REPETIDO
printf 'Repetido no lote: %s\n' "$BODY"

log "Validando divergência entre aula da URL e do corpo"
OUTRA_AULA=$(python3 -c 'import uuid; print(uuid.uuid4())')
call POST "/aulas/$AULA_ID/detectar-presenca" "$PROF_TOKEN" "$(printf '{"aulaId":%s,"alunosDetectados":[{"identificador":%s,"rssi":-60}]}' "$(jstr "$OUTRA_AULA")" "$(jstr "$DESCONHECIDO")")"
expect_status 422 "divergência de aula"
printf 'Divergência: %s\n' "$BODY"

printf '\nSUCESSO: fluxo BLE validado por HTTP.\n'
printf 'Para testar no app, use as credenciais impressas acima e a aulaId %s.\n' "$AULA_ID"
printf 'A chamada está aberta por 10 minutos; abra o app do aluno e toque em "Transmitir presença BLE".\n'
