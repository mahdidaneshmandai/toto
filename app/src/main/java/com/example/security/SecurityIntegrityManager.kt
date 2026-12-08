package com.example.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import com.example.BuildConfig
import java.io.File
import java.security.MessageDigest

// وضعیت بررسی اصالت و امنیت اجرا
enum class IntegrityStatus {
    VERIFIED,
    INVALID_SIGNATURE,
    TAMPER_OR_HOOK_DETECTED
}

data class IntegrityReport(
    val allowed: Boolean,
    val status: IntegrityStatus,
    val installerPackage: String? = null,
    val installerLabelFa: String = "نامشخص",
    val certSha256: String?,
    val threats: List<String>,
    val warnings: List<String> = emptyList()
)

// لایه محافظت ضدکرک، ضددستکاری، بررسی امضای انتشار و تشخیص ابزارهای هک
object SecurityIntegrityManager {

    private val KNOWN_TAMPER_PACKAGES = listOf(
        "com.chelpus.lackypatch",
        "com.dimonvideo.luckypatcher",
        "com.forpda.lp",
        "com.android.vendinc",
        "uret.jasi2169.patcher",
        "ru.sxbufo.freedom",
        "cc.madkite.freedom",
        "de.robv.android.xposed.installer",
        "org.meowcat.edxposed.manager",
        "top.canyie.dreamland.manager",
        "org.lsposed.manager"
    )

    private val SU_PATHS = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su"
    )

    // بررسی جامع امنیت و اصالت نسخه در زمان اجرا
    fun verifyEnvironment(context: Context): IntegrityReport {
        val certHash = getSigningCertSha256(context)
        val debuggableFlag = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
        val hasTamperApps = detectTamperPackages(context)
        val hasFridaOrXposedMaps = detectSuspiciousMemoryMaps()
        val hasSuBinary = SU_PATHS.any { runCatching { File(it).exists() }.getOrDefault(false) }

        return evaluatePolicy(
            isDebugBuild = BuildConfig.DEBUG,
            installerPackage = null,
            certSha256 = certHash,
            expectedReleaseCertSha256 = BuildConfig.RELEASE_CERT_SHA256,
            debuggableFlag = debuggableFlag,
            debuggerAttached = debuggerAttached,
            hasTamperApps = hasTamperApps,
            hasHookLibraries = hasFridaOrXposedMaps,
            hasSuBinary = hasSuBinary
        )
    }

    // ارزیابی خالص سیاست امنیتی (قابل تست دقیق در تست‌های واحد)
    fun evaluatePolicy(
        isDebugBuild: Boolean,
        installerPackage: String? = null,
        certSha256: String?,
        expectedReleaseCertSha256: String,
        debuggableFlag: Boolean,
        debuggerAttached: Boolean,
        hasTamperApps: Boolean,
        hasHookLibraries: Boolean,
        hasSuBinary: Boolean
    ): IntegrityReport {
        if (isDebugBuild) {
            return IntegrityReport(
                allowed = true,
                status = IntegrityStatus.VERIFIED,
                installerPackage = null,
                installerLabelFa = "حالت توسعه و پیش‌نمایش",
                certSha256 = certSha256,
                threats = emptyList(),
                warnings = emptyList()
            )
        }

        val threats = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        var status = IntegrityStatus.VERIFIED

        // ۱. بررسی امضای دیجیتال گواهی انتشار (جلوگیری از Re-sign با Apktool / Lucky Patcher)
        val expectedNormalized = expectedReleaseCertSha256.trim().replace(":", "").uppercase()
        val hasConfiguredReleaseCert = expectedNormalized.isNotEmpty() &&
            expectedNormalized != "TEMP" &&
            expectedNormalized != "UNSET" &&
            !expectedNormalized.startsWith("YOUR_")
        if (hasConfiguredReleaseCert && certSha256 != null && certSha256 != expectedNormalized) {
            status = IntegrityStatus.INVALID_SIGNATURE
            threats.add("signature_mismatch")
        }

        // ۲. بررسی دستکاری، دیباگر، ابزار کرک و تزریق کتابخانه (Frida / Xposed)
        if (debuggableFlag || debuggerAttached || hasTamperApps || hasHookLibraries) {
            status = IntegrityStatus.TAMPER_OR_HOOK_DETECTED
            if (debuggableFlag) threats.add("debuggable_flag")
            if (debuggerAttached) threats.add("debugger_attached")
            if (hasTamperApps) threats.add("patcher_app")
            if (hasHookLibraries) threats.add("hook_library")
        }

        // ۳. وجود su صرفاً به عنوان هشدار ثبت می‌شود و برنامه را مسدود نمی‌کند
        if (hasSuBinary) {
            warnings.add("su_binary")
        }

        return IntegrityReport(
            allowed = threats.isEmpty(),
            status = status,
            installerPackage = null,
            installerLabelFa = "نامشخص",
            certSha256 = certSha256,
            threats = threats,
            warnings = warnings
        )
    }

    @Suppress("DEPRECATION")
    fun getSigningCertSha256(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signers = info.signingInfo?.apkContentsSigners ?: info.signingInfo?.signingCertificateHistory
                signers?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return@runCatching null

            val digest = MessageDigest.getInstance("SHA-256").digest(sigBytes)
            digest.joinToString("") { "%02X".format(it) }
        }.getOrNull()
    }

    private fun detectTamperPackages(context: Context): Boolean {
        val pm = context.packageManager
        return KNOWN_TAMPER_PACKAGES.any { pkg ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
        }
    }

    private fun detectSuspiciousMemoryMaps(): Boolean {
        return runCatching {
            val maps = File("/proc/self/maps")
            if (!maps.exists() || !maps.canRead()) return@runCatching false
            maps.bufferedReader().useLines { lines ->
                lines.any { line ->
                    val lower = line.lowercase()
                    lower.contains("frida") ||
                        lower.contains("xposed") ||
                        lower.contains("lsposed") ||
                        lower.contains("substrate")
                }
            }
        }.getOrDefault(false)
    }
}
