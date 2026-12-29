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

### نتیجهٔ تأیید برش ۱٫۲

کد `7da0752`: اجرای build/lint/JVM/release با شناسهٔ `52450223086` و اجرای Android 12 با شناسهٔ `52450223045` هر دو موفق شدند؛ سناریوی جدید داک نیز در مجموعهٔ دستگاه است. APK با گواهی ثابت artifact `18114343073` و شواهد آزمون artifact `18115881072` هستند. وضعیت: unit-tested و emulator-tested؛ پذیرش بصری، upgrade روی گوشی مالک، پوشش OEM و اندازه‌گیری مصرف هنوز بازند. اثر این برش بر مالی صفر است؛ ماژول `app/` تغییر نکرد.

راهنمای آزمون مالک: روی برنامه در Drawer نگه دارید → «افزودن میان‌بر به داک» → Home؛ سپس نگه‌داشتن روی آیکون داک و «قبلی/بعدی در داک» یا «برداشتن از داک». بعد از بازکردن مجدد/راه‌اندازی گوشی ترتیب باید بماند. این کارها برنامه را حذف نمی‌کنند. برای نسخهٔ نصب‌شده با کلید تازه، نصب این APK باید Update باشد؛ نصب قدیمیِ کلید متفاوت همچنان مسیر مهاجرت جداگانه دارد.

## برش ۱٫۳ — تنظیمات مستقل و پیش‌نمایش داک

- DockSettings مستقل و محدودشده به schema تنظیمات اضافه شد؛ backup قدیمی defaults می‌گیرد و دادهٔ جدید در JSON موجود ذخیره می‌شود. میان‌برها همچنان در workspace مستقل‌اند.
- دستهٔ واقعی «داک» در تنظیمات: نمایش/مخفی‌سازی بدون حذف، ۱ تا ۳ ردیف، ابعاد آیکون/کارت، فاصله، عرض نسبی، opacity و گوشه. تنظیمات Home/Drawer تغییر نمی‌کنند.
- همان DockBar با همان توکن/رنگ و میان‌برهای واقعی برای پیش‌نمایش زنده استفاده می‌شود؛ registry پیش‌نمایش از آب‌وهوا جداست. اپ از پیش‌نمایش هم باز می‌شود و long-press منوی واقعی دارد؛ دادهٔ نمونهٔ جعلی نداریم.
- اعمال بلافاصله و ذخیرهٔ خودکار است؛ preview موقت با Apply/Cancel یا Undo هنوز ادعا نمی‌شود. بازنشانی ظاهر داک فقط DockSettings را reset می‌کند و محتوا/سایر تنظیمات باقی می‌مانند.
- ترتیب چندردیفه ستونی است: از بالا به پایین، سپس ستون بعد؛ اسکرول افقی محفوظ. اپ‌های موقتاً unavailable از ذخیره حذف نمی‌شوند.
- ۵ تست JVM و یک آزمون Android 12 برای preview، تغییر ردیف، مخفی‌سازی بدون حذف و recreate نوشته شد. نتایج CI پس از اجرا ثبت می‌شود.
- باز: Drag & Drop، folder-in-dock، grid/cell مشترک، blur پس‌زمینهٔ مستقل، auto-hide، Undo و آزمون دستگاه واقعی/مصرف. این برش به معنی تکمیل فاز اول نیست.

### نتیجهٔ تأیید برش ۱٫۳

کد `316e615`: اجرای `52452056885` شامل JVM/lint/build و انتشار با گواهی ثابت موفق شد؛ artifact APK برابر `18116661422` است. اجرای دستگاه Android 12 با شناسهٔ `52452056798` نیز موفق است؛ artifact شواهد `18114489676` شامل تست‌ها و captureها است. سناریوی جدید تنظیمات داک در این مجموعه اجرا شد. پذیرش فعلاً unit-tested و emulator-tested است؛ مقایسهٔ بصری توسط مالک، تست upgrade گوشی و اندازه‌گیری باتری/حرارت هنوز باز هستند.

راهنمای مالک: تنظیمات → «داک». ابتدا حداقل یک میان‌بر با long-press از Drawer به داک اضافه شود. تنظیم تعداد ردیف یا ابعاد باید همان لحظه در پیش‌نمایش واقعی منعکس شود؛ خاموش‌کردن «نمایش داک» محتوا را حفظ می‌کند. بازنشانی ظاهر فقط تنظیمات همین بخش را برمی‌گرداند.

## تصمیم تحویل ماژولی و داک یکپارچهٔ ۰.۱۰

مالک تحویل‌های خرد و APK برای هر کنترل را رد کرد؛ از این مرحله داک به‌صورت یک بخش منسجم با آزمون داخلی تکمیل می‌شود و تا جمع‌بندی آن توسعهٔ مستقل Drawer یا موتور انیمیشن شروع نمی‌شود. شرح کامل رفتارها، محدودیت‌ها و چک‌لیست در `DOCK.md` است؛ وضعیت‌های «باقی‌مانده» در برش‌های قبلی تاریخی‌اند و باید با جدول این سند جدید خوانده شوند.

