package com.example.security

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Debug
import com.example.BuildConfig
import java.io.File
import java.security.MessageDigest

// وضعیت بررسی اصالت و امنیت اجرا
enum class IntegrityStatus {
    VERIFIED,
    UNTRUSTED_INSTALLER,
    INVALID_SIGNATURE,
    TAMPER_OR_HOOK_DETECTED
}

data class IntegrityReport(
    val allowed: Boolean,
    val status: IntegrityStatus,
    val installerPackage: String?,
    val installerLabelFa: String,
    val certSha256: String?,
    val threats: List<String>
)

// لایه محافظت ضدکرک، ضددستکاری، بررسی منبع نصب (کافه‌بازار / مایکت) و تشخیص ابزارهای هک
object SecurityIntegrityManager {

    const val BAZAAR_PACKAGE = "com.farsitel.bazaar"
    const val MYKET_PACKAGE = "ir.mservices.market"
    const val PLAY_PACKAGE = "com.android.vending"

    private val APPROVED_INSTALLERS = mapOf(
        BAZAAR_PACKAGE to "کافه‌بازار",
        MYKET_PACKAGE to "مایکت",
        PLAY_PACKAGE to "گوگل‌پلی"
    )

    private val KNOWN_TAMPER_PACKAGES = listOf(
        "com.chelpus.lackypatch",
        "com.dimonvideo.luckypatcher",
        "com.forpda.lp",
        "com.android.vending.billing.InAppBillingService.CRACK",
        "com.android.vending.billing.InAppBillingService.LOCK",
        "com.android.vendinc",
        "uret.jasi2169.patcher",
        "ru.sxbufo.freedom",
        "cc.madkite.freedom",
        "de.robv.android.xposed.installer",
        "org.meowcat.edxposed.manager",
        "top.canyie.dreamland.manager",
        "org.lsposed.manager",
        "com.topjohnwu.magisk",
        "io.github.vvb2060.magisk"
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
        val installer = getInstallerPackage(context)
        val certHash = getSigningCertSha256(context)
        val debuggableFlag = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
        val hasTamperApps = detectTamperPackages(context)
        val hasFridaOrXposedMaps = detectSuspiciousMemoryMaps()
        val hasSuBinary = SU_PATHS.any { runCatching { File(it).exists() }.getOrDefault(false) }

        return evaluatePolicy(
            isDebugBuild = BuildConfig.DEBUG,
            installerPackage = installer,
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
        installerPackage: String?,
        certSha256: String?,
        expectedReleaseCertSha256: String,
        debuggableFlag: Boolean,
        debuggerAttached: Boolean,
        hasTamperApps: Boolean,
        hasHookLibraries: Boolean,
        hasSuBinary: Boolean
    ): IntegrityReport {
        val installerLabel = APPROVED_INSTALLERS[installerPackage] ?: "منبع ناشناخته یا ارسال مستقیم فایل"

        if (isDebugBuild) {
            return IntegrityReport(
                allowed = true,
                status = IntegrityStatus.VERIFIED,
                installerPackage = installerPackage,
                installerLabelFa = "حالت توسعه و پیش‌نمایش",
                certSha256 = certSha256,
                threats = emptyList()
            )
        }

        val threats = mutableListOf<String>()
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

        // ۲. بررسی نصب از فروشگاه‌های مجاز (کافه‌بازار، مایکت یا گوگل‌پلی)
        if (installerPackage == null || installerPackage !in APPROVED_INSTALLERS) {
            if (status == IntegrityStatus.VERIFIED) status = IntegrityStatus.UNTRUSTED_INSTALLER
            threats.add("untrusted_installer")
        }

        // ۳. بررسی دستکاری، دیباگر، ابزار کرک، روت و تزریق کتابخانه (Frida / Xposed)
        if (debuggableFlag || debuggerAttached || hasTamperApps || hasHookLibraries || hasSuBinary) {
            status = IntegrityStatus.TAMPER_OR_HOOK_DETECTED
            if (debuggableFlag) threats.add("debuggable_flag")
            if (debuggerAttached) threats.add("debugger_attached")
            if (hasTamperApps) threats.add("patcher_or_root_app")
            if (hasHookLibraries) threats.add("hook_library")
            if (hasSuBinary) threats.add("su_binary")
        }

        return IntegrityReport(
            allowed = threats.isEmpty(),
            status = status,
            installerPackage = installerPackage,
            installerLabelFa = installerLabel,
            certSha256 = certSha256,
            threats = threats
        )
    }

    fun getInstallerPackage(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(context.packageName)
            }
        }.getOrNull()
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

    // باز کردن صفحه رسمی برنامه در کافه‌بازار یا مایکت برای دریافت نسخه رسمی
    fun openOfficialStore(context: Context, preferMyket: Boolean = false): Boolean {
        val pkg = context.packageName
        val uriCandidates = if (preferMyket) {
            listOf(
                "myket://details?id=$pkg",
                "https://myket.ir/app/$pkg"
            )
        } else {
            listOf(
                "bazaar://details?id=$pkg",
                "https://cafebazaar.ir/app/$pkg"
            )
        }
        for (raw in uriCandidates) {
            val launched = runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(raw)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }
}
