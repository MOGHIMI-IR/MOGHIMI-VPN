# Moghimi V2Ray for Android

اپلیکیشن بومی اندروید **Moghimi V2Ray** برای مدیریت کانفیگ‌های سایت مقیمی و برقراری اتصال VPN با Android VpnService و هسته Xray.

## 📲 دریافت برنامه

- [دانلود مستقیم ARM64 از Supabase · نسخه ۲.۰.۱۲](https://atrwhvyhopifugphfcpe.supabase.co/storage/v1/object/public/app-releases/MoghimiV2Ray_2.0.12_arm64-v8a.apk)
- [دانلود APK نسخه Beta 166 از GitHub Releases](https://github.com/MOGHIMI-IR/MOGHIMI-VPN/releases/tag/moghimi-beta-166)
- [نسخهٔ قبلی ۲.۰.۱۱ از Supabase](https://atrwhvyhopifugphfcpe.supabase.co/storage/v1/object/public/app-releases/MoghimiV2Ray_2.0.11_arm64-v8a.apk)
- [مشاهده اجرای بیلد و فایل‌های APK](https://github.com/MOGHIMI-IR/MOGHIMI-VPN/actions)

[🌐 ورود به سایت رسمی Moghimi V2Ray](https://moghimi-ir.github.io/MG_V2RAY/)

## 📱 نسخهٔ آزمایشی iOS

[مشاهدهٔ IPA بتا در مخزن iOS](https://github.com/MOGHIMI-IR/MOGHIMI-IOS/releases)

IPA بتا unsigned است و بدون امضای مالک حساب Apple Developer و provisioning profile معتبر روی آیفون نصب نمی‌شود. راهنمای امضا در [SIGNING.md](https://github.com/MOGHIMI-IR/MOGHIMI-IOS/blob/main/SIGNING.md) آمده است.

## ✨ تجربه اتصال

- دکمه اتصال برجسته با حالت‌های مجزای آماده، جست‌وجوی مسیر و قطع اتصال.
- پنل پینگ واقعی با تست مجدد فقط در زمان فعال بودن تونل.
- نشان متحرک مسیر با رنگ و سرعت وابسته به نوع پروتکل و پینگ.
- افکت تمام‌صفحهٔ اتصال که پس از تغییر واقعی وضعیت سرویس، نام کانفیگ، پروتکل و پینگ را نمایش می‌دهد.
- اتصال VPN با Android VpnService و هسته Xray؛ لایه رابط، موتور اتصال یا parser upstream را جایگزین نمی‌کند.

## ☁️ همگام‌سازی و مدیریت کانفیگ‌ها

کانفیگ‌های فعال سایت مقیمی از Supabase در گروه ابری اختصاصی برنامه دریافت می‌شوند. کانفیگ‌های ابری از کپی و اشتراک‌گذاری محافظت می‌شوند؛ کانفیگ‌های شخصی کاربر در گروه خود باقی می‌مانند و امکان مدیریت آن‌ها حفظ می‌شود.

همگام‌سازی هنگام اجرای برنامه، از دکمه ابر و به‌صورت دوره‌ای انجام می‌شود. اجرای پس‌زمینه به WorkManager و محدودیت‌های باتری و زمان‌بندی Android وابسته است.

## 🧩 پشتیبانی از پروتکل‌ها

از parser نسخه پین‌شده v2rayNG استفاده می‌شود؛ از جمله VLESS، VMess، Trojan، Shadowsocks، SOCKS، WireGuard، Hysteria2 و انواع Subscription مورد پشتیبانی upstream.

## 🏗️ ساخت APK

گردش‌کار [android-apk.yml](../.github/workflows/android-apk.yml) سورس و submodule پین‌شده را دریافت می‌کند، کتابخانه TUN و فایل AAR هسته Xray را آماده می‌کند، پچ برند مقیمی را اعمال می‌کند، تست‌های واحد را اجرا می‌کند و APK معماری ARM64 را می‌سازد.

برای اجرای دستی: GitHub → Actions → Build Moghimi V2Ray APK → Run workflow.

نسخهٔ برنامه ۲.۰.۱۲ است؛ Version Code به‌صورت افزایشی از شماره اجرای GitHub Actions ساخته می‌شود. انتشار رسمی Beta، APK مستقیم با پسوند .apk و checksum را در GitHub Releases قرار می‌دهد؛ فایل ZIP سورس یا بستهٔ انتشار تولید نمی‌شود.

## 🔐 امنیت و امضا

کلید امضای ثابت مقیمی از GitHub Actions Secrets خوانده می‌شود؛ keystore و رمز آن داخل مخزن عمومی قرار نمی‌گیرند. ثابت بودن گواهی امضا برای نصب به‌روزرسانی روی نسخه‌های قبلی ضروری است.

برنامه از publishable key عمومی Supabase استفاده می‌کند و service-role داخل APK قرار نمی‌گیرد. داده‌های خصوصی مدیریت و سفارش‌ها از کلاینت عمومی خوانده نمی‌شوند.

## 🧪 وضعیت آزمایش

تست‌های واحد و ساخت APK در CI اجرا می‌شوند. تست اتصال واقعی، تغییر شبکه، بازیابی تونل و سازگاری با مدل‌های مختلف گوشی باید روی دستگاه فیزیکی نیز انجام شوند؛ بنابراین نسخه با برچسب **Beta** منتشر می‌شود.

## 📜 مجوز کد

هسته VPN، سرویس VPN اندروید و بخش قابل‌توجهی از کلاینت بر پایه 2dust/v2rayNG با مجوز GPL-3.0 است. سورس پین‌شده در android/upstream قرار دارد و پچ‌های مقیمی در همین مخزن نگهداری می‌شوند. اطلاعیه‌ها در [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) آمده‌اند.