علاوه بر تنظیمات قبلی: مدل پوشه و cover، مدیریت چندتایی، Drag/انتقال Home↔Dock، اسکرول لبه، انیمیشن جایگاه/مخفی‌سازی، auto-hide، قفل چیدمان، لایهٔ شیشه‌ای از والپیپر داخلی، واگرد/ازنو محتوای نشست، منابع فارسی/انگلیسی اختصاصی داک، سطوح clip‌شده و replay انتقال/بازیابی پیاده شده‌اند. schema workspace به v2 با مهاجرت v1 ارتقا یافته و بودجهٔ متقارن backup برابر ۱MiB است.

این کار نه ارتقای فیزیکی سیالات، نه دوزبانگی کامل کل لانچر، نه benchmark مصرف و نه پذیرش گوشی مالک محسوب می‌شود. ماتریس دقیق آزمون و نتایج CI نهایی در گزارش داک ثبت می‌شود. شمارهٔ نمایشی نسخه `0.10.0-fasa` و ID/کلید انتشار همان قبلی است.

### نتیجهٔ نهایی تحویل داک یکپارچه

Release/JVM/lint: `52458163927` موفق؛ Android 12: `52461603883` موفق با ۱۹ تست و صفر خطا. APK `18119085919` مربوط به نسخهٔ ۰.۱۰ و همان کلید ثابت است. جزئیات دامنه/پذیرش و محدودیت‌ها در `DOCK.md` ثبت شد. نتیجهٔ لغوشدهٔ یک دور قبلی، موفق فرض نشد و پس از تشخیص‌پذیرکردن مراحل، آزمون کامل تکرار شد. وضعیت بعدی: پذیرش داک روی گوشی مالک، نه شروع Drawer.


## Integrated Drawer 0.11 — tested implementation, owner acceptance open

Drawer now has independent migrated/persisted settings, responsive grid/list, normalized Persian/English search, metadata categories, name/install/local recent/frequent sorts, explicit folder management, fa/en body localization and motion-respecting page duration. Existing AppCard/rail/Home/Dock infrastructure is retained. Exact scope, evidence and limitations: [DRAWER.md](DRAWER.md).

Source85214b7: Build52471735480 SUCCESS; API3152471735413 SUCCESS, 21 tests with zero failures/errors and all capture/reinstall phases completed. This is not full phase1/MASTER acceptance. Physical-device upgrade, active-motion/TalkBack/OEM/performance acceptance remains open; picker folder management is not drag/drop folder management. No financial app changes.


## Drawer folder completion 0.11.1 — latest status

Source `bfa06b0` completes the prior picker-only limitation with real app→folder and app→app grouping, folder/member drag ordering, dialog extraction to the drawer, root-owned edge-scroll gestures and button alternatives. Hidden/missing members and full/stale destinations have non-destructive handling; folder order persists in existing settings backup. See [DRAWER.md](DRAWER.md) for use, architecture, intermediate failure/fix and exact limits.

Build `52476104650` SUCCESS; API31 `52476104626` SUCCESS with **26 tests, zero failures/errors**, all capture/reinstall phases complete. This supersedes the earlier statement that drawer folder management is picker-only. It does not establish physical-device acceptance or complete all remaining MASTER sections. Financial `app/`, permanent signing identity and application ID remain unchanged.


## Paired delivery rule and 0.12.0 — Icon + UI Motion

Owner now requests **two scoped modules per user-facing delivery**, internally tested together and delivered in one APK. This does not redefine the multi-week MASTER phases as completed merely because two modules ship. Continue to state implemented/tested/owner-accepted separately and avoid one APK per tiny control.

This pair adds portable per-app icon/name overrides, original-name search, global raster masks and bounded bitmap cache; plus persisted shared UI-motion policy, scene/press/folder-entry/Dock integrations and preview/reset. Pre-code architecture review, exact scope, use, backup privacy, budgets and limitations are in [ICONS-MOTION.md](ICONS-MOTION.md).

Source `2debb42`: Build `52478758826` SUCCESS, API31 `52478758906` SUCCESS with **30 tests, zero failures/errors**, all capture/reinstall phases complete. Both modules share release `0.12.0-fasa`; financial module/signing identity remain unchanged. Active-motion visuals, OS app/Recents control, broader weather motion policy, full adaptive-icon layers, physical-device upgrade and performance acceptance are not established. Full MASTER remains incomplete.


## Paired 0.13.0 delivery — Home management + local note widgets

Source `b37e8f0` adds a Home layout lock, validated multi-shortcut selection/page/folder/group/removal operations committed through the existing replayable journal, and real editable launcher-local note widgets with page/size/order controls and weather surfaces. Settings reset deliberately preserves notes; confirmed backup restoration explicitly warns about replacing/clearing current notes. This is not a security lock or an Android AppWidget note provider. Pre-code architecture review, guide, budgets/privacy and exact limits: [HOME-NOTES.md](HOME-NOTES.md).

