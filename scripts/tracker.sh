#!/usr/bin/env bash
set -uo pipefail

# Interactive companion to demo.sh - register devices, submit signed locations,
# and read them back. Private keys made at registration are kept under
# scripts/.tracker so a device can keep submitting later (signing needs its key).
#
# Run with no args for a menu, or use subcommands (see help). Needs curl, openssl, jq.

API="${TRACKER_API:-http://localhost:8080/api/v1}"
STORE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/.tracker"
mkdir -p "$STORE"

for tool in curl openssl jq; do
  command -v "$tool" >/dev/null || { echo "missing $tool" >&2; exit 1; }
done

# request helper: sets BODY and STATUS (call directly, not in a subshell)
request() {
  local method="$1" path="$2"; shift 2
  local out
  out=$(curl -sS -X "$method" "$API$path" -w $'\n%{http_code}' "$@") || {
    echo "request failed - is the API running at $API?" >&2; STATUS=000; BODY=""; return 1
  }
  STATUS="${out##*$'\n'}"
  BODY="${out%$'\n'*}"
}

pretty() { jq . 2>/dev/null <<<"$1" || echo "$1"; }

fail() {
  local msg
  msg=$(jq -r '.message // empty' <<<"$1" 2>/dev/null)
  echo "  ${msg:-$1} (http $STATUS)" >&2
}

keyfile() { echo "$STORE/$1.key"; }

sign() {
  local id="$1" lat="$2" lon="$3" ts="$4" key
  key=$(keyfile "$id")
  [[ -f "$key" ]] || { echo "no key stored for $id - register it here first" >&2; return 1; }
  # signed string fixes coordinates to 8 decimals, whatever the body says
  printf '%s|%.8f|%.8f|%s' "$id" "$lat" "$lon" "$ts" \
    | openssl dgst -sha256 -sign "$key" | base64 | tr -d '\n'
}

register() {
  local name="$1" type="$2" uid="$3" key pub id
  key=$(mktemp)
  openssl ecparam -name prime256v1 -genkey -noout -out "$key" 2>/dev/null
  pub=$(openssl ec -in "$key" -pubout -outform DER 2>/dev/null | base64 | tr -d '\n')

  request POST /devices -H 'Content-Type: application/json' \
    -d "$(jq -n --arg n "$name" --arg t "$type" --arg u "$uid" --arg k "$pub" \
          '{name:$n,type:$t,uniqueIdentifier:$u,publicKey:$k}')"

  if [[ "$STATUS" == 201 ]]; then
    id=$(jq -r .id <<<"$BODY")
    mv "$key" "$(keyfile "$id")"
    jq -n --arg id "$id" --arg n "$name" --arg t "$type" '{id:$id,name:$n,type:$t}' >"$STORE/$id.json"
    echo "registered $id"
    pretty "$BODY"
  else
    rm -f "$key"; echo "registration failed" >&2; fail "$BODY"; return 1
  fi
}

submit() {
  local id="$1" lat="$2" lon="$3" ts="$4" sig
  sig=$(sign "$id" "$lat" "$lon" "$ts") || return 1
  request POST "/devices/$id/locations" \
    -H 'Content-Type: application/json' -H "X-Signature: $sig" \
    -d "$(jq -n --argjson lat "$lat" --argjson lon "$lon" --arg ts "$ts" \
          '{latitude:$lat,longitude:$lon,timestamp:$ts}')"
  if [[ "$STATUS" == 202 ]]; then
    echo "accepted $lat,$lon @ $ts"
  else
    echo "submit rejected" >&2; fail "$BODY"; return 1
  fi
}

read_show() { # GET a path and pretty-print it, or report the error
  request "$@" || return 1
  [[ "$STATUS" == 200 ]] && { pretty "$BODY"; return 0; }
  fail "$BODY"; return 1
}
get_device() { read_show GET "/devices/$1"; }
current()    { read_show GET "/devices/$1/locations/current"; }
history()    { read_show GET "/devices/$1/locations"; }

list() {
  request GET /devices || return 1
  [[ "$STATUS" == 200 ]] || { fail "$BODY"; return 1; }
  jq -r 'if length==0 then "no devices registered"
         else .[] | "\(.id)  \(.name)  [\(.type)]  \(.uniqueIdentifier)" end' <<<"$BODY"
}

