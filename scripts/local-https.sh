#!/usr/bin/env bash
# Local development HTTPS. Keep all private keys outside the repository.
set -euo pipefail
umask 077
repo=$(cd "$(dirname "$0")/.." && pwd)
dir="${PSR_HTTPS_DIR:-$HOME/.local/share/psr-local-https}"
usage() {
  echo "Usage: bash scripts/local-https.sh setup <PC-LAN-IPv4> | serve" >&2
  exit 2
}
command -v openssl >/dev/null || { echo "OpenSSL is required." >&2; exit 1; }
case "${1:-}" in
  setup)
    [[ $# == 2 ]] || usage
    ip=$2
    [[ "$ip" =~ ^([0-9]{1,3}\.){3}[0-9]{1,3}$ ]] || { echo "Enter a valid IPv4 address." >&2; exit 2; }
    IFS=. read -r a b c d <<< "$ip"
    for part in "$a" "$b" "$c" "$d"; do
      (( 10#$part <= 255 )) || { echo "Invalid IPv4 address." >&2; exit 2; }
    done
    mkdir -p "$dir"
    chmod 700 "$dir"
    if [[ ! -e "$dir/ca.key" && ! -e "$dir/ca.crt" ]]; then
      openssl req -x509 -newkey rsa:3072 -nodes -sha256 -days 365 \
        -keyout "$dir/ca.key" -out "$dir/ca.crt" \
        -subj "/CN=PSR Local Development CA" \
        -addext "basicConstraints=critical,CA:TRUE" \
        -addext "keyUsage=critical,keyCertSign,cRLSign"
    elif [[ ! -f "$dir/ca.key" || ! -f "$dir/ca.crt" ]]; then
      echo "Incomplete CA files in $dir. Preserve them and choose a new PSR_HTTPS_DIR." >&2
      exit 1
    fi
    temp=$(mktemp -d "$dir/.setup-XXXXXX")
    trap 'rm -rf -- "$temp"' EXIT
    openssl req -new -newkey rsa:2048 -nodes -sha256 \
      -keyout "$temp/server.key" -out "$temp/server.csr" -subj "/CN=PSR Local Frontend"
    cat > "$temp/extensions.cnf" <<EXT
basicConstraints=critical,CA:FALSE
keyUsage=critical,digitalSignature,keyEncipherment
extendedKeyUsage=serverAuth
subjectAltName=DNS:localhost,IP:127.0.0.1,IP:$ip
EXT
    openssl x509 -req -in "$temp/server.csr" -CA "$dir/ca.crt" -CAkey "$dir/ca.key" \
      -CAcreateserial -days 90 -sha256 -extfile "$temp/extensions.cnf" -out "$temp/server.crt"
    openssl x509 -in "$dir/ca.crt" -outform DER -out "$temp/psr-local-ca.cer"
    mv "$temp/server.key" "$dir/server.key"
    mv "$temp/server.crt" "$dir/server.crt"
    mv "$temp/psr-local-ca.cer" "$dir/psr-local-ca.cer"
    echo "HTTPS certificate created for $ip."
    echo "Install only this public CA certificate on your phone: $dir/psr-local-ca.cer"
    echo "Keep ca.key and server.key private."
    ;;
  serve)
    [[ $# == 1 ]] || usage
    [[ -f "$dir/server.key" && -f "$dir/server.crt" ]] || { echo "Run setup first." >&2; exit 1; }
    cd "$repo/frontend"
    exec npm start -- --host 0.0.0.0 --ssl --ssl-cert "$dir/server.crt" --ssl-key "$dir/server.key"
    ;;
  *) usage ;;
esac
