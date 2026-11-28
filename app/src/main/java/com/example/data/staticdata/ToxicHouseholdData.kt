package com.example.data.staticdata

import com.example.data.model.FoodStatus
import com.example.data.model.ToxicHazard

// پایگاه خطرات رایج محیط خانه برای طوطی‌ها
object ToxicHouseholdData {
    val all: List<ToxicHazard> = listOf(
        ToxicHazard(
            id = "teflon",
            titleFa = "ظروف نچسب تفلون (PTFE / PFOA)",
            severity = FoodStatus.TOXIC,
            description = "داغ شدن قابلمه و ماهیتابه تفلون، سینی فر نچسب، سشوار یا اتوی دارای روکش تفلون گاز بی‌بوی PTFE آزاد می‌کند که طی چند دقیقه باعث خفگی و مرگ حاد پرنده می‌شود.",
            prevention = "هنگام آشپزی با تفلون پرنده را در اتاقی کاملاً جدا با پنجره باز نگه دارید و در کل از ظروف استیل، چدن یا شیشه‌ای استفاده کنید."
        ),
        ToxicHazard(
            id = "candles_sprays",
            titleFa = "شمع معطر، عود، عطر و اسپری خوشبوکننده",
            severity = FoodStatus.TOXIC,
            description = "کیسه‌های هوایی پرندگان بسیار حساس‌اند. ذرات معلق شمع پارافینی، عود، ادکلن، اسپری حشره‌کش و تافت مو فوراً به ریه آسیب می‌زند.",
            prevention = "در فضای زندگی طوطی هرگز شمع، عود یا اسپری استفاده نکنید."
        ),
        ToxicHazard(
            id = "cigarette_smoke",
            titleFa = "دود سیگار، قلیان و ویپ",
            severity = FoodStatus.TOXIC,
            description = "نیکوتین و دود تنباکو عامل عفونت‌های مزمن تنفسی، آسم پرنده و التهاب پوست و پا (وقتی دود روی دست شما می‌نشیند) است.",
            prevention = "در خانه دخانیات مصرف نکنید و پیش از تماس با پرنده دست و لباس را تمیز کنید."
        ),
        ToxicHazard(
            id = "heavy_metals",
            titleFa = "فلزات سمی (سرب، روی و مس)",
            severity = FoodStatus.TOXIC,
            description = "جویدن میله‌های زنگ‌زده، زنجیرهای گالوانیزه، وزنه‌های پرده، رنگ‌های قدیمی یا لحیم باعث مسمومیت شدید عصبی و تشنج می‌شود.",
            prevention = "فقط از قفس و قفل‌های استیل ضدزنگ (Stainless Steel) یا برنجی استاندارد استفاده کنید."
        ),
        ToxicHazard(
            id = "house_plants",
            titleFa = "گیاهان آپارتمانی سمی",
            severity = FoodStatus.TOXIC,
            description = "گیاهانی مثل دیفن‌باخیا، فیلودندرون، پوتوس، سانسوریا، لیلی، آلوئه‌ورا، خرزهره و سیکاس برای پرنده سمی‌اند.",
            prevention = "هنگام پرواز آزاد پرنده، دسترسی به گلدان‌های سمی را کاملاً ببندید."
        ),
        ToxicHazard(
            id = "electrical_wires",
            titleFa = "سیم‌های برق و شارژرها",
            severity = FoodStatus.TOXIC,
            description = "طوطی‌ها عاشق جویدن روکش لاستیکی سیم‌ها هستند که خطر برق‌گرفتگی و سوختگی شدید منقار دارد.",
            prevention = "سیم‌ها را با محافظ بپوشانید و هنگام آزادی پرنده نظارت مستقیم داشته باشید."
        ),
        ToxicHazard(
            id = "boiling_water",
            titleFa = "قابلمه داغ، روغن و ظرف آب پر",
            severity = FoodStatus.TOXIC,
            description = "پرنده ممکن است به سمت آشپزخانه پرواز کرده و داخل قابلمه داغ، سینک ظرفشویی پر از کف یا سطل آب بیفتد.",
            prevention = "درِ آشپزخانه را هنگام پخت‌وپز ببندید و درِ توالت و سطل‌ها را بسته نگه دارید."
        ),
        ToxicHazard(
            id = "ceiling_fan",
            titleFa = "پنکه سقفی و رومیزی روشن",
            severity = FoodStatus.TOXIC,
            description = "برخورد پرنده در حال پرواز با پره‌های پنکه منجر به شکستگی مرگبار یا ضربه مغزی می‌شود.",
            prevention = "پیش از باز کردن درِ قفس، تمام پنکه‌ها را خاموش کنید."
        ),
        ToxicHazard(
            id = "glass_windows",
            titleFa = "شیشه و آینه بدون پوشش",
            severity = FoodStatus.CAUTION,
            description = "طوطی شیشه شفاف و آینه را مسیر باز می‌پندارد و با سرعت به آن برخورد می‌کند.",
            prevention = "پرده توری نازک بکشید یا برچسب روی شیشه بزنید و پرنده را با شیشه‌ها آشنا کنید."
        ),
        ToxicHazard(
            id = "cleaners",
            titleFa = "مواد شوینده قوی (وایتکس، جوهرنمک، شیشه‌پاک‌کن)",
            severity = FoodStatus.TOXIC,
            description = "بخار آمونیاک و کلر می‌تواند باعث سوختگی مخاط تنفسی پرنده شود.",
            prevention = "قفس را فقط با آب گرم و سرکه سفید رقیق یا ضدعفونی‌کننده مخصوص پرندگان بشویید."
        ),
        ToxicHazard(
            id = "other_pets",
            titleFa = "تماس با گربه، سگ و همستر",
            severity = FoodStatus.TOXIC,
            description = "بزاق گربه و سگ حاوی باکتری پاستورلا است که حتی از یک خراش سطحی باعث عفونت خون کشنده در پرنده می‌شود.",
            prevention = "هرگز پرنده و حیوانات شکارچی را بدون حائل مطمئن کنار هم قرار ندهید."
        ),
        ToxicHazard(
            id = "open_doors",
            titleFa = "پنجره و درهای بدون توری",
            severity = FoodStatus.CAUTION,
            description = "حتی پرنده‌ای که بال‌هایش کوتاه شده با یک وزش باد می‌تواند از پنجره بیرون رفته و گم شود.",
            prevention = "پیش از باز کردن قفس، از بسته بودن درها و وجود توری محکم مطمئن شوید."
        )
    )
}