# submit `count` points wandering from a start, `delay`s apart
simulate() {
  local id="$1" lat="$2" lon="$3" count="${4:-5}" delay="${5:-1}" i ts
  for ((i=1; i<=count; i++)); do
    ts=$(date -u +"%Y-%m-%dT%H:%M:%SZ")
    submit "$id" "$lat" "$lon" "$ts" || return 1
    lat=$(awk -v v="$lat" 'BEGIN{srand();printf "%.6f", v+(rand()-0.5)*0.001}')
    lon=$(awk -v v="$lon" 'BEGIN{srand();printf "%.6f", v+(rand()-0.5)*0.001}')
    ((i < count)) && sleep "$delay"
  done
}

# --- interactive menu ---

ask() { # ask <var> <prompt> [default]
  local in
  read -r -p "$2${3:+ [$3]}: " in
  printf -v "$1" '%s' "${in:-${3:-}}"
}

# choose a locally-known device, sets PICK
pick() {
  local -a ids=() f; local n=0 id
  for f in "$STORE"/*.json; do
    [[ -e "$f" ]] || continue
    id=$(jq -r .id "$f"); ids+=("$id"); ((n++))
    printf "  %d) %s  [%s]  %s\n" "$n" "$(jq -r .name "$f")" "$(jq -r .type "$f")" "$id"
  done
  (( n )) || { echo "no local devices yet - register one first"; return 1; }
  local c; ask c "device number"
  [[ "$c" =~ ^[0-9]+$ ]] && (( c>=1 && c<=n )) || { echo "invalid choice"; return 1; }
  PICK="${ids[c-1]}"
}

menu() {
  echo "GPS Tracker playground ($API)"
  while true; do
    cat <<EOF

  1) register a device
  2) list devices
  3) device details
  4) submit a location
  5) current location
  6) location history
  7) simulate a moving track
  q) quit
EOF
    local c; ask c "choice"
    echo
    case "$c" in
      1) local name type uid
         ask name "device name" "my tracker"
         ask type "type (MOBILE/COMPUTER/TRACKER/OTHER)" "TRACKER"
         ask uid  "unique identifier" "dev-$(date +%s)"
         register "$name" "$type" "$uid" ;;
      2) list ;;
      3) pick && get_device "$PICK" ;;
      4) if pick; then
           local lat lon ts
           ask lat "latitude" "52.193633"
           ask lon "longitude" "20.929910"
           ask ts  "timestamp" "$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
           submit "$PICK" "$lat" "$lon" "$ts"
         fi ;;
      5) pick && current "$PICK" ;;
      6) pick && history "$PICK" ;;
      7) if pick; then
           local lat lon count delay
           ask lat "start latitude" "52.193633"
           ask lon "start longitude" "20.929910"
           ask count "points" "5"
           ask delay "seconds between points" "1"
           simulate "$PICK" "$lat" "$lon" "$count" "$delay"
         fi ;;
      q|Q|"") echo "bye"; break ;;
      *) echo "unknown choice: $c" ;;
    esac
  done
}

usage() {
  cat <<EOF
usage: tracker.sh [command]

  (no args)                              interactive menu
  register <name> <type> <uid>
  list
  get <deviceId>
  submit <deviceId> <lat> <lon> [timestamp]
  current <deviceId>
  history <deviceId>
  simulate <deviceId> <lat> <lon> [count] [delaySeconds]

TRACKER_API overrides the target (default $API).
EOF
}

case "${1:-}" in
  "")       menu ;;
  register) register "$2" "$3" "$4" ;;
  list)     list ;;
  get)      get_device "$2" ;;
  submit)   submit "$2" "$3" "$4" "${5:-$(date -u +"%Y-%m-%dT%H:%M:%SZ")}" ;;
  current)  current "$2" ;;
  history)  history "$2" ;;
  simulate) simulate "$2" "$3" "$4" "${5:-5}" "${6:-1}" ;;
  help|-h|--help) usage ;;
  *) echo "unknown command: $1" >&2; usage; exit 1 ;;
esac
