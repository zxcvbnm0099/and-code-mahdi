package com.yugahashimoto.andcode.core.agents

/** One workflow command template for the Blood programming language (anomalyco/blood). */
data class BloodCommandTemplate(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val command: String,
) {
    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

/**
 * Integration metadata, installer commands, targets, and agent skill guidance for the
 * Blood programming language (`https://github.com/anomalyco/blood`, snapshot `v0.0.30`).
 */
object BloodToolchainCatalog {
    const val REPO_URL = "https://github.com/anomalyco/blood"
    const val WEBSITE_URL = "https://blood-lang.org"
    const val INSTALL_COMMAND = "curl -fsSL https://blood-lang.org/install.sh | sh && export PATH=\"\$HOME/.blood/bin:\$PATH\""
    const val SNAPSHOT_VERSION = "v0.0.30"
    const val FILE_EXTENSION = ".blood"

    val supportedTargets: List<String> =
        listOf(
            "aarch64-linux-gnu",
            "x86_64-linux-gnu",
            "wasm32-unknown-unknown",
        )

    val commands: List<BloodCommandTemplate> =
        listOf(
            BloodCommandTemplate("install", "Install Blood", "تثبيت Blood", INSTALL_COMMAND),
            BloodCommandTemplate("new", "New Project", "مشروع Blood جديد", "blood new hello && cd hello"),
            BloodCommandTemplate("check", "Incremental Check", "فحص سريع تزايدي", "blood check"),
            BloodCommandTemplate("test", "Smart Test", "تشغيل الاختبارات", "blood test"),
            BloodCommandTemplate("lint", "Lint Code", "تدقيق الكود", "blood lint"),
            BloodCommandTemplate("build", "Build Native", "بناء أصلي سريع", "blood build"),
            BloodCommandTemplate("wasm", "Build WebAssembly", "بناء WebAssembly", "blood build --target wasm32-unknown-unknown"),
            BloodCommandTemplate("pkg_search", "Search Packages", "بحث عن حزم", "blood pkg search "),
            BloodCommandTemplate("update", "Update Toolchain", "تحديث مترجم Blood", "blood update"),
        )

    val skillPromptBlock: String =
        "## Skill: Blood Language Engineer (anomalyco/blood $SNAPSHOT_VERSION)\n" +
            "- Repo: $REPO_URL | Website: $WEBSITE_URL | Extension: `$FILE_EXTENSION`\n" +
            "- Workflow: check `blood pkg search <kw>` first, edit, run `blood test`, finish with `blood check` + `blood lint`.\n" +
            "- Syntax rules: use `pub`/`priv`, `let` (never `let mut`), `@derive(Copy)`/`linear struct`, `.Some(x)`/`.Ok(x)`,\n" +
            "  `fn f(x: T) -> U needs { S } fails { E }`, `f()?` / `??` / `catch` (never `.unwrap()`), no trailing `;`.\n" +
            "- Targets: `aarch64-linux-gnu`, `x86_64-linux-gnu`, `wasm32-unknown-unknown` (use `BLOOD_CPU=generic` on older CPUs)."

    fun isBloodFile(path: String): Boolean =
        path.endsWith(FILE_EXTENSION, ignoreCase = true) ||
            path.endsWith("package.blood", ignoreCase = true) ||
            path.endsWith("workspace.blood", ignoreCase = true)
}
