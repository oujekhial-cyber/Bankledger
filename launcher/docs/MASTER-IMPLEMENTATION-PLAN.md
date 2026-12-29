# Fasa Launcher — گزارش فنی و برنامهٔ اجرای سند مرجع

## مبنای بررسی

این گزارش در پاسخ به سند MASTER DEVELOPMENT SPECIFICATION مالک، پس از بررسی مجدد سورس نوشته شده است. سند مالک مرجع محصول است؛ این فایل نگاشت اجرایی و وضعیت واقعی آن است، نه ادعای تکمیل محصول.

مبنای سورس: `e37693c`؛ انتشار امضاشدهٔ موفق: اجرای `52412813125`، خروجی `18098547734`. ۱۱ تست Python ابزارهای امضا موفق‌اند. تست‌های Android 12 قبلی، اثبات پوشش همهٔ نیازهای سند جدید نیستند. مدل گوشی، Android و نتیجهٔ نصب/ارتقای release روی گوشی مالک هنوز گزارش نشده است. قابلیت‌های باقی‌مانده با وجود ساخت موفق، تکمیل محسوب نمی‌شوند.

گزارش ریز اولیهٔ امکانات نیز در `deliverables/FasaLauncher-development-audit.md` موجود است؛ بخش امضای آن تاریخی است و وضعیت تازه در این گزارش و `UPDATES.md` ثبت می‌شود.

## ۱. ساختار و وابستگی‌های موجود

- دو ماژول Gradle: `app` دفتر حساب و `launcher` لانچر. دفتر حساب خارج از دامنهٔ تغییرات این فاز است.
- Native Kotlin و Compose؛ AGP 8.6.0، Kotlin/Compose plugin 2.0.20، Compose BOM 2024.09.00، Java 17.
- launcher: minSdk 24، compile/targetSdk 34. Android 12+ مبنای آزمون محصول جدید است؛ فعلاً برای قطع پشتیبانی نسخه‌های قدیمی minSdk را بی‌دلیل بالا نمی‌بریم. targetSdk انتشار فروشگاهی باید هنگام انتشار با الزام همان فروشگاه تطبیق داده شود.
- وضعیت با `mutableStateOf` داخل Store/Activity؛ ذخیره با SharedPreferences و JSON، نه MVVM/StateFlow/Room/DataStore.
- Material3، Activity Compose، Core KTX، ExifInterface؛ JUnit4 و org.json برای JVM و Compose UI/Espresso tooling برای دستگاه.
- میزبان واقعی AppWidgetHost، APIهای PackageManager و HOME role؛ Canvas/Compose برای افکت‌ها.
- Hilt، Room، WorkManager، Coil و OpenGL فعلاً وابستگی موجود نیستند. افزودن هم‌زمان آن‌ها بدون نیاز اثبات‌شده، معماری را بهتر نمی‌کند.

## ۲. نگاشت امکانات به سند ۲۵بخشی

معنی «موجود»: مسیر اجرایی در سورس دارد، نه تضمین کیفیت/پایداری روی همهٔ گوشی‌ها.

