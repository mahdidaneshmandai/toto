package com.example.domain.service

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.*
import com.example.data.staticdata.SpeciesData
import com.example.util.JalaliUtils
import com.example.util.PersianDigits
import java.util.Locale

// سرویس تولید گزارش دامپزشکی A4 فارسی (چاپ/خروجی PDF استاندارد با شکل‌دهی کامل حروف فارسی)
object ReportService {

    // ساخت HTML کاملاً راست‌به‌چپ برای نمایش و چاپ A4
    fun buildReportHtml(
        bird: Bird,
        weights: List<WeightEntry>,
        careLogs: List<CareLog>,
        medications: List<Medication>,
        vetVisits: List<VetVisit>,
        vetOrders: List<VetOrder> = emptyList()
    ): String {
        val species = SpeciesData.findById(bird.speciesId)
        val todayISO = JalaliUtils.todayISO()
        val cutoff90 = JalaliUtils.addDaysISO(todayISO, -90)
        val recentWeights = weights.filter { it.date >= cutoff90 }.sortedBy { it.date }
        val stats = WeightService.computeStats(weights)
        val speciesName = species?.nameFa ?: "نامشخص"
        val healthyRange = species?.weightRange?.let {
            "${PersianDigits.toFa(it.first)} تا ${PersianDigits.toFa(it.second)} گرم"
        } ?: "نامشخص"

        val svgChart = buildWeightSvg(recentWeights, species?.weightRange)

        val careCutoff30 = JalaliUtils.addDaysISO(todayISO, -30)
        val recentCare = careLogs.filter { it.date >= careCutoff30 }
        val warningLogs30 = recentCare.filter { it.type.isWarning }.sortedByDescending { it.date }
        val careCounts = CareType.entries.mapNotNull { type ->
            val count = recentCare.count { it.type == type }
            if (count > 0) type to count else null
        }

        val sb = StringBuilder()
        sb.append(
            """
            <!DOCTYPE html>
            <html lang="fa" dir="rtl">
            <head>
              <meta charset="utf-8" />
              <style>
                @page { size: A4; margin: 14mm; }
                body {
                  font-family: Tahoma, "Noto Naskh Arabic", sans-serif;
                  direction: rtl;
                  color: #111827;
                  background: #ffffff;
                  font-size: 12px;
                  line-height: 1.65;
                  margin: 0;
                  padding: 12px;
                }
                .header {
                  display: flex;
                  justify-content: space-between;
                  align-items: center;
                  border-bottom: 2px solid #0F9D8A;
                  padding-bottom: 10px;
                  margin-bottom: 14px;
                }
                .brand { font-size: 18px; font-weight: bold; color: #0B6E61; }
                .date { font-size: 11px; color: #4B5563; }
                .card {
                  border: 1px solid #D1FAE5;
                  background: #F7FAF9;
                  border-radius: 10px;
                  padding: 10px 14px;
                  margin-bottom: 12px;
                }
                h2 {
                  font-size: 14px;
                  color: #0B6E61;
                  margin: 14px 0 6px 0;
                  border-right: 4px solid #0F9D8A;
                  padding-right: 8px;
                }
                .grid {
                  display: grid;
                  grid-template-columns: repeat(2, 1fr);
                  gap: 6px 14px;
                }
                table {
                  width: 100%;
                  border-collapse: collapse;
                  margin-top: 6px;
                  font-size: 11px;
                }
                th, td {
                  border: 1px solid #E5E7EB;
                  padding: 5px 8px;
                  text-align: right;
                }
                th { background: #ECFDF5; color: #065F46; }
                .alert {
                  background: #FEF2F2;
                  border: 1px solid #FCA5A5;
                  color: #991B1B;
                  padding: 8px 12px;
                  border-radius: 8px;
                  margin-bottom: 10px;
                  font-weight: bold;
                }
                .disclaimer {
                  margin-top: 18px;
                  padding-top: 8px;
                  border-top: 1px dashed #9CA3AF;
                  font-size: 10.5px;
                  color: #4B5563;
                }
              </style>
            </head>
            <body>
              <div class="header">
                <div class="brand">طوطی‌یار — گزارش سلامت و مراقبت پرنده</div>
                <div class="date">تاریخ صدور: ${escapeHtml(JalaliUtils.formatJalali(todayISO, "long"))}</div>
              </div>
              <div class="card">
                <div class="grid">
                  <div><strong>نام پرنده:</strong> ${escapeHtml(bird.name)}</div>
                  <div><strong>گونه:</strong> ${escapeHtml(speciesName)}</div>
                  <div><strong>جنسیت:</strong> ${escapeHtml(bird.gender.labelFa)}</div>
                  <div><strong>سن تقریبی:</strong> ${escapeHtml(JalaliUtils.ageText(bird.birthday))}</div>
                  <div><strong>بازه وزن سالم گونه:</strong> ${escapeHtml(healthyRange)}</div>
                  <div><strong>آخرین وزن ثبت‌شده:</strong> ${stats.latestGrams?.let { "${PersianDigits.toFa(it, 1)} گرم" } ?: "ثبت نشده"}</div>
                </div>
                ${if (!bird.notes.isNullOrBlank()) "<div style='margin-top:6px'><strong>یادداشت:</strong> ${escapeHtml(bird.notes)}</div>" else ""}
              </div>
            """.trimIndent()
        )

        if (stats.alert != null) {
            sb.append("""<div class="alert">هشدار پایش وزن: ${escapeHtml(stats.alert.messageFa)}</div>""")
        }

        sb.append("<h2>نمودار و جدول وزن (۹۰ روز گذشته)</h2>")
        sb.append(svgChart)

        if (recentWeights.isNotEmpty()) {
            sb.append("<table><tr><th>تاریخ (شمسی)</th><th>وزن (گرم)</th><th>یادداشت</th></tr>")
            recentWeights.reversed().take(15).forEach { w ->
                sb.append(
                    "<tr><td>${escapeHtml(JalaliUtils.formatJalali(w.date, "long"))}</td>" +
                        "<td>${PersianDigits.toFa(w.grams, 1)}</td>" +
                        "<td>${escapeHtml(w.note ?: "—")}</td></tr>"
                )
            }
            sb.append("</table>")
        } else {
            sb.append("<p>وزنی در ۹۰ روز گذشته ثبت نشده است.</p>")
        }

        if (warningLogs30.isNotEmpty()) {
            sb.append("<h2>علائم هشدار مشاهده‌شده (۳۰ روز اخیر)</h2>")
            sb.append("<table><tr><th>تاریخ</th><th>علامت بالینی</th><th>یادداشت</th></tr>")
            warningLogs30.forEach { w ->
                sb.append(
                    "<tr><td>${escapeHtml(JalaliUtils.formatJalali(w.date, "long"))}</td>" +
                        "<td>${escapeHtml(w.type.labelFa)}</td>" +
                        "<td>${escapeHtml(w.note ?: "—")}</td></tr>"
                )
            }
            sb.append("</table>")
        }

        sb.append("<h2>خلاصه مراقبت‌های ۳۰ روز اخیر</h2>")
        if (careCounts.isNotEmpty()) {
            sb.append("<table><tr><th>نوع مراقبت</th><th>تعداد ثبت</th></tr>")
            careCounts.forEach { (type, count) ->
                sb.append("<tr><td>${escapeHtml(type.labelFa)}</td><td>${PersianDigits.toFa(count)} بار</td></tr>")
            }
            sb.append("</table>")
        } else {
            sb.append("<p>موردی در ۳۰ روز اخیر ثبت نشده است.</p>")
        }

        sb.append("<h2>داروها و مکمل‌ها</h2>")
        if (medications.isNotEmpty()) {
            sb.append("<table><tr><th>نام دارو</th><th>دوز</th><th>نوبت</th><th>شروع تا پایان</th><th>توضیح پزشک</th></tr>")
            medications.forEach { m ->
                val endText = if (m.endDate.isNullOrBlank()) "ادامه‌دار" else JalaliUtils.formatJalali(m.endDate, "short")
                val slotsText = m.times.joinToString("، ") { it.labelFa }
                sb.append(
                    "<tr><td>${escapeHtml(m.name)}</td><td>${escapeHtml(m.dose ?: "—")}</td>" +
                        "<td>${escapeHtml(slotsText)}</td><td>${escapeHtml(JalaliUtils.formatJalali(m.startDate, "short"))} تا ${escapeHtml(endText)}</td>" +
                        "<td>${escapeHtml(m.notes ?: "—")}</td></tr>"
                )
            }
            sb.append("</table>")
        } else {
            sb.append("<p>دارویی ثبت نشده است.</p>")
        }

        sb.append("<h2>توصیه‌ها و دستورات دامپزشک</h2>")
        if (vetOrders.isNotEmpty()) {
            sb.append("<table><tr><th>دسته</th><th>دستور پزشک</th><th>مهلت / وضعیت</th></tr>")
            vetOrders.sortedBy { it.completed }.forEach { vo ->
                val statusStr = buildString {
                    append(if (vo.completed) "انجام‌شده" else "در جریان")
                    if (!vo.dueDate.isNullOrBlank()) {
                        append(" · ")
                        append(JalaliUtils.formatJalali(vo.dueDate, "short"))
                    }
                }
                sb.append(
                    "<tr><td>${escapeHtml(vo.category.labelFa)}</td>" +
                        "<td>${escapeHtml(vo.instruction)}</td>" +
                        "<td>${escapeHtml(statusStr)}</td></tr>"
                )
            }
            sb.append("</table>")
        } else {
            sb.append("<p>دستور جداگانه‌ای ثبت نشده است.</p>")
        }

        sb.append("<h2>تاریخچه ویزیت‌های دامپزشکی</h2>")
        if (vetVisits.isNotEmpty()) {
            sb.append("<table><tr><th>تاریخ</th><th>کلینیک / پزشک</th><th>وزن مطب</th><th>علت و آزمایش‌ها</th><th>تشخیص، درمان و نوبت بعد</th></tr>")
            vetVisits.sortedByDescending { it.date }.forEach { v ->
                val clinicCol = listOfNotNull(v.clinic, v.vetName, v.clinicPhone)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                val weightCol = v.weightAtVisitGrams?.let { "${PersianDigits.toFa(it, 1)} گ" } ?: "—"
                val reasonCol = listOfNotNull(v.reason, v.testsPerformed?.let { "آزمایش: $it" })
                    .filter { it.isNotBlank() }
                    .joinToString(" — ")
                val diagCol = buildList {
                    if (!v.diagnosis.isNullOrBlank()) add("تشخیص: ${v.diagnosis}")
                    if (!v.treatment.isNullOrBlank()) add("درمان: ${v.treatment}")
                    if (!v.vetOrders.isNullOrBlank()) add("توصیه: ${v.vetOrders}")
                    if (!v.nextVisitDate.isNullOrBlank()) add("مراجعه بعدی: ${JalaliUtils.formatJalali(v.nextVisitDate, "long")}")
                }.joinToString(" | ")
                sb.append(
                    "<tr><td>${escapeHtml(JalaliUtils.formatJalali(v.date, "long"))}</td>" +
                        "<td>${escapeHtml(clinicCol.ifBlank { "—" })}</td>" +
                        "<td>${escapeHtml(weightCol)}</td>" +
                        "<td>${escapeHtml(reasonCol)}</td>" +
                        "<td>${escapeHtml(diagCol.ifBlank { "—" })}</td></tr>"
                )
            }
            sb.append("</table>")
        } else {
            sb.append("<p>سابقه ویزیتی ثبت نشده است.</p>")
        }

        sb.append(
            """
            <div class="disclaimer">
              تذکر مهم: این گزارش بر اساس داده‌های ثبت‌شده توسط صاحب پرنده تولید شده و جایگزین معاینه و تشخیص دامپزشک متخصص پرندگان نیست.
            </div>
            </body></html>
            """.trimIndent()
        )
        return sb.toString()
    }

