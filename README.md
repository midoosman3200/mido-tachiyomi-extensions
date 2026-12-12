# Mido Tachiyomi Extensions

مستودع إضافات (extensions) شخصي لتطبيق **Tachiyomi الأصلي** (إصدار **0.15.2 أو 0.15.3**).

> ⚠️ هذا المستودع مخصص لـ Tachiyomi الأصلي فقط، وليس لـ Mihon الحديث.
> الإضافات هنا مبنية على واجهة `extensions-lib 1.4` وفهرس `index.min.json`
> الذي يقرأه Tachiyomi 0.15.2+، بينما Mihon الحديث يستخدم صيغة مختلفة
> (`extensions-lib 1.6` و `index.pb`) لن تعمل مع هذه الإضافات.

## الإضافات الحالية

| الإضافة | الموقع | اللغة |
|---|---|---|
| AzoraFly | https://azorafly.com | العربية (`ar`) |

كل موقع له وحدة مستقلة تحت `extensions/<lang>/<site>`، ويمكن إضافة مواقع
جديدة لاحقًا داخل نفس المستودع ونفس الفهرس.

📘 **عايز تضيف موقع جديد بنفسك؟** اقرأ الدليل المفصل خطوة بخطوة:
[`docs/HOW_TO_ADD_A_SITE_AR.md`](docs/HOW_TO_ADD_A_SITE_AR.md)

## روابطي

- حسابي على GitHub: https://github.com/midoosman3200
- هذا المستودع: https://github.com/midoosman3200/mido-tachiyomi-extensions
- رابط إضافة المستودع في Tachiyomi:
  `https://raw.githubusercontent.com/midoosman3200/mido-tachiyomi-extensions/repo/index.min.json`

---

## النشر على GitHub (مرة واحدة)

### 1. إنشاء المستودع ورفع المشروع

1. أنشئ مستودعًا جديدًا على GitHub باسم **`mido-tachiyomi-extensions`**
   (بدون README أو .gitignore جاهزين، حتى لا يتعارضوا مع ملفات المشروع).
2. ارفع محتويات هذا المشروع إلى فرع `main`:

   ```bash
   git init
   git add .
   git commit -m "Initial commit: AzoraFly extension for Tachiyomi 0.15.x"
   git branch -M main
   git remote add origin https://github.com/midoosman3200/mido-tachiyomi-extensions.git
   git push -u origin main
   ```


### 2. توليد مفتاح التوقيع وحفظه

كل APK يجب أن يُوقَّع بنفس المفتاح دائمًا، وإلا لن يقبل Tachiyomi التحديثات.
ولّد مفتاحًا مرة واحدة واحتفظ به في مكان آمن **خارج** المستودع
(لا ترفعه أبدًا إلى GitHub):

```bash
keytool -genkeypair -v \
  -keystore signingkey.jks \
  -alias mido \
  -keyalg EC -groupname secp256r1 -sigalg SHA256withECDSA \
  -validity 10000
```

سيطلب منك كلمة مرور للمخزن (`KEY_STORE_PASSWORD`) وكلمة مرور للمفتاح
(`KEY_PASSWORD`)، واسم المستعار هو `mido` (`ALIAS`). احفظ الملف وكلمات
المرور جيدًا؛ فقدانها يعني عدم القدرة على تحديث الإضافات المثبتة عند المستخدمين.

### 3. إضافة Secrets في GitHub

من صفحة المستودع: **Settings ← Secrets and variables ← Actions ← New repository secret**،
وأضف الستة التالية:

| الاسم | القيمة |
|---|---|
| `SIGNING_KEY_PART1` | أول 700 حرف من محتوى `signingkey.jks` مشفرًا بـ base64 |
| `SIGNING_KEY_PART2` | الـ700 حرف التالية من ناتج base64 |
| `SIGNING_KEY_PART3` | بقية ناتج base64 |
| `ALIAS` | اسم المستعار، مثل `mido` |
| `KEY_STORE_PASSWORD` | كلمة مرور مخزن المفاتيح |
| `KEY_PASSWORD` | كلمة مرور المفتاح |

لتحويل المفتاح إلى base64:

```bash
# Linux
base64 -w0 signingkey.jks
# macOS
base64 -i signingkey.jks
# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("signingkey.jks"))
```

قسّم الناتج بالترتيب إلى أجزاء لا يزيد كل جزء منها عن 700 حرف،
والصقها في `SIGNING_KEY_PART1` و`SIGNING_KEY_PART2`
و`SIGNING_KEY_PART3`. عدد الأجزاء في هذا المشروع 3 لأن مفتاح EC
صغير؛ وسيجمعها الـ workflow بالترتيب نفسه قبل فك base64.

### 4. تشغيل GitHub Actions

