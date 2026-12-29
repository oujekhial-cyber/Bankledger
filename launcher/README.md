# FasaLauncher

> **نسخهٔ ۰٫۱۹ تأیید شد:** اصلاح برخورد با حاشیهٔ شفافِ پس‌زمینه/تصویر ویجت، نشانگرهای جمع‌وجور درست بالای داک، انتخاب و بازیابی امن عکس و نمایش واقعی والپیپر سیستم، انتقال مدیریت داک به تنظیمات، پوستهٔ روز/شب/سیستم و پیش‌نمایش برگشت‌پذیر پوشه با مکث روی آیکن دیگر. Build/JVM/Lint/امضای ثابت موفق؛ API31: **۷۴ تست، صفر خطا**. [دانلود APK امضاشده](https://github.com/oujekhial-cyber/Bankledger/actions/runs/52632645445/artifacts/18192303581) · [معماری، شواهد و محدودیت‌ها](docs/HOME-POLISH-FOLDERS.md). تطبیق همان ویجت و انتخابگر عکس روی گوشی مالک هنوز پذیرش جداگانه می‌خواهد. توضیحات نسخه‌های پایین تاریخچه‌اند.

لانچر مستقل اندروید ۷ به بالا در ماژول `launcher/`؛ اپ دفتر حساب اصلی دست‌نخورده باقی مانده است. شناسهٔ نصب برای حفظ سازگاری همچنان `com.rahim.paperlauncher` است؛ نام نمایشی و آیکون، FasaLauncher هستند.

## نصب و استفاده
نسخهٔ فعلی **0.19.0-fasa** با versionCode **1103** است: [دانلود بستهٔ APK امضاشده](https://github.com/oujekhial-cyber/Bankledger/actions/runs/52632645445/artifacts/18192303581). ZIP را باز کنید و `launcher-release.apk` را نصب کنید. کلید دائمی و شناسهٔ قبلی حفظ شده‌اند؛ قابلیت به‌روزرسانی به هم‌امضابودن نصب قبلی وابسته است. پذیرش ارتقا و حفظ ویجت روی گوشی واقعی هنوز گزارش نشده است. [راهنمای امضا و آپدیت](docs/UPDATES.md).

ساعت: لمس برای تنظیمات، نگه‌داشتن و کشیدن برای حرکت. تراز آیکن‌ها هنگام رهاکردن اعمال می‌شود؛ موقعیت‌های ذخیره‌شدهٔ قدیمی تا جابه‌جایی حفظ می‌شوند. گزینهٔ «حرکت آب با شیب گوشی» در تنظیمات آب‌وهواست و در پس‌زمینه یا ذخیرهٔ نیرو حسگر را فعال نمی‌کند. محدودهٔ برخورد ویجت، پوش محافظه‌کارانهٔ محتوای قابل‌مشاهده است؛ شفافیت داخلی خاص بعضی سازندگان هنوز می‌تواند نیاز به بررسی داشته باشد.

### امکانات تازهٔ ۰٫۱۹
- تنظیمات ← پس‌زمینه: انتخاب عکس؛ پس از اعمال به خانه برمی‌گردید. برای والپیپر خود اندروید، «نمایش والپیپر سیستم اندروید» را روشن کنید. تاری فقط برای عکس شخصی لانچر است؛ تصویر والپیپر سیستم خوانده نمی‌شود.
- تنظیمات ← داک ← مدیریت میان‌برها و پوشه‌های داک: جایگزین نوشتهٔ «داک ⋯» روی خانه است. کنترل نمایش دوبارهٔ داک خودکارمخفی حفظ شده است.
- صفحهٔ نخست تنظیمات ← پوستهٔ تنظیمات: روز، شب یا همراه سیستم؛ مستقل از رنگ خانه.
- آیکن خانه را روی آیکن دیگر حدود نیم ثانیه نگه دارید: پیش‌نمایش دو آیکن کوچک در قاب پوشه. دورشدن یا لغو، قاب را برمی‌گرداند؛ رهاکردن روی هدف آماده، پوشه را ثبت می‌کند. پوشهٔ تازه در جای هدف باز و جابه‌جا می‌شود. رهاکردن معمولی و انتقال از دراور/داک روی جای اشغال‌شده، به نزدیک‌ترین جای خالی هدایت می‌شود؛ در نبود فضا، تغییر ثبت نمی‌شود.
- مختصات قدیمی به‌صورت گروهی بازنویسی نشده‌اند. برخورد ویجت پوش اندازه‌گیری‌شدهٔ ناحیهٔ نقاشی‌شده است، نه مش برخورد پیکسل‌به‌پیکسل برای هر شکل دلخواه.

## تاریخچهٔ نسخه‌های قبلی

### لمس و جابه‌جایی در ۰٫۱۵
- **داک:** بدون ورود به ویرایش، آیکون را نگه دارید، روی جایگاه دیگر بکشید و رها کنید. نگه‌داشتن و رهاکردن بدون جابه‌جایی، گزینه‌های برنامه را باز می‌کند. کنترل‌های قبلی/بعدیِ مدیریت داک هم حفظ شده‌اند.
- **فهرست برنامه‌ها:** خارج از حالت «چیدمان پوشه‌ها»، برنامه را نگه دارید و روی هدف «افزودن به صفحهٔ خانه» یا «افزودن به داک» در پایین فهرست رها کنید. پس از ثبت موفق به خانه برمی‌گردید. افزودن از فهرست، میان‌بر قبلی خانه یا داک را حذف نمی‌کند.
- **ظرفیت:** پیش‌فرض پنج جایگاه؛ داک پر، قفل یا غیرفعال افزودن جدید را رد می‌کند. ترتیب قبلی و overflow قدیمی حذف نمی‌شوند. ظرفیت مطابق ردیف × ستون تنظیم‌شده، حداکثر ۱۲ جایگاه است؛ پوشه یک جایگاه حساب می‌شود.
- اسکرول لبه با vsync واقعی و زمان سپری‌شده تنظیم می‌شود؛ نگه‌داشتن با انگشت دوم/رهاکردن بیرون مقصد، انتقالی ثبت نمی‌کند. تست API31 عملکرد را تأیید می‌کند، نه روانی اندازه‌گیری‌شده روی همهٔ گوشی‌ها.

شواهد سورس `398e97b`: build/JVM/lint/signing **52506982198 SUCCESS**؛ Android12 **52506982219 SUCCESS**، **۵۶ تست، صفر خطا**. [معماری، اصلاحات رگرسیون و پذیرش لمسی](docs/TOUCH-TRANSFERS.md). قابلیت‌های پنل محلی، پیش‌بینی روزانه، پشتیبان رمزگذاری‌شده و شبکهٔ اختیاری خانه از گام‌های داخلی قبلی در همین نسخه هستند؛ کل سند MASTER هنوز تکمیل‌شده محسوب نمی‌شود.

- فضای خالی خانه را نگه دارید: منوی برنامه‌ها، جستجو، ویجت، ویرایش، پس‌زمینه و تنظیمات باز می‌شود. انتخاب Home پیش‌فرض نیز در همین منو است.
- برای خروج از این لانچر، در تنظیمات اندروید از Apps → Default apps → Home app لانچر قبلی را انتخاب کنید.
- در خانه برنامه را نگه دارید: میان‌بر، پوشه و مدیریت برنامه؛ در فهرست، راهنمای کشیدن/رهاکردن بالا اعمال می‌شود.
- ویجت واقعی را نگه دارید: قاب ویرایش؛ کشیدن قاب: جابه‌جایی؛ دستگیرهٔ گوشه: تغییر اندازهٔ مجاز سازنده. جای‌گذاری در اسلات‌های فهرست صفحه انجام می‌شود، نه هم‌پوشانی آزاد پیکسلی.
- نوار حروف کنار فهرست برنامه‌ها را بکشید: پرش به گروه و بزرگ‌نمایی حرف.
- ظاهر برنامه‌ها → میزان شیشه‌ای‌بودن: شفافیت و بازتاب آیکون/کارت.
- باران و سازگاری: شش جلوهٔ دستی بارانی، برفی، آفتابی، برق، طوفانی و مه. این جلوه‌ها پیش‌فرض دستی و آفلاین‌اند؛ منبع اختیاری Open-Meteo فقط پس از رضایت و دکمهٔ جست‌وجو/دریافت، وضعیت و پیش‌بینی شهر دستی را می‌گیرد. GPS درخواست نمی‌شود؛ سازگاری زندهٔ سرویس هنوز تأیید نشده است.

## توسعه
JDK 17، Android SDK 34 و Gradle 8.7:

```sh
gradle :launcher:assembleDebug :launcher:testDebugUnitTest :launcher:lintDebug
```

برای تست دستگاه، گردش‌کار **Android 12 compatibility** از API 31 استفاده می‌کند و ضبط زندهٔ خود لانچر را می‌سازد. تست‌های مخربِ دادهٔ آزمایشی روی گوشی شخصی اجرا نمی‌شوند.

## طراحی، تست و محدودیت‌ها
- [تغییرات FasaLauncher، تعاملات و محدودیت‌های ویجت/نور](docs/FASA.md)
- [طراحی شش جلوه و بررسی مرجع](docs/WEATHER.md)
- [گزارش آزمون و شواهد](docs/TESTING.md)

نور، شیشه و آب با رندر زندهٔ screen-space ساخته می‌شوند؛ شبیه‌سازی کامل سه‌بعدی یا شکست نور فیزیکی نیستند. شکل تنظیمات و تعاملات از الگوهای لانچرهای حرفه‌ای، از جمله Microsoft Launcher، الهام گرفته؛ برند، دارایی یا ادعای برابری همهٔ امکانات مایکروسافت در کار نیست. تطابق سلیقه‌ای با مرجع، عملکرد OEM، باتری و نرخ فریم روی گوشی واقعی نیاز به بررسی جداگانه دارند.

## FasaLauncher 0.10 — integrated dock

See [Dock guide, acceptance evidence and limits](docs/DOCK.md). This release adds dock folders and app-icon covers, edit-mode drag/reorder and Home transfers, session undo/redo, independent glass/color presentation, auto-hide, reduced-motion handling, Persian/English dock UI, and replayable cross-store transfers/backups. The financial `app` module is unchanged. Release build and 19 API-31 device tests passed; owner-device upgrade, visual acceptance and hardware power/frame profiling remain open.


## FasaLauncher 0.11.1 — integrated drawer and folder interaction

See [Drawer guide, architecture, acceptance evidence and limits](docs/DRAWER.md). Independent grid/list settings, normalized Persian/English search, metadata categories, install/local recent/frequent sorting and folders now include real drag grouping/reordering/extraction, viewport edge scrolling and button alternatives. Build/JVM/lint/stable-signing checks and all **26 API-31 tests** passed. Physical-device upgrade, TalkBack, visual-motion and hardware-performance acceptance remain open; this is not full MASTER completion.


## FasaLauncher 0.12.0 — paired Icon + UI Motion delivery

[Paired guide, architecture and exact acceptance limits](docs/ICONS-MOTION.md). Adds per-app launcher-local names and portable custom pictures, global icon shapes/cache controls, and shared configurable UI-motion scenes, folder-entry, card-press and Dock policy. Build/JVM/lint/stable-signing checks and all **30 API-31 tests** passed. JSON backups include selected icon pictures and are not encrypted. Live weather controls remain independent. Physical-device upgrade, active-motion visual quality and hardware profiling remain open; this is not full MASTER completion.


## FasaLauncher 0.13.0 — paired Home management + local notes

[Architecture, owner guide and acceptance evidence](docs/HOME-NOTES.md). Adds a Home layout lock and journaled bulk shortcut management, plus editable local note widgets with page/size/order controls, save/cancel/confirmed-delete and real weather surfaces. Settings reset preserves notes. JSON backups include note text and are not encrypted; explicit restoration replaces current notes. Build/JVM/lint/stable-signing checks and all **36 API-31 tests** passed. These are not an app-security lock, a free-cell Home grid or the full built-in widget suite. Physical-device/OEM/upgrade/a11y/performance acceptance remains open.

## FasaLauncher 0.14.0 — paired Home history + internal clock/date

[Guide, pre-code architecture and acceptance evidence](docs/HISTORY-CLOCK.md). Adds guarded session undo/redo for bulk Home edits/page removal; digital/analog internal clock, ICU Persian/Gregorian dates and explicit timezone/language controls. Dock defaults/migrates to a bottom-centered horizontal five-slot row with responsive cells and retained scrollable overflow; phone orientation remains automatic. Build/JVM/lint/stable-signing checks and all **41 API-31 tests** passed. Full Home history/grid, owner-device upgrade, a11y/OEM and hardware-performance acceptance remain open.

### Internal phases 1–4 program (not a completed release)

See [joint architecture, scope gates and test evidence](docs/PHASES-1-4.md). The working branch now contains an optional empty-cell shortcut grid with guarded session history, theme typography/palette draft preview, placement fade and 30/60fps weather budget. Weather settings offer default **manual/offline** and optional **Open-Meteo/manual city**; explicit sharing consent precedes Search/Refresh. Manual effect override stays on by default for tests. No GPS/background fetch; private city/cache excluded from layout backup. Only current conditions are implemented, not multi-day forecasting. Live provider interoperability and physical-device performance remain unverified. Final internal source `3bf792c`: build 52493299372 SUCCESS; API31 52493299436 SUCCESS, 45 tests without failures/errors. These foundations do not close full MASTER phases 1–4.

### Unified remaining-work increment (internal, source `29094c4`)

- Home/clock settings → opt into **local smart panel**. Suggestions come only from this launcher's own launch history; hidden apps are excluded. The panel uses already-authorized weather/cache without background fetching.
- App-list header → **local search** for apps/settings. Search note text only after checking its explicit opt-in; results open real destinations. No query transmission or new sensitive permission.
- Weather → explicit Refresh includes **up to five daily forecasts** with existing source/consent/manual-effect controls; live provider interoperability still needs external testing.
- System/backup → **password-protected backup** (Android 8+). Choose a 12–256-character passphrase, confirm it, then choose a file. Normal Import recognizes the envelope, asks for the passphrase and still requires replacement confirmation. Keep the password separately: there is no recovery mechanism. Ordinary JSON backups remain unencrypted and may contain note text; do not publish them. Passwords are not saved across recreation; retry if a system/process restart interrupts the operation.
- System/backup → confirm deletion of launcher-local usage history without deleting layout, notes or financial data.

Verification: build/JVM/lint/signing **52496331550 SUCCESS**; API31 **52496331672 SUCCESS**, **49 tests without failures/errors**. [Implementation/evidence](docs/REMAINING-PROGRAM.md) and [remaining release gates](docs/RELEASE-GATES.md). This increment does not complete all MASTER phases or substitute emulator results for physical acceptance.

### اصلاح حرکات خانه و درگ کامل داک — فقط سورس، بدون APK
سوایپ خانه به تشخیص‌دهندهٔ ریشه منتقل شده؛ پیش‌فرض پایین پنل اعلان و دو ضربه روی فضای خالی قفل واقعی است (با دسترسی اختیاری و تأیید دستی اندروید). لمس تکی منو باز نمی‌کند؛ نگه‌داشتن فضای خالی منوی متحرک را باز می‌کند. پیش‌نمایش کامل داک، از جمله پوشهٔ داک، نقطهٔ گرفتن و فرود متحرک دارد. تنظیمات قبلی با مهاجرت نسخه‌دار حفظ می‌شوند. بررسی نحوی/ایستای محدود انجام شده، اما کامپایل، تست خودکار و تست گوشی انجام نشده است. طبق درخواست مالک هیچ APK، پوش، یا CI جدیدی اجرا نشده. معماری، محدودیت‌ها و گیت‌های باز: `docs/HOME-GESTURES-SYSTEM-ACTIONS.md`.

### صفحه‌های خانه: سوایپ، گذار انتخابی و نقطه‌های متحرک — فقط سورس
ورق‌زدن افقی کل صفحهٔ خانه با Pager اضافه شده و داک ثابت می‌ماند. شمارهٔ صفحه‌ها با نقطه‌های توپر جایگزین شده: نقطهٔ فعال نرم بزرگ‌تر/روشن‌تر و بقیه کم‌رنگ‌تر می‌شوند. انتخاب گذار در «حرکت و انیمیشن ← گذار صفحه‌های خانه»: اسلاید، محو، زوم ملایم، عمق، ساده. تنظیمات ذخیره می‌شوند؛ نواحی تعاملی ویجت/یادداشت از ورق‌زدن کنار گذاشته شده‌اند. بررسی محدود نحوی انجام شده؛ پنج تست JVM و سه تست UI جدید صرفاً نوشته شده و اجرا نشده‌اند. APK/کامپایل/CI/پوش انجام نشده. جزئیات و پذیرش‌های باز: `docs/HOME-PAGING.md`.
