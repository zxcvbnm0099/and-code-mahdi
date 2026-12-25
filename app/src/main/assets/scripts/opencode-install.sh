#!/usr/bin/env sh
# Architecture-aware, resilient OpenCode installer for AndCode PRoot runtimes.
# Supports aarch64 (arm64-v8a), x86_64, and armv7l/armv8l (armeabi-v7a) with
# clean pre-install, prerequisite checks, retries with exponential backoff,
# logging, fallback methods, and post-install verification.

set -eu

LOG_DIR="/tmp/and-code-logs"
LOG_FILE="${LOG_DIR}/opencode-install.log"
mkdir -p "$LOG_DIR"
exec >>"$LOG_FILE" 2>&1

OPENCODE_VERSION="${OPENCODE_VERSION:-1.19.6}"
OPENCODE_ARCHIVE_URL="${OPENCODE_ARCHIVE_URL:-}"
OPENCODE_CLEAN="${OPENCODE_CLEAN:-0}"
INSTALL_TIMEOUT="${INSTALL_TIMEOUT:-60}"

log() {
  printf '[%s] %s\n' "$(date -u '+%Y-%m-%dT%H:%M:%SZ')" "$*"
}

clean_leftovers() {
  log "Cleaning broken OpenCode leftovers..."
  rm -rf /root/.opencode /root/.local/share/opencode /usr/local/bin/opencode /usr/bin/opencode /tmp/opencode* || true
}

install_prereqs() {
  if command -v apk >/dev/null 2>&1; then
    log "Ensuring Alpine prerequisites..."
    apk --no-cache add curl ca-certificates bash git nodejs npm tar unzip xz openssl libstdc++ ripgrep || true
    if command -v update-ca-certificates >/dev/null 2>&1; then
      update-ca-certificates || true
    fi
  elif command -v apt-get >/dev/null 2>&1; then
    log "Ensuring Debian prerequisites..."
    DEBIAN_FRONTEND=noninteractive apt-get update -y || true
    DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends \
      curl ca-certificates bash git nodejs npm tar unzip xz-utils openssl libstdc++6 ripgrep || true
    if command -v update-ca-certificates >/dev/null 2>&1; then
      update-ca-certificates || true
    fi
  fi
}

install_with_retry() {
  label="$1"
  shift
  attempt=1
  max_attempts=3
  backoff=2
  while [ "$attempt" -le "$max_attempts" ]; do
    log "Attempt ${attempt}/${max_attempts}: ${label}"
    if command -v timeout >/dev/null 2>&1; then
      if timeout "$INSTALL_TIMEOUT" "$@"; then
        log "Succeeded: ${label}"
        return 0
      fi
    else
      if "$@"; then
        log "Succeeded: ${label}"
        return 0
      fi
    fi
    log "Failed attempt ${attempt}/${max_attempts} for: ${label}"
    if [ "$attempt" -lt "$max_attempts" ]; then
      log "Backing off ${backoff}s before retry..."
      sleep "$backoff"
      backoff=$((backoff * 2))
    fi
    attempt=$((attempt + 1))
  done
  return 1
}

verify_opencode() {
  if ! command -v opencode >/dev/null 2>&1; then
    log "Verification failed: opencode not found on PATH"
    return 1
  fi
  if opencode --version; then
    log "Verification passed: $(command -v opencode)"
    return 0
  fi
  log "Verification failed: opencode --version exited non-zero"
  return 1
}

download_tarball_method() {
  url="$1"
  tmpdir="$(mktemp -d /tmp/opencode-dl.XXXXXX)"
  trap 'rm -rf "$tmpdir"' EXIT
  curl -fsSL --connect-timeout 20 --max-time "$INSTALL_TIMEOUT" "$url" -o "$tmpdir/opencode.tar.gz"
  tar -xzf "$tmpdir/opencode.tar.gz" -C "$tmpdir"
  bin_path="$(find "$tmpdir" -type f -name opencode | head -n 1 || true)"
  [ -n "$bin_path" ]
  mkdir -p /usr/local/bin
  cp "$bin_path" /usr/local/bin/opencode
  chmod 0755 /usr/local/bin/opencode
  rm -rf "$tmpdir"
  trap - EXIT
}

