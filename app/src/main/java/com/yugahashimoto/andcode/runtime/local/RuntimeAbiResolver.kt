package com.yugahashimoto.andcode.runtime.local

import android.os.Build
import android.os.Process

/**
 * Automatically selects the fastest native Android ABI supported by both the running process and
 * AndCode's bundled PRoot runtime (`arm64-v8a`, `armeabi-v7a`, or `x86_64`).
 */
object RuntimeAbiResolver {
    val SUPPORTED_ABIS: Set<String> = setOf("armeabi-v7a", "arm64-v8a", "x86_64")

    fun resolvePreferredAbi(): String =
        choosePreferredAbi(
            isProcess64Bit = runCatching { Process.is64Bit() }.getOrDefault(true),
            supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty(),
            supported64BitAbis = Build.SUPPORTED_64_BIT_ABIS?.toList().orEmpty(),
            supported32BitAbis = Build.SUPPORTED_32_BIT_ABIS?.toList().orEmpty(),
        )

    internal fun choosePreferredAbi(
        isProcess64Bit: Boolean,
        supportedAbis: List<String>,
        supported64BitAbis: List<String>,
        supported32BitAbis: List<String>,
    ): String {
        val processPreferred = if (isProcess64Bit) supported64BitAbis else supported32BitAbis
        val orderedCandidates = (processPreferred + supportedAbis).distinct()
        return orderedCandidates.firstOrNull { it in SUPPORTED_ABIS }
            ?: supportedAbis.firstOrNull().orEmpty()
    }
}
