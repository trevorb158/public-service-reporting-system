#!/usr/bin/env bash
# Back up the local database and its evidence files while the application is stopped.
set -euo pipefail
umask 077
if [[ $# -ne 1 ]]; then
  echo "Usage: bash backend/backup-local.sh /private/backup/directory" >&2
  exit 2
fi
command -v mysqldump >/dev/null || { echo "mysqldump is required." >&2; exit 1; }
destination=$(realpath -m "$1")
repository=$(cd "$(dirname "$0")/.." && pwd)
case "$destination/" in "$repository/"*) echo "Choose a backup directory outside the repository." >&2; exit 1;; esac
photos=$(realpath -m "${PSR_PHOTO_STORAGE_DIR:-$HOME/.local/share/public-service-reporting-system/photos}")
announcements=$(realpath -m "${PSR_ANNOUNCEMENT_STORAGE_DIR:-$HOME/.local/share/public-service-reporting-system/announcements}")
for storage in "$photos" "$announcements"; do
  case "$destination/" in "$storage/"*) echo "Backup destination must be outside photo storage." >&2; exit 1;; esac
done
mkdir -p "$destination"
stamp=$(date -u +%Y%m%dT%H%M%SZ)
temporary=$(mktemp -d "$destination/.backup-XXXXXX")
trap 'rm -rf -- "$temporary"' EXIT
echo "Exporting database using MySQL login path psr-backup."
mysqldump --login-path=psr-backup --single-transaction --routines --triggers --no-tablespaces public_service_reporting > "$temporary/database.sql"
for kind in photos announcements; do
  if [[ "$kind" == photos ]]; then storage=$photos; else storage=$announcements; fi
  if [[ -d "$storage" ]]; then
    tar -C "$storage" -czf "$temporary/$kind.tar.gz" .
    echo "$kind: included" >> "$temporary/manifest.txt"
  else
    echo "$kind: directory absent" >> "$temporary/manifest.txt"
  fi
done
(cd "$temporary"; sha256sum -- database.sql manifest.txt *.tar.gz 2>/dev/null > SHA256SUMS) || {
  # A missing archive glob is expected when neither storage directory exists.
  (cd "$temporary"; find . -maxdepth 1 -type f ! -name SHA256SUMS -printf '%f\n' | sort | xargs -r sha256sum > SHA256SUMS)
}
final="$destination/psr-$stamp-${temporary##*-}"
mv -T -- "$temporary" "$final"
trap - EXIT
echo "Backup created at $final"