install_npm_fallback() {
  if ! command -v npm >/dev/null 2>&1; then
    log "npm is unavailable; cannot run npm fallback"
    return 1
  fi
  npm install -g --no-audit --no-fund "opencode-ai@${OPENCODE_VERSION}" || npm install -g --no-audit --no-fund opencode-ai
  npm_bin="$(command -v opencode || true)"
  if [ -z "$npm_bin" ] && [ -x /usr/lib/node_modules/opencode-ai/bin/opencode ]; then
    ln -sf /usr/lib/node_modules/opencode-ai/bin/opencode /usr/local/bin/opencode
  elif [ -n "$npm_bin" ] && [ "$npm_bin" != "/usr/local/bin/opencode" ]; then
    ln -sf "$npm_bin" /usr/local/bin/opencode
  fi
}

ARCH="$(uname -m)"
log "Starting OpenCode installer (arch=${ARCH}, version=${OPENCODE_VERSION}, clean=${OPENCODE_CLEAN})"

if [ "$OPENCODE_CLEAN" = "1" ]; then
  clean_leftovers
fi

install_prereqs

# TLS connectivity check (best-effort diagnostic)
if command -v curl >/dev/null 2>&1; then
  curl -fsSI --connect-timeout 10 --max-time 15 https://github.com >/dev/null 2>&1 \
    && log "TLS/DNS check OK (github.com)" \
    || log "WARN: TLS/DNS check to github.com failed; will still attempt configured sources"
fi

case "$ARCH" in
  aarch64|arm64)
    DEFAULT_URL="https://github.com/anomalyco/opencode/releases/download/v${OPENCODE_VERSION}/opencode-linux-arm64-musl.tar.gz"
    PRIMARY_URL="${OPENCODE_ARCHIVE_URL:-$DEFAULT_URL}"
    if install_with_retry "download arm64 tarball" download_tarball_method "$PRIMARY_URL" && verify_opencode; then
      exit 0
    fi
    log "Primary arm64 tarball failed; trying npm fallback..."
    if install_with_retry "npm install opencode-ai" install_npm_fallback && verify_opencode; then
      exit 0
    fi
    ;;
  x86_64|amd64)
    DEFAULT_URL="https://github.com/anomalyco/opencode/releases/download/v${OPENCODE_VERSION}/opencode-linux-x64-musl.tar.gz"
    PRIMARY_URL="${OPENCODE_ARCHIVE_URL:-$DEFAULT_URL}"
    if install_with_retry "download x86_64 tarball" download_tarball_method "$PRIMARY_URL" && verify_opencode; then
      exit 0
    fi
    log "Primary x86_64 tarball failed; trying npm fallback..."
    if install_with_retry "npm install opencode-ai" install_npm_fallback && verify_opencode; then
      exit 0
    fi
    ;;
  armv7l|armv8l|armhf|arm)
    log "32-bit ARM detected (${ARCH}). Upstream OpenCode has no prebuilt 32-bit Linux musl binary; attempting Node.js/npm install path."
    if [ -n "$OPENCODE_ARCHIVE_URL" ]; then
      if install_with_retry "download custom armv7 tarball" download_tarball_method "$OPENCODE_ARCHIVE_URL" && verify_opencode; then
        exit 0
      fi
    fi
    if install_with_retry "npm install opencode-ai (32-bit)" install_npm_fallback && verify_opencode; then
      exit 0
    fi
    log "ERROR: OpenCode native binary is unavailable for 32-bit ARM (${ARCH}) and npm fallback did not produce a runnable binary."
    exit 42
    ;;
  *)
    log "ERROR: Unsupported architecture: ${ARCH}"
    exit 43
    ;;
esac

log "ERROR: All OpenCode installation methods failed."
exit 1