| حوزه | موجود | ناقص/نیازمند تکمیل | پیاده‌سازی‌نشده |
|---|---|---|---|
| Home | ۱ تا ۵ صفحه، میان‌بر، تغییر ترتیب، پوشه/تغییر نام/انتقال، ذخیره | شبکهٔ فعلی تعویض ترتیب است؛ Pager، سلول خالی، چیدمان افقی و ردیف مستقل لازم است | انتخاب گروهی، Undo/Redo، قفل سراسری، آیکون پوشه |
| Dock | — | باید به مدل مشترک جای‌گذاری و برخورد متصل شود | داک و تمام تنظیمات مستقل آن |
| Drawer | فهرست برنامه‌های launcher-visible، جستجو، گروه حروف، ریل الفبا، مخفی‌سازی | recent یعنی آخرین اجرا از همین لانچر؛ اندازه/ستون با Home مشترک؛ زبان کامل نیست | دسته‌بندی خودکار، مرتب‌سازی نصب/مصرف، پوشه، grid/list مستقل |
| Icon | آیکون اصلی، نگاشت appfilter آیکون‌پک، کش bitmap محدود | ماسک‌ها و adaptive shape کامل نیست؛ کش در Activity بارگذاری می‌شود | آیکون/نام مستقل، واردکردن آیکون سفارشی، مدیریت کامل کش |
| Widgets | AppWidget واقعی، bind/configure/cancel، حرکت/ابعاد/صفحه، lifecycle | پوشش provider/OEM و بازیابی ویجت روی دستگاه دیگر؛ ساعت/تاریخ داخلی ساده | مجموعهٔ کامل ساعت آنالوگ، هوا، موسیقی، یادداشت، یادآور، ترافیک |
| Design/Theme | ظاهر مرجع، کارت، آیکون اختصاصی، ۳ پالت، شفافیت/blur محدود | Design System پراکنده، تنظیمات غالباً فارسی و متن‌های hardcoded | Theme Studio، تم فایل‌دار، Material You کامل، فونت انتخابی، light/dark/auto کامل |
| Animation | انیمیشن/رندر Compose موجود | سیاست مشترک lifecycle/reduced motion/سرعت لازم است | موتور مستقل مشترک، عمق/مورف/shared transition کامل |
| Weather | شش حالت دستی rain/snow/sunny/lightning/storm/fog؛ برخورد باران با bounds عناصر؛ ذرات تعاملی | طبیعی‌بودن، تجمع برف، کیفیت تطبیقی، پوشش سطوح/مصرف نیاز به تکمیل و اندازه‌گیری دارد | شبکهٔ هوا، شهر، cache/آخرین دریافت، cloud مستقل، dawn/dusk، mixed، autumn leaves |
| Smart Panel | ساعت و تاریخ پایه در Home | معادل پنل هوشمند مستقل نیست | پنل، پیش‌بینی، مخاطبین، کنترل موسیقی، ترافیک، پیشنهاد زمانی |
| Gestures | بالا/پایین/دوبار/نگه‌داشتن با عملیات محدود | حل تداخل با ویجت، حساسیت و accessibility باید آزموده شود | دو انگشتی، خاموشی امن با رضایت/API مجاز |
| Search/Voice | جستجوی برنامه فارسی/انگلیسی پایه | normalization و نتایج/پیشنهادها باید غنی شود | مخاطب/تنظیمات/وب/صدا، فرمان فارسی، TTS و مدیریت جلسه |
| Notifications | — | نیازمند تفکیک اعلان فعال از unread واقعی | listener، badge، تنظیم per-app، توضیح رضایت |
| Privacy | sandbox، backup محدود و بدون widget token | threat model و کنترل دسترسی launcher-level لازم است | قفل/PIN/biometric، پوشه خصوصی، backup رمزگذاری‌شدهٔ کاربر، حذف داده |
| Settings | دسته‌ها و کنترل‌های واقعی فعلی، reset/import/export | توضیح، preview، undo، responsive و ترجمهٔ کامل لازم است | دسته‌های مربوط به ماژول‌های غایب؛ قبل از عملکرد واقعی دکمه نمی‌سازیم |
| Storage | ذخیرهٔ تنظیمات JSON v1، صفحات/پوشه‌ها/ویجت‌ها در prefs جدا | مدل workspace نسخه ندارد؛ migration/validation مستقل و تست‌پذیر نیست | تراکنش چندمخزنی، چند backup، snapshot/history، recovery جامع |
| Android | HOME role، اجرای برنامه، widget، wallpaper انتخابی، status bar محدود | orientation و رفتار OEM، live wallpaper و shortcuts نیازمند بررسی/تکمیل | App Shortcuts کامل و یکپارچگی‌های حساس جدید |
| Performance/A11y | lifecycle ویجت و بخشی از افکت/صرفه‌جویی | benchmark و TalkBack/large font/reduced motion جامع نشده | کیفیت تطبیقی مستند و اندازه‌گیری RAM/thermal/battery چنددستگاهی |
| Onboarding | درخواست پیش‌فرض‌شدن Home | به‌جای تجربهٔ مرحله‌ای، مسیر فعلی محدود است | انتخاب زبان/تم/داک/شهر و skip flow |
| Release | ID ثابت، keystore مالک، Secret و pin گواهی، release موفق | ارتقای A→B روی گوشی و چک حفظ داده/ویجت باز است | پذیرش نهایی چنددستگاهی و انتشار بازار/مایکت/Play |

## ۳. مسائل معماری و فنی

