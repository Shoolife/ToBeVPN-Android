#!/usr/bin/env bash
# The New Year greetings for our own (app/src/friends: their photos, names and
# Telegram IDs) are private: the public repository holds them only encrypted,
# in secrets/friends.tar.gz.gpg (AES-256, the passphrase in FRIENDS_PASSPHRASE;
# locally in local.properties as friends.passphrase, in CI a secret).
#   scripts/friends.sh pack     app/src/friends -> the archive
#   scripts/friends.sh unpack   the archive -> app/src/friends
set -euo pipefail
cd "$(dirname "$0")/.."
ARCHIVE=secrets/friends.tar.gz.gpg
pass="${FRIENDS_PASSPHRASE:-}"
if [ -z "$pass" ] && [ -f local.properties ]; then
  pass=$(sed -n 's/^friends\.passphrase=//p' local.properties | head -1)
fi
if [ -z "$pass" ]; then
  echo "FRIENDS_PASSPHRASE is not set (nor friends.passphrase in local.properties)" >&2
  exit 1
fi
home=$(mktemp -d)
trap 'rm -rf "$home"' EXIT
gpg_() { gpg --homedir "$home" --batch --yes --pinentry-mode loopback --passphrase-fd 3 "$@" 3<<<"$pass"; }
case "${1:-}" in
  pack)
    mkdir -p secrets
    tar -C app/src -czf - friends | gpg_ --symmetric --cipher-algo AES256 -o "$ARCHIVE"
    echo "Packed into $ARCHIVE"
    ;;
  unpack)
    rm -rf app/src/friends
    gpg_ --decrypt "$ARCHIVE" | tar -C app/src -xzf -
    echo "Unpacked into app/src/friends"
    ;;
  *)
    echo "usage: $0 pack|unpack" >&2
    exit 2
    ;;
esac
