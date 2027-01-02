package com.yugahashimoto.andcode.core.prompts

/** Ready-to-run engineering quick prompts tailored for MAHDI CODE workflows. */
data class QuickActionPrompt(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val promptEn: String,
    val promptAr: String,
) {
    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn

    fun prompt(isArabic: Boolean): String = if (isArabic) promptAr else promptEn
}

object QuickActionPrompts {
    val all: List<QuickActionPrompt> =
        listOf(
            QuickActionPrompt(
                id = "deep_debug",
                titleEn = "Deep Debug",
                titleAr = "تشخيص عميق للأخطاء",
                promptEn = "Inspect logs and code, identify the exact root cause, apply the minimal fix, and verify it.",
                promptAr = "افحص السجلات والكود وحدد السبب الجذري بدقة، ثم طبّق أقل إصلاح مؤثر وتأكد من عمله.",
            ),
            QuickActionPrompt(
                id = "code_review",
                titleEn = "Code Review",
                titleAr = "مراجعة كود شاملة",
                promptEn = "Review uncommitted changes for bugs, null safety, leaks, performance, and security issues.",
                promptAr = "راجع التغييرات الأخيرة بحثاً عن الأخطاء ومشاكل الأمان والذاكرة والأداء وأعطني ملخصاً دقيقاً.",
            ),
            QuickActionPrompt(
                id = "speed_boost",
                titleEn = "Speed & Smoothness",
                titleAr = "تسريع وتحسين السلاسة",
                promptEn = "Profile hot paths, move blocking work off the main thread, reduce allocations, and keep UI smooth.",
                promptAr = "حلّل الأجزاء البطيئة، أبعد العمليات الثقيلة عن واجهة المستخدم، وقلل استهلاك الذاكرة والتقطيع.",
            ),
            QuickActionPrompt(
                id = "unit_tests",
                titleEn = "Write Unit Tests",
                titleAr = "كتابة اختبارات وحدة",
                promptEn = "Add focused, deterministic JVM unit tests covering happy paths, edge cases, and failure handling.",
                promptAr = "أضف اختبارات وحدة دقيقة تغطي الحالات الطبيعية والحالات الحرجة ومعالجة الأخطاء.",
            ),
            QuickActionPrompt(
                id = "ui_rtl_polish",
                titleEn = "Polish UI & RTL",
                titleAr = "تحسين الواجهة وRTL",
                promptEn = "Upgrade visual hierarchy, spacing, contrast, smooth animations, and Arabic RTL alignment cleanly.",
                promptAr = "حسّن تناسق الواجهة والألوان والتباين والحركات السلسة ومحاذاة العربية (RTL) بشكل احترافي.",
            ),
            QuickActionPrompt(
                id = "security_audit",
                titleEn = "Security Audit",
                titleAr = "فحص أمني متقدم",
                promptEn = "Audit API key handling, shell escaping, URL validation, and storage permissions for vulnerabilities.",
                promptAr = "افحص حماية مفاتيح API والمدخلات والروابط وصلاحيات التخزين بحثاً عن أي ثغرات وأصلحها.",
            ),
            QuickActionPrompt(
                id = "blood_build_check",
                titleEn = "Blood Check & Build",
                titleAr = "فحص وبناء Blood",
                promptEn = "Inspect .blood files, run blood test, blood check, and blood lint, and fix any diagnostics cleanly.",
                promptAr = "افحص ملفات .blood وشغّل blood test وblood check وblood lint وأصلح أي أخطاء بدقة.",
            ),
        )
}