1. coupling: state، ذخیره، UI و domain در یک package و بعضاً یک کلاس ترکیب شده‌اند. ابتدا قرارداد/model خالص استخراج می‌شود؛ تقسیم فوری به ۱۷ Gradle module هزینهٔ build و پیچیدگی بی‌فایده دارد.
2. WorkspaceStore صفحات، تخصیص‌ها و پوشه‌ها را جدا parse می‌کند و ورودی import نسخه ندارد. تغییر state پیش از اعتبارسنجی کامل می‌تواند import ناقص ایجاد کند. اولین برش فاز یک روی این مرز است.
3. ذخیرهٔ تنظیمات، workspace و widget prefs تراکنش واحد ندارند. اصلاح اعتبارسنجی قبل از اعمال، جای crash-safe transaction کامل را نمی‌گیرد.
4. Home ترتیب لیست را با مختصات شبکه اشتباه می‌گیرد؛ قبل از Dock/drag بین ظرف‌ها به مدل Item/Container/Cell/Span و سیاست collision نیاز داریم.
5. بارگذاری اپ/bitmap و مسئولیت‌های متعدد MainActivity باید با repository/cache و scope مشخص جدا شود؛ اندازه‌گیری قبل از تغییر موتور رندر الزامی است.
6. متن‌ها hardcoded و RTL برخی اجزا ویژهٔ طرح مرجع است؛ دو زبان واقعی با resources و تست semantics نیاز است، نه ترجمهٔ چند عنوان.
7. schema backup فاقد widget-token است؛ این تصمیم امنیتی درست است. برای انتقال بین گوشی‌ها descriptor لازم است، نه کپی ID میزبان.
8. APK debug جای release مالک نیست. درخواست debug سند با artifact مجزا و برچسب تستی حل می‌شود؛ fallback debug برای انتشار دوباره فعال نمی‌شود.

## ۴. معماری هدف و قراردادها

- لایهٔ domain/model بدون Context: WorkspaceSnapshot، ItemId، Container، GridSpec، LayoutPolicy، فرمان تغییر و نتیجهٔ معتبر/خطا.
- data: repository واحد workspace با schema و migration؛ adapter فعلی SharedPreferences حفظ می‌شود تا مهاجرت اتمیک طراحی و تست شود.
- presentation: ViewModel/StateFlow برای screen state و effectهای یک‌باره؛ Compose فقط نمایش و ارسال intent.
- weather: surface registry مشترک Home/Dock/Widget با هندسهٔ screen-space و حذف lifecycle-aware؛ هواشناسی داده‌ای از renderer مستقل.
- settings/theme: tokenهای مرجع موجود ابتدا استخراج، نه رنگ/طرح تازهٔ تأییدنشده؛ پیکربندی immutable، preview و commit/cancel مشخص.
- ماژول‌ها ابتدا boundary منطقی/test target؛ جداسازی Gradle در صورت نیاز dependency direction. `app/` مالی دست‌نخورده.

## ۵. ترتیب اجرا، برآورد و پذیرش

برآوردها «روز کاری مهندسی متمرکز» برای یک توسعه‌دهنده‌اند، نه وعدهٔ تاریخ یا زمان اجرای ایجنت؛ آزمون دستگاه، طراحی تأییدشده و دسترسی سرویس می‌تواند آن‌ها را افزایش دهد. جمع اولیه حدود ۹۰–۱۵۱ روز، با عدم‌قطعیت بالا است؛ کاربرگ/آزمون OEM و انتشار جداگانه زمان می‌خواهد.

