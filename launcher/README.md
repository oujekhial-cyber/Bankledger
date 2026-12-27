# Paper Launcher — نسخهٔ اولیه

لانچر مستقل اندروید ۷ به بالا، الهام‌گرفته از ترکیب فیروزه‌ای/مشکی و لبهٔ کاغذ پاره.

امکانات: ساعت و تاریخ زنده، باتری واقعی، نمایش و اجرای برنامه‌های نصب‌شده، جستجوی محلی، انتخاب به‌عنوان Home پیش‌فرض. بدون دسترسی پیامک، مخاطبین یا اینترنت. ماژول دفتر حساب تغییری نکرده است.

## نصب
در GitHub Actions اجرای **Build Paper Launcher APK** را باز کنید و از Artifacts فایل **PaperLauncher-debug-apk** را دانلود و از زیپ خارج کنید. `launcher-debug.apk` را نصب کنید. سپس در لانچر گزینهٔ «انتخاب به‌عنوان صفحهٔ اصلی» را بزنید. برای برگشت، از Settings → Apps → Default apps → Home app لانچر قبلی را انتخاب کنید.

## توسعه
JDK 17، Android SDK 34 و Gradle 8.7:

```sh
gradle :launcher:assembleDebug :launcher:lintDebug
```

این نسخه ویجت میزبان اندروید، پوشه، جابه‌جایی آیکون، هواشناسی یا تنظیمات تم ندارد. چهار آیکون پایین فعلاً نخستین برنامه‌ها در ترتیب نام هستند؛ شخصی‌سازی در مراحل بعد اضافه می‌شود. ظاهر کاغذی با Canvas رسم شده و تصویر مرجع یا اطلاعات ساختگی هواشناسی داخل برنامه نیست. تاریخ فعلاً میلادی است.

خروجی debug برای تست است، نه انتشار فروشگاهی. امضای پایدار بین اجراهای CI هنوز تنظیم نشده؛ اگر نصب نسخهٔ بعدی خطای امضا داد، ابتدا نسخهٔ قبلی را حذف کنید.

### انتخاب لانچر پیش‌فرض (۱.۰.۱)
در اندروید ۱۰ به بالا ابتدا درخواست نقش Home نمایش داده می‌شود. اگر درخواست رد شود یا دستگاه آن را پشتیبانی نکند، تنظیمات Home باز می‌شود؛ دکمهٔ مستقل تنظیمات نیز موجود است. در آن صفحه **Paper Launcher** را انتخاب کنید. وضعیت انتخاب پس از برگشت به برنامه به‌روزرسانی می‌شود. روی بعضی گوشی‌ها مسیر دستی Settings → Apps → Default apps → Home app است. نصب APK به‌تنهایی لانچر پیش‌فرض را تغییر نمی‌دهد و تأیید کاربر ضروری است.

## Rain iteration 0.2.0
New reference supersedes the teal paper layout: alphabetical real-app cards with rain collision on actual card top edges, bounded splash particles and merging wet beads/runoff. Search, Home selection and direct app launch remain. Rain settings are persisted locally. See `docs/REFERENCE.md` and `docs/TESTING.md` for approximation boundaries and outstanding work. This is an intermediate implementation, not a completed reference recreation.