    // تولید نمودار SVG درون‌خطی برای صفحه A4 (بازه سبز گونه + خط روند)
    private fun buildWeightSvg(entries: List<WeightEntry>, healthyRange: Pair<Int, Int>?): String {
        if (entries.size < 2) {
            return "<p style='color:#6B7280'>برای رسم نمودار حداقل دو ثبت وزن لازم است.</p>"
        }
        val width = 560f
        val height = 170f
        val padL = 44f
        val padR = 16f
        val padT = 16f
        val padB = 26f
        val plotW = width - padL - padR
        val plotH = height - padT - padB

        val values = entries.map { it.grams.toFloat() }
        val minData = listOfNotNull(values.minOrNull(), healthyRange?.first?.toFloat()).minOrNull() ?: 0f
        val maxData = listOfNotNull(values.maxOrNull(), healthyRange?.second?.toFloat()).maxOrNull() ?: 100f
        val yMin = (minData - 5f).coerceAtLeast(0f)
        val yMax = (maxData + 5f).coerceAtLeast(yMin + 10f)

        fun yFor(v: Float): Float {
            val ratio = (v - yMin) / (yMax - yMin)
            return padT + plotH - (ratio * plotH)
        }

        // در محور راست‌به‌چپ، زمان از راست به چپ جریان دارد
        val n = entries.size
        val points = entries.mapIndexed { idx, e ->
            val x = padL + plotW - (idx.toFloat() / (n - 1).toFloat()) * plotW
            val y = yFor(e.grams.toFloat())
            x to y
        }
        val polyStr = points.joinToString(" ") { String.format(Locale.US, "%.1f,%.1f", it.first, it.second) }

        val bandSvg = if (healthyRange != null) {
            val yTop = yFor(healthyRange.second.toFloat())
            val yBot = yFor(healthyRange.first.toFloat())
            val h = (yBot - yTop).coerceAtLeast(2f)
            String.format(
                Locale.US,
                "<rect x='%.1f' y='%.1f' width='%.1f' height='%.1f' fill='#16A34A' fill-opacity='0.14' />",
                padL, yTop, plotW, h
            )
        } else ""

        val dots = points.joinToString("") {
            String.format(Locale.US, "<circle cx='%.1f' cy='%.1f' r='3' fill='#0F9D8A' />", it.first, it.second)
        }

        return """
            <svg viewBox="0 0 560 170" width="100%" style="border:1px solid #E5E7EB;border-radius:8px;background:#fff;">
              $bandSvg
              <line x1="$padL" y1="$padT" x2="$padL" y2="${padT + plotH}" stroke="#D1D5DB" />
              <line x1="$padL" y1="${padT + plotH}" x2="${padL + plotW}" y2="${padT + plotH}" stroke="#D1D5DB" />
              <polyline fill="none" stroke="#0F9D8A" stroke-width="2.5" points="$polyStr" />
              $dots
              <text x="8" y="${padT + 10}" font-size="10" fill="#6B7280">${PersianDigits.toFa(yMax.toInt())}</text>
              <text x="8" y="${padT + plotH}" font-size="10" fill="#6B7280">${PersianDigits.toFa(yMin.toInt())}</text>
              <text x="${padL + plotW - 55}" y="${height - 6}" font-size="9.5" fill="#6B7280">${escapeHtml(JalaliUtils.formatJalali(entries.first().date, "short"))}</text>
              <text x="$padL" y="${height - 6}" font-size="9.5" fill="#6B7280">${escapeHtml(JalaliUtils.formatJalali(entries.last().date, "short"))}</text>
            </svg>
        """.trimIndent()
    }

