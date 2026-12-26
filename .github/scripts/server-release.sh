#!/usr/bin/env bash
# Mobile latest-build is never touched by this script.
set -euo pipefail
fail(){ echo "FAIL: $1" >&2; exit 1; }
valid_sha(){ [[ "$1" =~ ^[0-9a-f]{40}$ ]]; }
manifest(){ unzip -p "$1" META-INF/MANIFEST.MF | tr -d '\r' | sed -n 's/^Implementation-Version: //p'; }
case "${1:-}" in
publish)
  [[ "${GITHUB_REF:-}" == refs/heads/main && "${GITHUB_EVENT_NAME:-}" == push ]] || fail 'publication requires main push'
  valid_sha "${GITHUB_SHA:-}" && [[ "$(git rev-parse HEAD)" == "$GITHUB_SHA" && "${GITHUB_RUN_NUMBER:-}" =~ ^[0-9]+$ ]] || fail 'invalid source'
  tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
  cp server/build/libs/personalka-server.jar "$tmp/personalka-server.jar"
  [[ "$(manifest "$tmp/personalka-server.jar")" == "0.1.$GITHUB_RUN_NUMBER" ]] || fail 'jar version mismatch'
  (cd "$tmp"; sha256sum personalka-server.jar > personalka-server.jar.sha256)
  gh release delete server-build --yes --cleanup-tag || true
  gh release create server-build "$tmp/personalka-server.jar" "$tmp/personalka-server.jar.sha256" --target "$GITHUB_SHA" --prerelease --latest=false --title "Серверная сборка" --notes "Server build $GITHUB_RUN_NUMBER from $GITHUB_SHA"
  [[ "$(gh release view server-build --json targetCommitish --jq .targetCommitish)" == "$GITHUB_SHA" ]] || fail 'published target mismatch'
  ;;
fetch)
  want="${2:-}"; expected="${3:-}"; legacy="${4:-}"
  tag=server-build
  if ! target=$(gh release view "$tag" --json targetCommitish --jq .targetCommitish); then
    [[ "$legacy" == allow-legacy && -z "$want" && -z "$expected" ]] || fail 'server release unavailable'
    tag=latest-build
    target=$(gh release view "$tag" --json targetCommitish --jq .targetCommitish)
  fi
  valid_sha "$target" || fail 'invalid release target'
  [[ -z "$want" || "$target" == "$want" ]] || fail 'server release target differs from workflow source'
  gh release download "$tag" --pattern personalka-server.jar
  if [[ "$tag" == server-build ]]; then
    gh release download "$tag" --pattern personalka-server.jar.sha256
    [[ "$(wc -l < personalka-server.jar.sha256)" == 1 ]] || fail 'invalid checksum manifest'
    grep -Eq '^[0-9a-f]{64}  personalka-server\.jar$' personalka-server.jar.sha256 || fail 'invalid checksum manifest'
    sha256sum -c personalka-server.jar.sha256
  fi
  version=$(manifest personalka-server.jar)
  [[ "$version" =~ ^0\.1\.[0-9]+$ && ( -z "$expected" || "$version" == "0.1.$expected" ) ]] || fail 'jar version mismatch'
  printf 'SERVER_TARGET=%s\nN=%s\n' "$target" "${version#0.1.}" >> "$GITHUB_ENV"
  echo "OK: server release $tag, target $target, version $version"
  ;;
*) fail 'invalid release operation';;
esac