| فاز | زمان تقریبی | پیچیدگی | وابستگی/شرط پذیرش |
|---|---|---|---|
| ۰ امضا/مهاجرت | ۱–۳ روز + اقدام مالک | متوسط | build موفق داریم؛ A→B بدون حذف، حفظ پوشه/تنظیم/ویجت و reboot هنوز باز |
| ۱ هسته | ۱۵–۲۵ روز | زیاد | schema/migration → شبکه و container → Home/Dock/Drawer/Icon؛ تست پوشه، slot، persistence و import قدیمی؛ APK قابل build در هر برش |
| ۲ طراحی/شخصی‌سازی | ۱۵–۲۵ روز | زیاد | token/RTL/LTR، settings مستقل، widgets، Theme Studio واقعی با preview/cancel و round-trip |
| ۳ انیمیشن | ۸–۱۵ روز | زیاد | lifecycle و reduced motion، page/folder/drag؛ frame timing روی 60/90/120Hz نه فقط emulator |
| ۴ هوا | ۱۵–۲۵ روز | بسیار زیاد | surface registry، ذرات و کیفیت، API شهر/cache؛ جابه‌جایی/حذف سطح و stop هنگام screen-off؛ آزمون توان |
| ۵ هوشمندی | ۱۲–۲۰ روز | زیاد | مجوزهای مستقل، ارائه‌دهنده هوا/صدا، panel/search محلی؛ denial/offline/cancel واقعی |
| ۶ امنیت/بهینه‌سازی | ۱۰–۱۸ روز | بسیار زیاد | Android Keystore/Biometric، backup schema، profile؛ آزمون بازیابی و حذف داده، بدون ادعای قفل سیستمی |
| ۷ QA/انتشار | ۱۵–۲۳ روز | زیاد | ماتریس OEM/API، soak، accessibility، نصب/upgrade و release checklist؛ بدون خطای بحرانی |

هر قابلیت یکی از وضعیت‌های planned / implementing / unit-tested / device-tested / accepted دارد. Build سبز مساوی accepted نیست. معیار کلی: حفظ داده، عملکرد واقعی، اجازهٔ اختیاری، مسیر انصراف/خطا، RTL/LTR و نبود regression. هیچ ماژول کامل صرفاً با اضافه‌شدن UI اعلام نمی‌شود.

## ۶. وابستگی‌های موردنیاز و سیاست افزودن

- اکنون: استفاده از org.json و JUnit موجود برای مدل/codec؛ بدون dependency تازه در برش اول.
- ViewModel/StateFlow و DataStore برای تنظیمات پس از تعریف migration. Room فقط وقتی layout/query/history نیاز واقعی پیدا کند؛ migration آن با fixture نسخهٔ قبلی.
- WorkManager برای refresh قابل‌تعویق هوا، نه رندر پیوسته. HTTP client و API معتبر پس از انتخاب سرویس، شرایط استفاده، پوشش ایران، هزینه و محرمانگی.
- AndroidX Biometric/Keystore برای حفاظت محلی؛ Contacts/UsageStats/NotificationListener/MediaSession/SpeechRecognizer فقط با رضایت جداگانه و denial path.
- Coil در صورت نیاز thumbnail/cache سفارشی؛ Hilt برای graph پیچیدهٔ واقعی؛ OpenGL تنها پس از profile و اثبات محدودیت Canvas. نسخهٔ جدید هیچ کتابخانه‌ای بدون بررسی سازگاری AGP/Kotlin/SDK اضافه نمی‌شود.
- Macrobenchmark/FrameMetrics، profiler، StrictMode و ابزارهای accessibility برای اندازه‌گیری؛ نتایج گوشی باید با مدل/API/refresh rate و سناریو ثبت شوند.

## ۷. ریسک‌ها و حدود اندروید

- با کلید تازه، ارتقای نصب قدیمیِ دارای امضای دیگر ممکن نیست؛ حذف فقط بعد از پشتیبان و تصمیم آگاهانهٔ مالک.
- launcher-level lock مانع اجرای اپ از اعلان، تنظیمات، deep link یا لانچر دیگر نیست؛ آن را قفل سراسری معرفی نمی‌کنیم. lockscreen اندروید دور زده نمی‌شود.
- unread واقعی همهٔ پیام‌رسان‌ها از notification count قابل استخراج نیست. SMS/call permissions و سیاست فروشگاه محدودند.
- رفتار Recents و app-return animation در لانچر شخص ثالث کاملاً قابل‌کنترل نیست؛ وابسته به OEM/سیستم است.
- widget binding بین نصب/گوشی قابل انتقال مستقیم نیست؛ کاربر باید مجوز اتصال مجدد بدهد.
- باران/برف شبیه‌سازی گرافیکی تعاملی است، نه ادعای CFD یا فیزیک واقعی؛ کیفیت واقع‌گرایی نیازمند تأیید بصری مالک است.
- API هوا/صوت اینترنت و پوشش فارسی/ایران و مجوزها تضمین‌شده نیست؛ manual city و حالت آفلاین باید کاربردی بمانند.
- 120fps و مصرف پایین بدون دستگاه واقعی/اندازه‌گیری قابل وعده نیست. سنجش GPU/گرما/باتری جزو پذیرش است.
- وضعیت دسترسی GitHub: push و check annotations در دسترس، مدیریت Secret/dispatch با 403 و دانلود کامل log با خطای شبکه؛ diagnostics عمومی از annotations خوانده می‌شود. اطلاعات محرمانه وارد log نمی‌شود.