    // فراخوانی دیالوگ چاپ و ذخیره PDF بومی اندروید از طریق WebView امن‌شده و PrintManager
    fun printReportHtml(context: Context, birdName: String, html: String): Boolean {
        val activity = context.findActivity()
        val uiContext: Context = activity ?: context
        val printManager = uiContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        if (activity != null && (activity.isFinishing || activity.isDestroyed)) return false

        val webView = WebView(uiContext).apply {
            settings.javaScriptEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.blockNetworkLoads = true
            @Suppress("DEPRECATION")
            settings.allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            settings.allowUniversalAccessFromFileURLs = false
        }
        webView.webViewClient = object : WebViewClient() {
            private var destroyed = false

            override fun onPageFinished(view: WebView?, url: String?) {
                if (destroyed) return
                val hostActivity = uiContext.findActivity()
                if (hostActivity != null && (hostActivity.isFinishing || hostActivity.isDestroyed)) {
                    destroyed = true
                    webView.destroy()
                    return
                }
                val jobName = "طوطی‌یار - گزارش $birdName"
                val delegate = webView.createPrintDocumentAdapter(jobName)
                val cleaningAdapter = object : PrintDocumentAdapter() {
                    override fun onStart() = delegate.onStart()

                    override fun onLayout(
                        oldAttributes: PrintAttributes?,
                        newAttributes: PrintAttributes?,
                        cancellationSignal: CancellationSignal?,
                        callback: LayoutResultCallback?,
                        extras: Bundle?
                    ) = delegate.onLayout(oldAttributes, newAttributes, cancellationSignal, callback, extras)

                    override fun onWrite(
                        pages: Array<out PageRange>?,
                        destination: ParcelFileDescriptor?,
                        cancellationSignal: CancellationSignal?,
                        callback: WriteResultCallback?
                    ) = delegate.onWrite(pages, destination, cancellationSignal, callback)

                    override fun onFinish() {
                        try {
                            delegate.onFinish()
                        } finally {
                            if (!destroyed) {
                                destroyed = true
                                webView.destroy()
                            }
                        }
                    }
                }
                val attrs = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                runCatching {
                    printManager.print(jobName, cleaningAdapter, attrs)
                }.onFailure {
                    if (!destroyed) {
                        destroyed = true
                        webView.destroy()
                    }
                }
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                if (!destroyed) {
                    destroyed = true
                    webView.destroy()
                }
                return true
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        return true
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
