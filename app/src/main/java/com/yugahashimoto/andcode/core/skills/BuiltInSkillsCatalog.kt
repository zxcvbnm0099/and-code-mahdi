package com.yugahashimoto.andcode.core.skills

/** Category grouping for the built-in MAHDI CODE skills and power-pack library. */
enum class SkillCategory(
    val id: String,
    val labelEn: String,
    val labelAr: String,
) {
    ARCH("arch", "Architecture", "معمارية"),
    DEBUG_SECURITY("debug_security", "Debug & Security", "تصحيح وأمان"),
    UI_PERF("ui_perf", "UI & Speed", "واجهة وسرعة"),
    ANDROID_RUNTIME("android_runtime", "Android & PRoot", "أندرويد وبيئة Linux"),
    BACKEND_TESTS("backend_tests", "API & Tests", "خوادم واختبارات"),
    DEVOPS_DOCS("devops_docs", "DevOps & Docs", "إصدار وتوثيق"),
    ;

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

/** One ready-to-activate engineering skill module injected into custom instructions. */
data class BuiltInSkill(
    val id: String,
    val category: SkillCategory,
    val titleEn: String,
    val titleAr: String,
    val summaryEn: String,
    val summaryAr: String,
    val promptBlock: String,
) {
    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn

    fun summary(isArabic: Boolean): String = if (isArabic) summaryAr else summaryEn
}

/** Curated, zero-bloat developer skills bundled natively with MAHDI CODE. */
object BuiltInSkillsCatalog {
    val all: List<BuiltInSkill> =
        listOf(
            BuiltInSkill(
                id = "zero_bug_auditor",
                category = SkillCategory.DEBUG_SECURITY,
                titleEn = "Zero-Bug Auditor",
                titleAr = "مدقق خلو من الأخطاء",
                summaryEn = "Eliminates crashes, null assertions, race conditions, and leaks.",
                summaryAr = "يزيل الانهيارات و`!!` وسباقات الخيوط وتسريب الموارد.",
                promptBlock =
                    "## Skill: Zero-Bug Auditor\n" +
                        "- Eliminate unsafe non-null assertions (`!!`), unguarded casts, and swallowed `CancellationException`.\n" +
                        "- Always close streams, cursors, sockets, and processes deterministically; verify boundary conditions.",
            ),
            BuiltInSkill(
                id = "security_hardener",
                category = SkillCategory.DEBUG_SECURITY,
                titleEn = "Security Hardening",
                titleAr = "تحصين أمني متقدم",
                summaryEn = "Guards secrets, Keystore, inputs, SSRF, and shell escaping.",
                summaryAr = "يحمي المفاتيح والتشفير والمدخلات ويمنع الحقن وSSRF.",
                promptBlock =
                    "## Skill: Security Hardening\n" +
                        "- Never log API keys, tokens, or PII; store secrets in Android Keystore or 0600 files.\n" +
                        "- Shell-escape all dynamic arguments, validate URLs/paths against traversal and SSRF, enforce TLS.",
            ),
            BuiltInSkill(
                id = "perf_120fps",
                category = SkillCategory.UI_PERF,
                titleEn = "Performance & 120fps",
                titleAr = "سرعة فائقة وسلاسة 120fps",
                summaryEn = "Keeps main thread idle, cuts recompositions, RAM, and cold start.",
                summaryAr = "يبعد العمل الثقيل عن الواجهة ويقلل الذاكرة والتقطيع.",
                promptBlock =
                    "## Skill: Performance & 120fps\n" +
                        "- Run disk, network, JSON, and PRoot work strictly off Main with strict timeouts and cancellation.\n" +
                        "- Use stable keys in Lazy lists, remember derived state, cap caches, and avoid unnecessary allocations.",
            ),
            BuiltInSkill(
                id = "senior_architect",
                category = SkillCategory.ARCH,
                titleEn = "Senior Architect",
                titleAr = "مهندس معماري أول",
                summaryEn = "Plans clean modular boundaries with minimal focused diffs.",
                summaryAr = "يخطط لبنية نظيفة ومعيارية بأقل تعديل مؤثر.",
                promptBlock =
                    "## Skill: Senior Architect\n" +
                        "- Inspect existing abstractions first; keep state unidirectional and modules single-responsibility.\n" +
                        "- Avoid speculative refactors; produce crisp, testable, maintainable changes.",
            ),
            BuiltInSkill(
                id = "compose_rtl_ui",
                category = SkillCategory.UI_PERF,
                titleEn = "Compose UI & RTL",
                titleAr = "واجهات فاخرة ودعم عربي RTL",
                summaryEn = "Delivers polished Material 3 UI with full Arabic/English parity.",
                summaryAr = "يصمم واجهات عصرية متناسقة تدعم العربية والإنجليزية.",
                promptBlock =
                    "## Skill: Compose UI & RTL\n" +
                        "- Cover loading, empty, error, and success states with clear actionable feedback.\n" +
                        "- Use start/end semantics, crisp contrast, keyboard-safe insets, and smooth GPU-friendly motion.",
            ),
            BuiltInSkill(
                id = "android_abi_pro",
                category = SkillCategory.ANDROID_RUNTIME,
                titleEn = "Android 32/64-bit Pro",
                titleAr = "توافق أندرويد 32 و64 بت",
                summaryEn = "Preserves armeabi-v7a, arm64-v8a, x86_64, API 26–36 compatibility.",
                summaryAr = "يضمن التوافق الكامل مع جميع المعماريات وإصدارات أندرويد.",
                promptBlock =
                    "## Skill: Android 32/64-bit Pro\n" +
                        "- Support armeabi-v7a, arm64-v8a, and x86_64 seamlessly across API 26 through 36.\n" +
                        "- Respect Scoped Storage, runtime permissions, foreground service types, and 16 KB page alignment.",
            ),
            BuiltInSkill(
                id = "proot_doctor",
                category = SkillCategory.ANDROID_RUNTIME,
                titleEn = "PRoot & Linux Doctor",
                titleAr = "طبيب بيئة Linux وPRoot",
                summaryEn = "Fixes DNS, CA certificates, permissions, mirrors, and zombies.",
                summaryAr = "يصلح DNS والشهادات والصلاحيات والمرايا والعمليات العالقة.",
                promptBlock =
                    "## Skill: PRoot & Linux Doctor\n" +
                        "- Verify DNS, SSL_CERT_FILE, executable bits, TMPDIR, and mirror fallback on every install/run.\n" +
                        "- Kill child process groups cleanly on cancellation and save concise diagnostic logs.",
            ),
            BuiltInSkill(
                id = "api_db_builder",
                category = SkillCategory.BACKEND_TESTS,
                titleEn = "API & DB Builder",
                titleAr = "مهندس API وقواعد البيانات",
                summaryEn = "Designs resilient REST/SSE clients, retries, and safe migrations.",
                summaryAr = "يبني عملاء REST/SSE مع إعادة محاولة وهجرات بيانات آمنة.",
                promptBlock =
                    "## Skill: API & DB Builder\n" +
                        "- Add bounded timeouts, exponential backoff, strict schema parsing, and backward-safe migrations.\n" +
                        "- Handle HTTP 401/402/404/429/5xx distinctly with clear user-facing errors.",
            ),
            BuiltInSkill(
                id = "test_automation",
                category = SkillCategory.BACKEND_TESTS,
                titleEn = "Test Automation",
                titleAr = "أتمتة الاختبارات الدقيقة",
                summaryEn = "Writes deterministic JVM tests covering regressions and edges.",
                summaryAr = "يكتب اختبارات دقيقة تغطي الحالات الحرجة والأخطاء السابقة.",
                promptBlock =
                    "## Skill: Test Automation\n" +
                        "- Write deterministic unit tests with TestDispatcher and MockWebServer for logic and edge cases.\n" +
                        "- Verify exact failure causes and assert error paths, cancellations, and boundary values.",
            ),
            BuiltInSkill(
                id = "devops_release",
                category = SkillCategory.DEVOPS_DOCS,
                titleEn = "Git & Release DevOps",
                titleAr = "أتمتة Git والإصدار والتوقيع",
                summaryEn = "Keeps CI green, commits atomic, and signing certificates intact.",
                summaryAr = "يحافظ على نجاح CI ونظافة الالتزامات وثبات مفتاح التوقيع.",
                promptBlock =
                    "## Skill: Git & Release DevOps\n" +
                        "- Keep versionCode, versionName, .release-version, and metadata tests synchronized.\n" +
                        "- Never replace production signing secrets; verify APK signatures (V2/V3) and packaged ABIs.",
            ),
            BuiltInSkill(
                id = "refactor_surgeon",
                category = SkillCategory.ARCH,
                titleEn = "Refactoring Surgeon",
                titleAr = "إعادة هيكلة نظيفة ودقيقة",
                summaryEn = "Splits long methods, satisfies detekt/spotless, removes dead code.",
                summaryAr = "يقسّم الدوال الطويلة ويحقق معايير detekt وspotless.",
                promptBlock =
                    "## Skill: Refactoring Surgeon\n" +
                        "- Extract concise single-purpose helpers to satisfy max line length, return count, and method limits.\n" +
                        "- Remove unused imports and dead branches without altering existing behavior.",
            ),
            BuiltInSkill(
                id = "arabic_tech_docs",
                category = SkillCategory.DEVOPS_DOCS,
                titleEn = "Arabic Technical Writer",
                titleAr = "كاتب تقني عربي وإنجليزي",
                summaryEn = "Produces concise, accurate summaries with verified outputs.",
                summaryAr = "يكتب شروحات واضحة ومختصرة وموثقة بنتائج حقيقية.",
                promptBlock =
                    "## Skill: Arabic Technical Writer\n" +
                        "- Respond concisely in the user's language (Arabic/English) with verified facts and clear steps.\n" +
                        "- Separate confirmed outcomes from limitations; never invent metrics or test results.",
            ),
            BuiltInSkill(
                id = "blood_lang_engineer",
                category = SkillCategory.ARCH,
                titleEn = "Blood Language Engineer",
                titleAr = "مهندس لغة Blood (anomalyco/blood)",
                summaryEn = "Builds, checks, tests, and targets native/Wasm apps in Blood.",
                summaryAr = "يكتب ويبني ويختبر مشاريع Blood الأصلية وWebAssembly بسرعة عالية.",
                promptBlock = com.yugahashimoto.andcode.core.agents.BloodToolchainCatalog.skillPromptBlock,
            ),
        )

    fun filter(
        category: SkillCategory?,
        query: String,
    ): List<BuiltInSkill> =
        all.filter { skill ->
            (category == null || skill.category == category) &&
                (
                    query.isBlank() ||
                        skill.titleEn.contains(query, ignoreCase = true) ||
                        skill.titleAr.contains(query, ignoreCase = true) ||
                        skill.summaryEn.contains(query, ignoreCase = true) ||
                        skill.summaryAr.contains(query, ignoreCase = true)
                )
        }

    /** Appends [skill]'s prompt block idempotently to [existing] instructions. */
    fun appendSkill(
        existing: String,
        skill: BuiltInSkill,
    ): String {
        val trimmed = existing.trim()
        val header = skill.promptBlock.lineSequence().firstOrNull().orEmpty()
        if (header.isNotBlank() && trimmed.contains(header, ignoreCase = true)) return trimmed
        return if (trimmed.isEmpty()) skill.promptBlock else "$trimmed\n\n${skill.promptBlock}"
    }
}