## ۸. اولین برش فاز اول — آغاز پس از ارائهٔ گزارش

دامنه: استخراج codec مستقل و نسخه‌دار workspace، حفظ import نسخهٔ بدون schema، رد نسخهٔ آینده قبل از تغییر state، یکسان‌سازی اعتبارسنجی local/import، جلوگیری از عضویت تکراری در پوشه و حفظ حذف widget assignment در export قابل‌انتقال. بدون تغییر طراحی و بدون دست‌زدن به دفتر حساب.

پذیرش واحد: round-trip، fixture قدیمی، محدوده‌ها، تکرار folder/member، نسخهٔ ناشناخته و export بدون widget ID. پذیرش دستگاه بعدی: import قدیمی، restart، ایجاد/انتقال پوشه و نصب A→B. این برش به معنای تکمیل فاز یک یا تراکنش crash-safe چندمخزنی نیست.

### ثبت آغاز اجرا

برش ۱٫۱ در سورس آغاز شد: `WorkspaceCodec.kt` مدل/codec خالص را جدا می‌کند؛ WorkspaceStore از همان مرز برای خواندن local و import استفاده می‌کند. هنگام انتخاب backup، نسخهٔ workspace پیش از نمایش تأیید/اعمال تنظیمات بررسی می‌شود. ۹ تست JVM جدید نوشته شده است. اجرای آن‌ها و build باید در CI تأیید شود؛ Java/Gradle محلی در این محیط موجود نیست. تست A→B و مصرف دستگاه هنوز انجام نشده‌اند. UI جدید یا کنترل نمایشی اضافه نشده است.

## ادامهٔ فاز اول — برش ۱٫۲: داک پایه

- نتیجهٔ مرحلهٔ قبل: build/lint/JVM و release در اجرای `52414943242` و آزمون Android 12 در `52414943206` موفق شدند. این نتیجه جای پذیرش upgrade روی گوشی مالک نیست.
- داک پایه با ترتیب مستقل از Home، حداکثر ۱۲ میان‌بر، اسکرول افقی، بازکردن اپ، منوی نگه‌داشتن برای افزودن/برداشتن و جابه‌جایی قبلی/بعدی پیاده می‌شود.
- افزودن از منوی برنامه در Home یا Drawer است. حذف از داک نه برنامه را uninstall می‌کند و نه میان‌بر Home را حذف می‌کند. مخفی‌کردن برنامه از لانچر آن را از داک هم برمی‌دارد.
- پس از افزودن اولین میان‌بر، داک پایین Home و مستقل از صفحه نمایش داده می‌شود؛ خالی که باشد UI جدید تحمیل نمی‌شود. رنگ/کارت از توکن‌های فعلی می‌آید؛ پنل و رنگ جدید طراحی نشده است.
- مدل DockLayout بدون Android است؛ ورودی محدود/یکتا، reorder بدون overflow، نگهداری دادهٔ اپ موقتاً ناموجود و export/import بررسی می‌شوند. فیلد اختیاری `dock` در schema v1، backup قدیمی را با داک خالی می‌خواند.
- سطوح برخورد مستقل `home:dock:` هستند تا یک برنامهٔ مشترک در Home و Dock سطح دیگری را حذف نکند. محدودسازی سطوح به viewport اسکرول همچنان نیازمند تکمیل عمومی renderer است.
- شش تست JVM و یک سناریوی دستگاه برای persistence/recreate/removal و حفظ Home نوشته شده‌اند؛ نتیجهٔ CI جداگانه ثبت می‌شود.
- این برش داک کامل نیست: grid/cell مشترک، Drag & Drop بین ظرف‌ها، پوشه در داک، چندردیفه، ابعاد/blur مستقل و auto-hide در مراحل بعدند. ترتیب فعلاً با کنترل واقعی قبلی/بعدی تغییر می‌کند؛ ادعای snap-grid آزاد نمی‌شود.
