# and-code-mahdi — Enhancements Changelog

Full lossless mirror of [`yuga-hashimoto/and-code`](https://github.com/yuga-hashimoto/and-code) (all 324 branches and 133 tags preserved with original LICENSE and attribution).

## Upgrades Applied

### 1. Custom Prompt / App Instructions System
- Added `CustomPromptRepository` (`SharedPreferences` + UTF-8 backup mirror at `context.filesDir/custom_prompt/app_instructions.txt`).
- Upgraded `AgentInstructionsScreen` with:
  - Enable / Disable toggle switch.
  - Import from any readable text file (`.txt`, `.md`, `.json`, `.yaml`, `.yml`, `.xml`, `.csv`, `.ini`, `.conf`, `*/*`) via `ActivityResultContracts.OpenDocument()` with UTF-8/UTF-16/ISO-8859-1 detection, null-byte binary rejection, and safe 2 MB cap.
  - Paste from clipboard with Replace / Append confirmation dialog.
  - Manual multi-line editor with character counter, line counter, source badge, and last modified timestamp.
  - Clear button with confirmation dialog and Undo snackbar.
  - Live preview of the injected payload.
  - Arabic (`values-ar/strings.xml`) and English (`values/strings.xml`) localization with full RTL/LTR support.
- Injected enabled instructions into all PRoot agents (`and-code-context.md`, `CLAUDE.md`, `GEMINI.md`, `AGENTS.md`, `/root/.and-code/custom_prompt.txt`, `/root/.and-code/AGENTS.md`, `AND_CODE_CUSTOM_PROMPT_FILE`, and bounded `AND_CODE_CUSTOM_PROMPT` env var) and removed stale files/env vars when cleared or disabled.

### 2. Fixed Setup Step 3 (`OpenCode — Not installed`)
- Fixed silent foreground-service start refusal in `LocalRuntimeService` / `WorkspaceViewModel` so failures are surfaced immediately instead of leaving Step 3 stuck on `Not installed`.
- Added 3-attempt exponential backoff retries (2s / 4s / 8s) for transient network and HTTP 429/5xx errors in `VerifiedRuntimeDownloader`.
- Added `app/src/main/assets/scripts/opencode-install.sh`: architecture-aware installer with clean pre-install sweep, Alpine/Debian prerequisite bootstrap, retry/backoff/timeout logging to `/tmp/and-code-logs/opencode-install.log`, official tarball path, Node.js/npm fallback, and post-install `command -v opencode && opencode --version` verification.
- Added `Lifecycle.Event.ON_RESUME` status refresh, Retry, Clean Reinstall, View Install Log (scrollable modal with Copy), Skip for now, Architecture badge, and Custom Prompt shortcut to `AndroidSetupScreen` Step 3.
- Added `LocalRuntimeManager.classifyInstallError()` for clearer timeout/network/extraction/architecture messages.

### 3. Full 32-bit (`armeabi-v7a`) & 64-bit (`arm64-v8a` / `x86_64`) Support
- Added `armeabi-v7a` to `app/build.gradle.kts` (`abiFilters`), `runtime_tools/termux_assets.py`, `runtime_tools/termux_assets.lock.json` (verified live Termux `arm` SHA-256 hashes for `proot 5.1.107.105`, `libandroid-shmem 0.7`, `libtalloc 2.6.0`), `scripts/prepare_android_runtime_native_libs.py`, `scripts/build_android_runtime_native_debs.sh`, `app/src/main/assets/local-runtime-manifest.json` (verified Alpine 3.24.1 `armv7` tarball & SHA-256, `openCodeInstallMode: "npm"`), `EmbeddedCommandSuite`, `LocalRuntimeManager`, and `.github/workflows/android.yml`.
- Verified extraction of all 3 ABIs' native `.so` libraries via `prepare_android_runtime_assets.py` and `prepare_android_runtime_native_libs.py`.
- Displayed friendly 32-bit / 64-bit architecture badges in Setup Step 3 and Local Runtime Management.
- Note: upstream `anomalyco/opencode` v1.19.6 does not publish a prebuilt 32-bit ARM musl binary, so `armeabi-v7a` uses the `opencode-install.sh` Node.js/npm installation path cleanly.

## Attribution
Original project created and maintained by [yuga-hashimoto](https://github.com/yuga-hashimoto/and-code). Original license preserved in [LICENSE](LICENSE).