Build `52482890043` SUCCESS; API31 `52482890042` SUCCESS, **36 tests, zero failures/errors**, all capture/reinstall phases complete. Eleven new JVM policy cases and six new device cases supplement existing regressions. Both modules ship together as `0.13.0-fasa`; financial module/application ID/permanent signing identity are unchanged.

Full Home free-cell grid/history, remaining built-in widgets, full MASTER acceptance, owner-device upgrade/OEM/a11y/active-motion and physical performance acceptance remain open. Continue the owner's rule: two scoped modules per coherent user-facing delivery, not tiny separate APKs or unverified claims of completing whole MASTER phases.

## Paired 0.14.0 — guarded Home history + internal clock/date; requested Dock correction

Source `b18551d` adds 20-step session history for journaled bulk Home operations/last-page deletion, preserving newer note text/icons and refusing incompatible structural replay. The internal clock/date now has digital/analog presentation, ICU Persian/Gregorian calendar, language/timezone controls and a lifecycle-aware ticker. This is not universal Home history, an alarm suite or an exported clock AppWidget.

The owner-requested Dock preset is one horizontal row/five visible slots, bottom-centered, with responsive full touch targets, centered short rows and retained scrollable overflow. Old geometry migrates once without removing stored items. Device orientation remains automatic; no arbitrary apps are selected.

Build `52486080501` SUCCESS; API31 `52486080477` SUCCESS, **41 tests, zero failures/errors**, all capture/reinstall phases complete. Both scoped modules and the Dock correction share release `0.14.0-fasa`. Architecture-before-code record, usage, evidence and exact limits: [HISTORY-CLOCK.md](HISTORY-CLOCK.md). Financial app/signing identity remain unchanged; full MASTER and physical-device/OEM/a11y/performance acceptance remain open.

### Joint phases 1–4 internal program (2026-12-10)

Owner selected the actual first four phases together, then approved selectable offline/manual and Open-Meteo/manual-city sources, with manual effect selection active for testing. Architecture, remaining full-phase gates and implementation/evidence are tracked in [PHASES-1-4.md](PHASES-1-4.md). Internal source `3bf792c` adds optional empty-cell shortcut placement with journal/session undo, typography/palette preview/cancel, shared placement fade, bounded weather simulation and opt-in current-condition service/cache. Build 52493299372 and API31 52493299436 passed (45 device tests, zero failures/errors). This is dependency work, **not completion of four MASTER phases**, not a new public release; live provider and physical acceptance remain open.

### برنامهٔ مشترک همهٔ باقی‌مانده‌ها — گام داخلی بعدی

در پاسخ به درخواست اجرای یک‌جای باقی مراحل، دامنهٔ برنامه به تمام دروازه‌های باز سند گسترش یافت؛ جزئیات معماری قبل از کد و شواهد در [REMAINING-PROGRAM.md](REMAINING-PROGRAM.md) و ماتریس پذیرش در [RELEASE-GATES.md](RELEASE-GATES.md) است. سورس `29094c4` پنل محلی، جست‌وجوی واقعی برنامه/تنظیم/یادداشت با رضایت جست‌وجوی متن، پیش‌بینی روزانهٔ شهر، پشتیبان رمزگذاری‌شدهٔ اختیاری و حذف تاریخچهٔ اجرا را اضافه می‌کند. Build **52496331550** و API31 **52496331672** موفق‌اند؛ **۴۹ تست دستگاه، صفر خطا**. این گام به معنی تکمیل کل فازهای ۱ تا ۷ یا انتشار نهایی نیست. همهٔ گیت‌های کدنویسی باز، سرویس واقعی و پذیرش فیزیکی/فروشگاهی صریحاً ثبت شده‌اند.

### انتشار یکپارچهٔ ۰٫۱۵ — تعامل مستقیم داک و انتقال از فهرست

سورس `398e97b`: نگه‌داشتن/کشیدن مستقیم داک بدون ورود به ویرایش؛ هدف‌های واقعی خانه/داک برای کشیدن معمول فهرست؛ حفظ منو با نگه‌داشتنِ بدون جابه‌جایی؛ رد افزودن به داک پر با ظرفیت پیش‌فرض ۵ بدون حذف overflow قدیمی؛ اسکرول لبهٔ وابسته به زمان/vsync و لغو چندانگشتی بالای پیش‌نمایش شناور. اعتبارسنجی مسیرهای افزودن و قفل در مدل خالص و مرز ثبت حفظ شده است. Build **52506982198 SUCCESS**، API31 **52506982219 SUCCESS**، **۵۶ تست، صفر خطا**. APK امضاشده **18139301005**؛ شواهد **18139685444**. جزئیات و پذیرش فیزیکی باز در [TOUCH-TRANSFERS.md](TOUCH-TRANSFERS.md). این انتشار قابلیت‌های گام‌های داخلی قبلی را نیز همراه دارد؛ به معنی تکمیل تمام MASTER یا تأیید روانی/مصرف روی گوشی نیست.
