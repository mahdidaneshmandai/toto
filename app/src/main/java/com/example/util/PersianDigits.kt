package com.example.util

// ابزارهای تبدیل ارقام فارسی و انگلیسی برای نمایش و ورودی‌های کاربر
object PersianDigits {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    // تبدیل تمام ارقام لاتین متن به ارقام فارسی
    fun toFa(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch in '0'..'9' -> sb.append(persianDigits[ch - '0'])
                ch in '٠'..'٩' -> sb.append(persianDigits[ch - '٠'])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    // تبدیل عدد صحیح به رشته با ارقام فارسی
    fun toFa(number: Int): String = toFa(number.toString())

    // تبدیل عدد اعشاری به رشته فارسی با جداکننده دلخواه
    fun toFa(number: Double, decimals: Int = 1): String {
        val formatted = if (decimals <= 0) {
            number.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.${decimals}f", number)
                .trimEnd('0')
                .trimEnd('.')
        }
        return toFa(formatted.replace('.', '٫'))
    }

    // فرمت‌دهی عدد با جداکننده هزارگان و ارقام فارسی
    fun formatFaNumber(number: Int): String = formatFaNumber(number.toLong())

    fun formatFaNumber(number: Long): String {
        val raw = java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(number)
        return toFa(raw.replace(',', '٬'))
    }

    // نرمال‌سازی ارقام فارسی و عربی به لاتین برای پردازش و ذخیره‌سازی
    fun toEn(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
                ch in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                ch == '٫' || ch == '،' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