- ادفع أي تعديل إلى فرع `main`، أو شغّل يدويًا من تبويب **Actions**
  ← **Build and publish extensions** ← **Run workflow**.
- سيقوم الـ workflow ببناء كل وحدات الإضافات، وتوقيع الـ APKs بالمفتاح،
  ثم نشر `index.min.json` ومجلدَي `apk/` و `icon/` إلى فرع **`repo`**
  في نفس المستودع.

### 5. إضافة المستودع إلى Tachiyomi

رابط المستودع هو:

```
https://raw.githubusercontent.com/midoosman3200/mido-tachiyomi-extensions/repo/index.min.json
```

في تطبيق Tachiyomi الأصلي (0.15.2+):

1. **Settings ← Browse ← Extension repos ← Add** والصق الرابط.
2. ارجع إلى **Browse ← Extensions** وستظهر إضافة **AzoraFly**، ثبّتها.
3. عند أول استخدام قد يطلب التطبيق الثقة بالمصدر: اختر **Trust** ثم فعّل
   المصدر (**Enable**) من قائمة المصادر إن لزم.

---

## إضافة موقع جديد لاحقًا

1. انسخ مجلد `extensions/ar/azorafly` إلى `extensions/<lang>/<site>`
   (مثال: `extensions/ar/example`) — سيتم اكتشافه تلقائيًا في البناء والفهرس،
   دون تعديل `settings.gradle.kts`.
2. عدّل في الوحدة الجديدة:
   - `build.gradle.kts`: الحزمة (`namespace`/`applicationId`)، واسم ملف الـ APK،
     و `extVersionCode = 1`.
   - `extension.json`: الاسم، الحزمة، اسم الـ APK، اللغة، `code`، `version`،
     وبيانات المصدر (`sources`) مع `id` ثابت وفريد لا يتغير أبدًا بعد النشر.
   - `AndroidManifest.xml`: اسم الإضافة وكلاس المصدر في
     `tachiyomi.extension.class`.
   - كود المصدر نفسه (كلاس يرث `HttpSource`) والأيقونة النصية في
     `src/main/res/drawable/ic_launcher*.xml` (vector/adaptive icon،
     من غير أي ملفات PNG في المستودع).
   - حقول الأيقونة في `extension.json` (`iconLetter` والألوان)؛
     سكريبت الفهرس يولّد منها `icon/<pkg>.png` وقت النشر.

   الشرح الكامل بالتفصيل الممل في
   [`docs/HOW_TO_ADD_A_SITE_AR.md`](docs/HOW_TO_ADD_A_SITE_AR.md).
3. ادفع إلى `main` وسيبني الـ workflow الإضافة الجديدة وينشرها مع الباقي.

## تحديث إضافة موجودة

- عدّل الكود، ثم زوّد **`extVersionCode`** في `build.gradle.kts` بواحد،
  وحدّث `code` و `version` واسم الـ APK في `extension.json` بما يطابق
  (مثال: من `1.4.1` إلى `1.4.2`).
- ادفع إلى `main`؛ سيصل التحديث للمستخدمين من داخل Tachiyomi.
- لا تغيّر حزمة الإضافة ولا `id` المصدر ولا مفتاح التوقيع بعد النشر.

## البناء محليًا (اختياري)

يتطلب JDK 17 و Android SDK و Gradle 8.9. المستودع نصي بالكامل
(text-only) ولا يحتوي ملف `gradle-wrapper.jar` الثنائي؛ في GitHub Actions
يتم تثبيت Gradle 8.9 تلقائيًا، ومحليًا يمكنك إما استخدام `gradle` مباشرة
أو توليد الـ wrapper مرة واحدة:

```bash
gradle wrapper --gradle-version 8.9   # اختياري، لتوليد ./gradlew محليًا
gradle assembleDebug                  # نسخة تجريبية للتطوير فقط
gradle assembleRelease                # بدون مفتاح توقيع لن تكون صالحة للنشر
```

نسخة الـ debug موقعة بمفتاح تجريبي ولا تصلح بديلًا عن إصدار موقّع
بالمفتاح الثابت؛ النشر الرسمي يكون دائمًا عبر GitHub Actions والـ Secrets.

## ملاحظات عن إضافة AzoraFly

- تقرأ الصفحات العامة فقط من الموقع (الأرشيف، صفحة العمل، الفصول، القارئ).
- الفصول المدفوعة/المقفلة تظهر بعلامة 🔒، ولا يتم تجاوز الدفع أو تسجيل الدخول.
- الروايات الموجودة في أرشيف الموقع يتم استبعادها من النتائج.
- صفحة العمل تعرض أحدث الفصول أولًا؛ تحاول الإضافة جلب بقية الفصول
  تلقائيًا إن أتاحها الموقع.
