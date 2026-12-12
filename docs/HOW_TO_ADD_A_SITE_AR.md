# إزاي تضيف موقع مانجا جديد بنفسك؟ — الدليل الكامل بالتفصيل الممل

الدليل ده معمول مخصوص ليك يا ميدو، عشان تقدر تضيف أي موقع مانجا جديد
لـ repository بتاعك **`mido-tachiyomi-extensions`** بنفسك، من غير ما تحتاج
حد يعملهولك كل مرة.

- حسابك على GitHub: https://github.com/midoosman3200
- الـ repository بتاعك: https://github.com/midoosman3200/mido-tachiyomi-extensions
- الرابط اللي بتضيفه في Tachiyomi:
  `https://raw.githubusercontent.com/midoosman3200/mido-tachiyomi-extensions/repo/index.min.json`

> ⚠️ **ملحوظة مهمة جدًا قبل ما نبدأ:** المشروع ده معمول لـ **Tachiyomi
> الأصلي** إصدار **0.15.2 أو 0.15.3** بس، مش Mihon الحديث. السبب إن
> Tachiyomi الأصلي بيستخدم واجهة extensions قديمة اسمها
> `extensions-lib 1.4` وفهرس اسمه `index.min.json`، بينما Mihon الحديث
> بيستخدم `1.6` وفهرس `index.pb`. الصيغتين مش متوافقين مع بعض، فأي
> extension هنعملها هنا هتشتغل على Tachiyomi الأصلي ومش هتشتغل على
> Mihon الحديث. ده قرارك وانت اخترته، فخليك فاكره دايمًا.

---

## 1. الأول نفهم: إيه الفرق بين Extension و Repository؟

تخيل الموضوع كده:

- **الـ Extension** = «مترجم» صغير بيفهم موقع واحد بس. هو اللي بيروح
  للموقع، يقرأ صفحاته، ويرجع لـ Tachiyomi بقائمة المانجا والفصول
  وصور الصفحات. كل موقع له extension لوحده، وهي في الحقيقة تطبيق
  Android صغير (ملف APK) بيتركب جوه Tachiyomi.
- **الـ Repository** = «المحل» اللي بيوزع الـ extensions دي. هو مجرد
  مكان على الإنترنت فيه ملف فهرس (`index.min.json`) بيقول لـ Tachiyomi:
  «أنا عندي extensions كذا وكذا، ودي روابط تحميلها وإصداراتها».
  Tachiyomi بيقرأ الفهرس، يعرضلك الـ extensions، ولما تثبت واحدة
  بيحمل الـ APK بتاعها، ولما يطلع تحديث بيعرف من الفهرس.

الـ repository بتاعك فيه:

- فرع **`main`**: الكود المصدري اللي انت بتكتبه وتعدل عليه.
- فرع **`repo`**: الناتج الجاهز اللي Tachiyomi بيقرأه (الفهرس + ملفات
  APK + الأيقونات). الفرع ده **بيتولد تلقائيًا** بواسطة GitHub Actions،
  انت ما بتلمسوش بإيدك أبدًا.

يعني شغلك كله على فرع `main`: تكتب كود الموقع الجديد، تدفعه (push)،
وGitHub Actions يبنيه ويوقعه وينشره في فرع `repo`، وبعدها يظهر في
Tachiyomi عندك وعند أي حد ضايف رابط الـ repository بتاعك.

### بنية المشروع

```
mido-tachiyomi-extensions/
├── README.md                        ← شرح المشروع
├── docs/
│   └── HOW_TO_ADD_A_SITE_AR.md      ← الدليل اللي انت بتقرأه دلوقتي
├── build.gradle.kts                 ← إصدارات أدوات البناء المشتركة
├── settings.gradle.kts              ← بيكتشف وحدات المواقع تلقائيًا
├── gradle.properties
├── scripts/
│   └── generate_index.py            ← بيولد index.min.json والأيقونات
├── .github/workflows/
│   └── build.yml                    ← البناء والنشر التلقائي
└── extensions/
    └── ar/                          ← مجلد اللغة (ar = عربي)
        └── azorafly/                ← وحدة موقع AzoraFly (أول موقع)
            ├── build.gradle.kts     ← هوية الـ extension وإصدارها
            ├── extension.json       ← بيانات الفهرس
            └── src/
                ├── main/
                │   ├── AndroidManifest.xml
                │   ├── java/.../AzoraFly.kt        ← كود المصدر
                │   ├── java/.../AzoraFlyParser.kt  ← تحليل HTML
                │   └── res/drawable/ic_launcher*.xml ← الأيقونة
                └── test/.../AzoraFlyParserTest.kt  ← اختبارات
```

النقطة الحلوة: `settings.gradle.kts` بيكتشف أي مجلد جديد تحت
`extensions/<lang>/<site>` لوحده، فإضافة موقع جديد **مش محتاجة تعديل
أي ملف مشترك**. بتعمل مجلد الموقع الجديد وبس.

---

## 2. الأدوات اللي هتحتاجها على جهازك

لو هتشتغل من كمبيوتر (وده الأسهل بكتير من الموبايل):

1. **JDK 17** (Java Development Kit إصدار 17 بالظبط؛ إصدارات أحدث أو
   أقدم ممكن تعمل مشاكل مع أدوات البناء). نزله من موقع Adoptium
   (Temurin) واختار إصدار 17.
2. **Android Studio** (الأسهل) أو Android SDK لوحده. Android Studio
   بيجيب معاه الـ SDK وأدوات مفيدة زي Logcat لمتابعة الأخطاء.
   - من Android Studio افتح **SDK Manager** وثبت **Android 14
     (API 34)** لأن المشروع بيبني بـ `compileSdk = 34`.
3. **Gradle 8.9**: المشروع ده نصي بالكامل (text-only) ومفيهوش ملف
   `gradle-wrapper.jar` الثنائي، فمحتاج Gradle مثبت على جهازك،
   أو تولد الـ wrapper مرة واحدة:
   ```bash
   gradle wrapper --gradle-version 8.9
   ```
   بعدها تقدر تستخدم `./gradlew` بدل `gradle` في كل الأوامر.
   (في GitHub Actions الموضوع ده بيحصل تلقائيًا، متقلقش.)
4. **Git** عشان تسحب المشروع وتدفع تعديلاتك.
5. **متصفح كويس** (Chrome أو Firefox) فيه أدوات مطور (DevTools)
   عشان تفحص الموقع اللي هتضيفه. دي أهم أداة في الشغلانة كلها.
6. **موبايل Android** عليه Tachiyomi الأصلي 0.15.2/0.15.3 للتجربة
   الحقيقية، أو محاكي (emulator) من Android Studio.

معرفة أساسية هتفيدك: شوية **Kotlin** (لغة كتابة الـ extension)،
وشوية **HTML و CSS selectors** (عشان تعرف تستخرج البيانات من صفحات
الموقع). مش لازم تبقى محترف، الدليل ده هيوريك أمثلة عملية، وكل موقع
جديد هيعلمك حاجة.

### تجهيز نسختك المحلية أول مرة

```bash
git clone https://github.com/midoosman3200/mido-tachiyomi-extensions.git
cd mido-tachiyomi-extensions
```

ولو عايز تتأكد إن كل حاجة شغالة قبل ما تبدأ:

```bash
gradle assembleDebug
```

ده هيبني كل الـ extensions الموجودة حاليًا. لو خلص من غير أخطاء،
انت جاهز.

---

## 3. الخطوة الأهم: افحص الموقع قبل ما تكتب سطر كود واحد

أكبر غلطة للمبتدئين إنهم يبدأوا كتابة كود على طول. الصح: افهم الموقع
الأول. الـ extension في الآخر مجرد برنامج بيقلد اللي انت بتعمله
بالمتصفح: يفتح صفحة، يقرأ اللي فيها، يدوس على روابط.

### 3.1 أسئلة لازم تجاوب عليها عن أي موقع

افتح الموقع في المتصفح واسأل نفسك:

1. **رابط الأرشيف/كل الأعمال إيه؟** (مثلًا `example.com/series` أو
   `example.com/manga`). وهل فيه ترقيم صفحات؟ شكله إيه في الرابط؟
   (`?page=2` ولا `/page/2/`؟)
2. **رابط عمل واحد شكله إيه؟** (مثلًا `/series/<slug>`). الـ slug هو
   الاسم المختصر في الرابط.
3. **رابط الفصل شكله إيه؟** (مثلًا `/series/<slug>/chapter-12`).
4. **البحث بيشتغل إزاي؟** جرّب تبحث عن عنوان وشوف الرابط اتغير
   لإيه. هل ظهر باراميتر زي `?search=...` أو `?q=...`؟ ولا البحث
   بيحصل من غير ما الرابط يتغير (ساعتها غالبًا فيه API ورا الكواليس).
5. **فيه قسم «الأكثر شعبية» و«أحدث الإصدارات»؟** روابطهم إيه؟
6. **صور الصفحات فين؟** افتح فصل واعمل كليك يمين على صورة صفحة
   وانسخ رابطها. هل الصور على نفس دومين الموقع ولا دومين تخزين
   تاني؟ وهل بتفتح لو لزقت الرابط في تبويب جديد لوحده؟ (لو ما فتحتش
   لوحدها، غالبًا محتاجة هيدر `Referer`، وهنشرح ده بعدين.)
7. **المحتوى بيظهر في HTML على طول ولا بيتحمل بـ JavaScript؟**
   دي أهم نقطة. اعمل «View Page Source» (كليك يمين ← View page
   source) ودور على عنوان مانجا شايفه في الصفحة. لو لقيته في
   السورس، الموقع بيرندر من السيرفر (SSR) وشغلنا سهل بـ JSoup.
   لو ما لقيتوش، المحتوى بييجي بـ JavaScript وغالبًا فيه **API**
   (طلبات JSON) هنحتاج نكتشفها من تبويب Network في DevTools.

### 3.2 استخدام DevTools (أدوات المطور)

دوس **F12** في المتصفح:

- **تبويب Elements**: دوس على أيقونة «اختيار عنصر» (السهم) وبعدين
  دوس على بطاقة مانجا في الصفحة. هيوريك كود HTML بتاع البطاقة:
  اسم الـ class بتاعها، رابط العمل جواها، رابط الصورة، العنوان.
  دي المعلومات اللي هتكتب بيها CSS selectors في الكود.
- **تبويب Network**: اعمل تحديث للصفحة وبص على الطلبات. لو لقيت
  طلبات راجعة بـ JSON (نوعها xhr/fetch)، دي API الموقع. دوس على
  الطلب وشوف رابطه والبيانات الراجعة. لو الـ API نضيفة، الشغل
  بيها أسهل وأثبت من تحليل HTML.
- **تعطيل JavaScript** (من إعدادات DevTools): لو عطلته والموقع
  لسه بيعرض المانجا، يبقى SSR وشغل HTML هيشتغل. لو الصفحة فضيت،
  يبقى المحتوى JavaScript/API.

### 3.3 احترام الموقع وقواعده

- بص على ملف `robots.txt` بتاع الموقع (مثلًا
  `example.com/robots.txt`) وشروط الاستخدام لو موجودة.
- الـ extension بتاعتك بتقرأ **الصفحات العامة بس**. ممنوع تمامًا
  تجاوز تسجيل دخول، أو دفع/اشتراك، أو حماية DRM، أو CAPTCHA.
  لو فصل مدفوع، علّمه بقفل 🔒 وسيبه، زي ما عملنا في AzoraFly.
- ما تضغطش على الموقع بطلبات كتير سريعة. الـ extension الطبيعية
  بتطلب صفحة لما المستخدم يتصفح، وده معدل معقول. بلاش حلقات
  بتطلب مئات الصفحات ورا بعض من غير داعي.
- لو الموقع ورا **Cloudflare** وبيطلع صفحة تحقق «أنا مش روبوت»،
  الـ extension مش هتعرف تعديها لوحدها (وممنوع نحاول نتجاوزها).
  Tachiyomi فيه WebView ممكن المستخدم يفتح الموقع منه ويعدي
  التحقق بنفسه، وبعدها الكوكيز بتتشارك. هنشرح ده في قسم الأخطاء.

### 3.4 اكتب ملاحظاتك قبل الكود

اعمل ملف ملاحظات صغير لكل موقع (حتى لو في ورقة) فيه:

- روابط: الأرشيف، العمل، الفصل، البحث، الشعبية، الأحدث.
- الـ selectors: بطاقة العمل، العنوان، الصورة، رابط العمل، قائمة
  الفصول، رقم الفصل، تاريخ الفصل، صور الصفحات.
- أي ملاحظات غريبة: فصول مدفوعة؟ روايات مخلوطة مع المانجا؟
  تواريخ نسبية زي «منذ ساعتين»؟

الملاحظات دي هتوفر عليك نص وقت كتابة الكود.

---

## 4. إنشاء مجلد الوحدة (Module) للموقع الجديد

هنفترض إنك هتضيف موقع عربي اسمه **Example** ورابطه
`https://example.com`. عدّل الأسماء حسب موقعك الحقيقي.

### 4.1 اختيار الأسماء (قرارات ما بتتغيرش بعد النشر!)

فيه 3 حاجات لازم تختارهم صح من أول مرة لأن تغييرهم بعد النشر
بيكسر التحديثات عند المستخدمين:

1. **اسم المجلد**: حروف صغيرة من غير مسافات، مثلًا `example`.
   المسار الكامل: `extensions/ar/example/`
   (لو الموقع إنجليزي يبقى `extensions/en/example/` وهكذا.)
2. **حزمة الـ extension (package)**: الصيغة الثابتة في مشروعنا:
   `eu.kanade.tachiyomi.extension.<lang>.<site>`
   يعني مثالنا: `eu.kanade.tachiyomi.extension.ar.example`
3. **رقم تعريف المصدر (source id)**: رقم ثابت وفريد لكل مصدر،
   Tachiyomi بيستخدمه عشان يربط مكتبة المستخدم بالمصدر. لو غيرته
   بعد النشر، الأعمال المحفوظة عند المستخدم هتنفصل عن مصدرها.
   ولّد رقم عشوائي كبير (لحد 19 رقم، أقل من `9223372036854775807`)
   وثبته في مكانين: كلاس الكود وملف `extension.json`.
   ممكن تولده بأمر بسيط:
   ```bash
   python3 -c "import random; print(random.randint(10**18, 9*10**18))"
   ```

### 4.2 هيكل المجلد

اعمل المجلدات دي (أو انسخ مجلد `azorafly` وعدّل عليه، ودي الطريقة
الأسرع للمبتدئ):

```
extensions/ar/example/
├── build.gradle.kts
├── extension.json
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── java/eu/kanade/tachiyomi/extension/ar/example/
    │   │   ├── Example.kt
    │   │   └── ExampleParser.kt
    │   └── res/
    │       ├── drawable/
    │       │   ├── ic_launcher.xml
    │       │   ├── ic_launcher_round.xml
    │       │   ├── ic_launcher_background.xml
    │       │   └── ic_launcher_foreground.xml
    │       └── drawable-v26/
    │           ├── ic_launcher.xml
    │           └── ic_launcher_round.xml
    └── test/java/eu/kanade/tachiyomi/extension/ar/example/
        └── ExampleParserTest.kt
```

لاحظ إن مسار مجلدات Java/Kotlin بيطابق اسم الحزمة حرفيًا:
`eu.kanade.tachiyomi.extension.ar.example` بتتحول لمجلدات
`eu/kanade/tachiyomi/extension/ar/example/`.

### 4.3 ملف `build.gradle.kts`

ده ملف تعريف الوحدة لأداة البناء. انسخ بتاع AzoraFly وعدّل
القيم المميزة بس:

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val extName = "Example"
val extVersionCode = 1          // بيزيد واحد مع كل تحديث
val libVersion = "1.4"          // ثابت: واجهة Tachiyomi الأصلي

android {
    namespace = "eu.kanade.tachiyomi.extension.ar.example"
    compileSdk = 34

    defaultConfig {
        applicationId = "eu.kanade.tachiyomi.extension.ar.example"
        minSdk = 21
        targetSdk = 34
        versionCode = extVersionCode
        versionName = "$libVersion.$extVersionCode"   // الناتج: 1.4.1
    }
    // ... باقي الإعدادات زي AzoraFly بالظبط (توقيع، Java 17، إلخ)
}

// اسم ملف APK ثابت ومتوقع
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            (output as com.android.build.api.variant.impl.VariantOutputImpl).outputFileName.set("tachiyomi-ar.example-v$libVersion.$extVersionCode.apk")
        }
    }
}

dependencies {
    // واجهة Tachiyomi القديمة 1.4 — compileOnly لأن التطبيق نفسه
    // بيوفر التنفيذ الحقيقي وقت التشغيل
    compileOnly("com.github.tachiyomiorg:extensions-lib:1.4.4")
    compileOnly("com.squareup.okhttp3:okhttp:4.12.0")
    compileOnly("org.jsoup:jsoup:1.17.2")
    compileOnly("io.reactivex:rxjava:1.3.8")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jsoup:jsoup:1.17.2")
}
```

نقطتين مهمين:

- **`versionName` لازم يبدأ بـ `1.4.`** لأن Tachiyomi الأصلي بيتحقق
  من رقم إصدار الواجهة من أول جزأين في `versionName`. لو كتبت
  `1.0.0` مثلًا، التطبيق هيرفض الـ extension أو يعاملها كغير
  متوافقة. الصيغة عندنا دايمًا: `1.4.<extVersionCode>`.
- **`compileOnly`** معناها المكتبة موجودة وقت الترجمة بس، مش
  بتتحزم جوه الـ APK، لأن Tachiyomi نفسه فيه التنفيذ الحقيقي.
  عشان كده APK الـ extension صغير جدًا.

### 4.4 ملف `extension.json`

ده اللي سكريبت الفهرس بيقرأه عشان يبني `index.min.json`:

```json
{
  "name": "Tachiyomi: Example",
  "pkg": "eu.kanade.tachiyomi.extension.ar.example",
  "apk": "tachiyomi-ar.example-v1.4.1.apk",
  "lang": "ar",
  "code": 1,
  "version": "1.4.1",
  "nsfw": 0,
  "iconLetter": "E",
  "iconBackground": "#1D4ED8",
  "iconForeground": "#FFFFFF",
  "iconAccent": "#F59E0B",
  "sources": [
    {
      "name": "Example",
      "lang": "ar",
      "id": "1234567890123456789",
      "baseUrl": "https://example.com",
      "versionId": 1
    }
  ]
}
```

شرح الحقول:

- `name`: الاسم اللي بيظهر في قائمة الـ extensions، وصيغته عندنا
  `Tachiyomi: <اسم الموقع>`.
- `pkg`: الحزمة، لازم تطابق `applicationId` في `build.gradle.kts`.
- `apk`: اسم ملف الـ APK الناتج، لازم يطابق الاسم في
  `outputFileName`.
- `code`: نفس `extVersionCode`.
- `version`: نفس `versionName` (`1.4.1`).
- `nsfw`: صفر لو المحتوى عادي، واحد لو للبالغين.
- `iconLetter` والألوان: سكريبت الفهرس بيولد منهم أيقونة PNG
  اللي بتظهر في قائمة الـ extensions (المشروع مفيهوش صور PNG،
  الأيقونة بتتولد وقت النشر من البيانات النصية دي).
- `sources[].id`: رقم تعريف المصدر الثابت اللي ولّدته، كنص بين
  علامتي تنصيص. لازم يطابق `id` في كلاس الكود.

> ⚠️ أكتر سبب لفشل النشر هو عدم تطابق القيم دي بين
> `build.gradle.kts` و`extension.json` والكود. راجعهم حرفيًا
> قبل كل دفع.

### 4.5 ملف `AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-feature android:name="tachiyomi.extension" />
    <application
        android:label="Tachiyomi: Example"
        android:icon="@drawable/ic_launcher"
        android:roundIcon="@drawable/ic_launcher_round"
        android:allowBackup="false">
        <meta-data
            android:name="tachiyomi.extension.class"
            android:value=".Example" />
        <meta-data
            android:name="tachiyomi.extension.nsfw"
            android:value="0" />
        <meta-data
            android:name="tachiyomi.extension.hasReadme"
            android:value="0" />
        <meta-data
            android:name="tachiyomi.extension.hasChangelog"
            android:value="0" />
    </application>
</manifest>
```

أهم سطرين:

- `uses-feature tachiyomi.extension`: العلامة اللي بتقول
  لـ Tachiyomi «الـ APK ده extension ليا». من غيرها التطبيق
  مش هيشوف الـ extension أصلًا.
- `tachiyomi.extension.class`: اسم كلاس المصدر. النقطة في الأول
  معناها «نسبي للحزمة»، فـ `.Example` معناها
  `eu.kanade.tachiyomi.extension.ar.example.Example`.
  لو اسم الكلاس غلط، الـ extension هتظهر بس هتفشل لما تفتحها.

### 4.6 الأيقونة (نصية بالكامل، من غير صور)

المشروع ما بيحتويش ملفات PNG، فالأيقونة مرسومة بـ **vector
drawable** (ملفات XML نصية فيها مسارات رسم):

- `res/drawable/ic_launcher_background.xml`: خلفية ملونة.
- `res/drawable/ic_launcher_foreground.xml`: رسمة في المقدمة
  (في AzoraFly رسمنا كتاب مفتوح وشعلة).
- `res/drawable/ic_launcher.xml`: بيجمع الخلفية والمقدمة
  للأجهزة القديمة (قبل Android 8).
- `res/drawable-v26/ic_launcher.xml`: أيقونة تكيفية
  (adaptive icon) للأندرويد الحديث.

أسهل طريقة: انسخ ملفات أيقونة AzoraFly وغيّر الألوان بس
(`fillColor`). ولو عايز رسمة مختلفة، أي أداة تحويل SVG إلى
vector drawable هتساعدك، أو عدّل المسارات يدويًا لو بتحب الرسم
بالأرقام. المهم تفضل الأيقونة ملفات XML نصية.

---

## 5. كتابة كود المصدر: كلاس `HttpSource` ودوالّه

قلب الـ extension هو كلاس بيرث من `HttpSource` (واجهة Tachiyomi
القديمة 1.4). النمط العام بسيط وبيتكرر:

- دالة **`...Request`** بتبني طلب HTTP (رابط + هيدرز).
- دالة **`...Parse`** بتستلم الرد وتحوله لبيانات Tachiyomi
  بيفهمها (`SManga` للعمل، `SChapter` للفصل، `Page` للصفحة).

Tachiyomi بينادي الدوال دي بنفسه حسب تصرف المستخدم: فتح قسم
الشعبية، بحث، فتح عمل، فتح فصل... انت بس بتعرّف «إزاي» لكل خطوة.

### 5.1 الهيكل الأساسي

```kotlin
package eu.kanade.tachiyomi.extension.ar.example

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.Headers
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

class Example : HttpSource() {

    override val name = "Example"
    override val baseUrl = "https://example.com"
    override val lang = "ar"
    override val supportsLatest = true

    // ثابت وفريد، ويطابق extension.json
    override val id: Long = 1234567890123456789L

    // هيدرز بتتبعت مع كل طلب
    override fun headersBuilder(): Headers.Builder = super.headersBuilder()
        .add("Referer", "$baseUrl/")
        .add("Accept-Language", "ar,en;q=0.8")

    override fun getMangaUrl(manga: SManga): String = baseUrl + manga.url
    override fun getChapterUrl(chapter: SChapter): String = baseUrl + chapter.url

    // تحويل رد HTTP لصفحة HTML جاهزة للتحليل
    private fun Response.asDocument(): Document {
        val html = body?.string().orEmpty()
        if (!isSuccessful) throw Exception("HTTP $code من موقع Example")
        return Jsoup.parse(html, baseUrl)
    }

    // ... باقي الدوال تحت
}
```

ملاحظات:

- **`id`**: لو ما عرّفتوش، Tachiyomi بيولده من الاسم واللغة
  والرابط. احنا بنعرّفه صراحة عشان يفضل ثابت حتى لو غيرنا حاجة
  تانية بعدين.
- **`supportsLatest`**: لو الموقع مفيهوش قسم «أحدث»، خليها
  `false` ومتكتبش دوال الأحدث.
- **الهيدرز**: `Referer` بيخلي الموقع يحس إن الطلب جاي من
  صفحاته، وده بيحل مشاكل صور كتير. `Accept-Language` بيخلي
  الموقع يرد بالعربي لو بيبدل لغة حسب المتصفح.
- **روابط نسبية**: خزّن في `manga.url` المسار بس
  (`/series/one-piece`) مش الرابط الكامل. كده لو الموقع غيّر
  دومينه بعدين، تقدر تحدث `baseUrl` والأعمال المحفوظة تفضل شغالة.

### 5.2 فصل التحليل في ملف Parser منفصل (نصيحة مهمة)

في AzoraFly فصلنا تحليل HTML في ملف `AzoraFlyParser.kt` لوحده،
والكلاس الأساسي بيستخدمه. فايدة ده:

- تقدر تختبر التحليل باختبارات JVM سريعة من غير موبايل.
- لما الموقع يغير شكله، بتعدل ملف واحد واضح.
- الكود بيبقى مقروء ومش متلخبط.

الـ Parser بياخد `Document` (صفحة HTML محللة بـ JSoup) ويرجع
بيانات بسيطة (data class)، والكلاس بيحولها لـ `SManga` و`SChapter`.

### 5.3 الأكثر شعبية (Popular)

Tachiyomi بيناديها لما تفتح المصدر أول مرة:

```kotlin
override fun popularMangaRequest(page: Int): Request =
    GET("$baseUrl/popular?page=$page", headers)

override fun popularMangaParse(response: Response): MangasPage {
    val document = response.asDocument()
    val mangas = document.select("div.manga-card").map { card ->
        SManga.create().apply {
            url = card.selectFirst("a")!!.attr("href")          // /series/...
            title = card.selectFirst("h3")!!.text()
            thumbnail_url = card.selectFirst("img")?.absUrl("src")
        }
    }
    val hasNext = document.selectFirst("a.next-page") != null
    return MangasPage(mangas, hasNext)
}
```

- `page` بيبدأ من 1 وبيزيد كل ما المستخدم ينزل لتحت.
- `MangasPage(القائمة, هل_فيه_صفحة_تالية)`: لو رجعت `true`
  Tachiyomi هيطلب الصفحة اللي بعدها لما توصل لآخر القائمة.
  لو رجعت `true` غلط والموقع رجع نفس الصفحة، هتدخل في حلقة
  لا نهائية من التكرار. اتأكد من منطق «فيه صفحة تالية» كويس:
  زرار «التالي» موجود؟ عدد النتائج كامل (مثلًا 24)؟ رقم الصفحة
  الحالي أقل من آخر رقم ظاهر؟
- لو قسم الشعبية صفحة واحدة بس (زي AzoraFly)، ارجع `false`.
- `absUrl("src")` بتحول رابط الصورة النسبي لرابط كامل.
  وخد بالك من الصور الكسولة (lazy load): الرابط الحقيقي ممكن
  يكون في `data-src` بدل `src`. بص على HTML البطاقة في
  DevTools واتأكد.

### 5.4 أحدث الإصدارات (Latest)

نفس فكرة الشعبية، بس مرتبة بالأحدث. غالبًا صفحة الأرشيف
الافتراضية مرتبة بالأحدث أصلًا:

```kotlin
override fun latestUpdatesRequest(page: Int): Request =
    GET("$baseUrl/series?page=$page", headers)

override fun latestUpdatesParse(response: Response): MangasPage =
    archiveParse(response)   // نفس تحليل الأرشيف
```

### 5.5 البحث والفلاتر (Search & Filters)

```kotlin
override fun searchMangaRequest(
    page: Int,
    query: String,
    filters: FilterList,
): Request {
    val url = "$baseUrl/series".toHttpUrl().newBuilder()
        .addQueryParameter("page", page.toString())
    if (query.isNotBlank()) {
        url.addQueryParameter("search", query)
    }
    // قراءة فلتر التصنيف لو المستخدم اختار واحد
    val genre = filters.filterIsInstance<GenreFilter>().firstOrNull()
    genre?.selectedGenreId()?.let { url.addQueryParameter("genres", it) }
    return GET(url.build().toString(), headers)
}

override fun searchMangaParse(response: Response): MangasPage =
    archiveParse(response)
```

- اسم باراميتر البحث (`search` هنا) لازم تكتشفه من الموقع نفسه
  وانت بتفحصه (قسم 3). في AzoraFly الباراميتر مش موثق، فعملنا
  تجربة ذكية: نجرب أسماء شائعة (`search`, `q`, `query`...)
  ونقبل النتيجة اللي عناوينها مطابقة فعلًا لبحث المستخدم.
  دي حيلة اضطرارية، لو موقعك واضح استخدم الباراميتر الصح مباشرة.
- استخدم `toHttpUrl().newBuilder()` لبناء الرابط عشان النص العربي
  والمسافات تتشفر صح تلقائيًا. ما تلزقش نص البحث في الرابط بإيدك.

**الفلاتر** بتظهر للمستخدم في شاشة البحث (تصنيفات، حالة العمل،
ترتيب...). أبسط نوع هو قائمة اختيار:

```kotlin
override fun getFilterList(): FilterList = FilterList(
    Filter.Header("التصنيف"),
    GenreFilter(),
)

private class GenreFilter : Filter.Select<String>(
    "التصنيف",
    arrayOf("الكل", "أكشن", "رومانسي", "كوميدي"),
    0,
) {
    fun selectedGenreId(): String? = when (state) {
        1 -> "5"    // الرقم اللي الموقع بيستخدمه للأكشن في الرابط
        2 -> "8"    // رومانسي
        3 -> "12"   // كوميدي
        else -> null
    }
}
```

أرقام التصنيفات بتجيبها من روابط الموقع نفسه: دوس على تصنيف في
الموقع وبص على الرابط. ما تخترعش أرقام؛ لو مش متأكد من رقم
تصنيف، ما تضيفوش. (في AzoraFly ضفنا «رومانسي» بس لأن رقمه
الوحيد المؤكد من روابط الموقع.)

أنواع فلاتر تانية موجودة في الواجهة: `Filter.Text` (نص حر)،
`Filter.CheckBox`، `Filter.TriState` (تضمين/استبعاد/تجاهل)،
`Filter.Sort`. ابدأ بالبسيط وزوّد حسب حاجة الموقع.

### 5.6 تفاصيل العمل (Manga Details)

لما المستخدم يفتح عمل، Tachiyomi بيطلب تفاصيله الكاملة:

```kotlin
override fun mangaDetailsRequest(manga: SManga): Request =
    GET(baseUrl + manga.url, headers)

override fun mangaDetailsParse(response: Response): SManga {
    val document = response.asDocument()
    return SManga.create().apply {
        url = response.request.url.encodedPath
        title = document.selectFirst("h1.title")?.text().orEmpty()
        thumbnail_url = document.selectFirst("img.cover")?.absUrl("src")
        description = document.selectFirst("div.synopsis")?.text()
        author = document.selectFirst("span.author")?.text()
        artist = document.selectFirst("span.artist")?.text()
        genre = document.select("a.genre").joinToString(", ") { it.text() }
        status = when {
            document.text().contains("مكتملة") -> SManga.COMPLETED
            document.text().contains("مستمرة") -> SManga.ONGOING
            else -> SManga.UNKNOWN
        }
        initialized = true
    }
}
```

- `initialized = true` بتقول لـ Tachiyomi «التفاصيل كاملة،
  ما تطلبش تاني».
- حالة العمل: `SManga.ONGOING` (مستمرة)، `COMPLETED` (مكتملة)،
  وفيه كمان `LICENSED` و`PUBLISHING_FINISHED` و`CANCELLED`
  و`ON_HIATUS`. لو مش متأكد، `UNKNOWN` اختيار آمن.
- `genre` نص واحد مفصول بفواصل، مش قائمة.

### 5.7 قائمة الفصول (Chapter List)

```kotlin
override fun chapterListRequest(manga: SManga): Request =
    GET(baseUrl + manga.url, headers)

override fun chapterListParse(response: Response): List<SChapter> {
    val document = response.asDocument()
    return document.select("ul.chapters li a").map { link ->
        SChapter.create().apply {
            url = link.attr("href")
            name = link.text()                              // "الفصل 12"
            chapter_number = extractNumber(name)            // 12.0
            date_upload = parseDate(link.nextElementSibling()?.text())
        }
    }
}
```

نقط مهمة جدًا في الفصول:

- **الترتيب**: Tachiyomi بيتوقع الفصول مرتبة من الأحدث للأقدم
  (زي ما أغلب المواقع بتعرضها). لو الموقع بيعرضها من الأقدم،
  اعكس القائمة بـ `.reversed()`.
- **رقم الفصل `chapter_number`**: رقم عشري (Float). استخرجه من
  الاسم أو الرابط بتعبير منتظم (Regex):
  ```kotlin
  private fun extractNumber(name: String): Float =
      Regex("""(\d+(?:\.\d+)?)""").find(name)?.value?.toFloatOrNull() ?: -1f
  ```
  خد بالك من الفصول الخاصة: «12.5» فصل إضافي، و«المجلد 2 الفصل
  12» الرقم الأول مش رقم الفصل. بص على أسماء فصول الموقع الحقيقية
  واختبر الاستخراج عليها. لو معرفتش الرقم، ارجع `-1f` وTachiyomi
  هيحاول يستنتجه بنفسه.
- **تاريخ الفصل `date_upload`**: وقت بصيغة epoch milliseconds.
  المواقع العربية بتعرض تواريخ نسبية زي «منذ 3 أيام» أو «قبل
  ساعتين». هتحتاج دالة تحويل:
  ```kotlin
  private fun parseRelativeDate(text: String?): Long {
      if (text.isNullOrBlank()) return 0L
      val now = System.currentTimeMillis()
      val number = Regex("""\d+""").find(text)?.value?.toLongOrNull() ?: 1L
      val hour = 60L * 60 * 1000
      return when {
          "دقيقة" in text || "دقائق" in text -> now - number * 60 * 1000
          "ساعة" in text || "ساعات" in text -> now - number * hour
          "يوم" in text || "أيام" in text -> now - number * 24 * hour
          "أسبوع" in text || "أسابيع" in text -> now - number * 7 * 24 * hour
          "شهر" in text || "أشهر" in text -> now - number * 30 * 24 * hour
          "سنة" in text || "سنوات" in text -> now - number * 365 * 24 * hour
          else -> 0L
      }
  }
  ```
  ولو التاريخ مطلق زي `2026-12-01`، استخدم `SimpleDateFormat`.
  لو معرفتش التاريخ ارجع `0`، Tachiyomi هيعرضه من غير تاريخ
  بدل ما يبوظ.
- **الفصول المدفوعة**: لو الفصل مقفل، علّم اسمه بقفل:
  `name = "🔒 الفصل 50"` وسيبه في القائمة، ولما المستخدم يفتحه
  ارمِ رسالة واضحة (شوف قسم الصفحات). ممنوع تجاوز الدفع.
- **فصول كتير على صفحات**: بعض المواقع بتعرض أحدث 25 فصل بس في
  صفحة العمل والباقي بيتحمل بزر أو صفحات. لو كده، هتحتاج تتجاوز
  `fetchChapterList` وتجمع الفصول من كذا طلب، زي ما عملنا في
  AzoraFly (بنجرب `?page=2,3...` ونتوقف لما مفيش فصول جديدة).
  بص على كود AzoraFly كمثال عملي.

### 5.8 صفحات الفصل (Page List)

لما المستخدم يفتح فصل، Tachiyomi بيطلب روابط صور الصفحات:

```kotlin
override fun pageListRequest(chapter: SChapter): Request =
    GET(baseUrl + chapter.url, headers)

override fun pageListParse(response: Response): List<Page> {
    val document = response.asDocument()
    val imageUrls = document.select("div.reader img")
        .mapNotNull { it.absUrl("src").ifBlank { it.absUrl("data-src") } }
        .filter { it.isNotBlank() }
    if (imageUrls.isEmpty()) {
        throw Exception("لم يتم العثور على صفحات لهذا الفصل")
    }
    val chapterPath = response.request.url.encodedPath
    return imageUrls.mapIndexed { index, imageUrl ->
        Page(index, chapterPath, imageUrl)
    }
}
```

- `Page(index, chapterUrl, imageUrl)`: الرقم بيبدأ من صفر
  وبالترتيب. الترتيب هنا هو ترتيب القراءة، فاتأكد إن الصور
  جاية مرتبة من HTML أو رتبها برقم الصفحة في اسم الملف لو لزم.
- استبعد صور الواجهة (شعارات، أيقونات، إعلانات): حدد selector
  ضيق على حاوية القارئ بس، واستبعد الصور الصغيرة أو اللي رابطها
  فيه كلمات زي `logo` أو `banner`.
- لو الصفحات بتتحمل من API (JSON فيه روابط الصور)، حلل JSON
  بدل HTML. مكتبة `org.json` موجودة في Android نفسه، أو استخدم
  تعبير منتظم بسيط لاستخراج روابط الصور لو البنية ثابتة.
- رسالة الخطأ اللي بترميها في `Exception` هي اللي هتظهر
  للمستخدم، فخليها واضحة وبالعربي.

### 5.9 الصور و Referer

أحيانًا روابط الصور موجودة بس الصور ما بتتحملش في القارئ
(بتظهر مكسورة). السبب الشائع: سيرفر الصور بيرفض الطلبات اللي
مش جاية من الموقع نفسه (حماية hotlink). الحل إن طلبات الصور
تبعت هيدر `Referer` برابط الفصل أو الموقع. احنا حاطين
`Referer` عام في `headersBuilder` وده بيكفي غالبًا، وTachiyomi
بيستخدم هيدرز المصدر في تحميل الصور.

لو الصورة محتاجة رابطها ييجي من صفحة وسيطة (نادر)، فيه دالتين
`imageUrlRequest` و`imageUrlParse` لتجاوزهم. في أغلب المواقع
مش هتحتاجهم.

---

## 6. الاختبار قبل النشر

ما تنشرش extension ما جربتهاش. عندك 3 مستويات اختبار:

### 6.1 اختبارات الـ Parser (سريعة، على الكمبيوتر)

لو فصلت التحليل في Parser (قسم 5.2)، اكتب اختبارات في
`src/test/...` بHTML مصطنع بيحاكي بنية الموقع الحقيقية:

```kotlin
class ExampleParserTest {
    @Test
    fun `parses archive cards`() {
        val html = """
            <div class="manga-card">
              <a href="/series/one-piece"><h3>ون بيس</h3>
              <img src="https://example.com/covers/op.jpg"></a>
            </div>
        """.trimIndent()
        val cards = ExampleParser.parseCards(Jsoup.parse(html, "https://example.com"))
        assertEquals(1, cards.size)
        assertEquals("ون بيس", cards[0].title)
        assertEquals("/series/one-piece", cards[0].url)
    }
}
```

شغلها بـ:

```bash
gradle :extensions:ar:example:testDebugUnitTest
```

غطي على الأقل: بطاقات الأرشيف، التفاصيل، الفصول (أرقام وتواريخ)،
صور الصفحات، وحالة الفصل المدفوع لو موجودة. بص على
`AzoraFlyParserTest.kt` كمثال جاهز فيه 6 اختبارات.

### 6.2 بناء APK تجريبي وتثبيته على الموبايل

```bash
gradle :extensions:ar:example:assembleDebug
```

الـ APK هيطلع في
`extensions/ar/example/build/outputs/apk/debug/`.
انقله لموبايلك وثبته (اسمح بالتثبيت من مصادر غير معروفة لو طلب)،
وبعدين افتح Tachiyomi ← Browse ← Extensions، هتلاقي الـ extension
ظهرت. جرّب بنفسك:

- [ ] قسم الشعبية بيحمل وبيعرض أغلفة وعناوين صح
- [ ] قسم الأحدث بيحمل وبيكمل صفحات وانت بتنزل
- [ ] البحث بعنوان عربي وبعنوان إنجليزي بيرجع نتائج مطابقة
- [ ] الفلاتر شغالة (لو عملتها)
- [ ] فتح عمل بيعرض الوصف والتصنيفات والحالة والغلاف
- [ ] قائمة الفصول كاملة ومرتبة وأرقامها وتواريخها معقولة
- [ ] فتح فصل بيحمل الصفحات بالترتيب وبجودة كويسة
- [ ] فصل قديم وفصل حديث الاتنين شغالين
- [ ] إضافة عمل للمكتبة وتحديثه شغال

> ⚠️ نسخة الـ debug موقعة بمفتاح تجريبي. لو ثبتها وبعدين جيت
> تثبت نسخة النشر الموقعة بمفتاحك الثابت، Android هيرفض التحديث
> لاختلاف التوقيع، وهتحتاج تمسح نسخة الـ debug الأول. ده طبيعي
> ومش غلطة.

### 6.3 متابعة الأخطاء بـ Logcat

لو حاجة فشلت على الموبايل ومش فاهم ليه:

1. وصل الموبايل بالكمبيوتر وفعّل **USB debugging** من خيارات المطور.
2. افتح Android Studio ← تبويب **Logcat**، أو من سطر الأوامر:
   ```bash
   adb logcat | grep -i tachiyomi
   ```
3. اعمل الحركة اللي بتفشل في Tachiyomi وبص على رسالة الخطأ
   (stack trace). غالبًا هتلاقي اسم الدالة والسطر اللي وقع،
   أو كود HTTP زي 403 أو 404 بيقولك المشكلة فين.

كمان ممكن تضيف طباعة مؤقتة في الكود أثناء التطوير:
`android.util.Log.d("Example", "cards=${cards.size}")`
وبس امسحها قبل النشر.

---

## 7. النشر: من جهازك إلى Tachiyomi

### 7.1 مفتاح التوقيع والـ Secrets (مرة واحدة في العمر)

كل APK منشور لازم يتوقع بنفس المفتاح دايمًا، وإلا Android و
Tachiyomi هيرفضوا التحديثات. المفتاح ده **سرّك الشخصي**،
ما بيترفعش على GitHub أبدًا كنص واضح، بيتحط في **Secrets**
المشفرة.

لو لسه ما عملتش المفتاح (بيتعمل مرة واحدة للـ repository كله،
مش لكل موقع):

```bash
keytool -genkeypair -v \
  -keystore signingkey.jks \
  -alias mido \
  -keyalg EC -groupname secp256r1 -sigalg SHA256withECDSA \
  -validity 10000
```

هيطلب كلمة مرور للمخزن وكلمة مرور للمفتاح. **احفظ ملف
`signingkey.jks` وكلمات المرور في مكان آمن بره GitHub**
(مدير كلمات مرور + نسخة احتياطية). لو ضاعوا، مش هتقدر تحدث
الـ extensions المثبتة عند الناس أبدًا، وهتضطر تبدأ من الصفر
بحزم جديدة.

حوّل المفتاح لـ base64:

```bash
# Linux
base64 -w0 signingkey.jks
# macOS
base64 -i signingkey.jks
# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("signingkey.jks"))
```

قسّم ناتج الـ base64 بالترتيب إلى أجزاء، كل جزء بحد أقصى
700 حرف. عدد الأجزاء في المشروع ده 3 لأن مفتاح EC صغير،
والـ workflow هيجمعهم بنفس الترتيب قبل فك الـ base64.

وبعدين في GitHub: افتح الـ repository ← **Settings** ←
**Secrets and variables** ← **Actions** ← **New repository
secret**، وضيف الستة دول:

| الاسم | القيمة |
|---|---|
| `SIGNING_KEY_PART1` | أول 700 حرف من ناتج الـ base64 |
| `SIGNING_KEY_PART2` | الـ700 حرف اللي بعدهم |
| `SIGNING_KEY_PART3` | بقية ناتج الـ base64 |
| `ALIAS` | اسم المستعار (مثلًا `mido`) |
| `KEY_STORE_PASSWORD` | كلمة مرور مخزن المفاتيح |
| `KEY_PASSWORD` | كلمة مرور المفتاح |

ملف `.gitignore` في المشروع بيمنع رفع `*.jks` بالغلط، بس برضه
خليك حذر وما تحطش المفتاح جوه مجلد المشروع أصلًا.

### 7.2 دفع الكود إلى GitHub

```bash
git add extensions/ar/example
git commit -m "Add Example extension"
git push origin main
```

أو من واجهة GitHub على الويب لو بتعدل ملفات صغيرة. أول ما
تدفع على `main`، الـ workflow بيشتغل لوحده. وتقدر تشغله
يدويًا من تبويب **Actions** ← **Build and publish extensions**
← **Run workflow**.

### 7.3 إيه اللي بيحصل في GitHub Actions؟

ملف `.github/workflows/build.yml` بيعمل الخطوات دي تلقائيًا:

1. يسحب الكود من فرع `main`.
2. يثبت JDK 17 و **Gradle 8.9** (المثبت بالإصدار، لأن المشروع
   مفيهوش `gradle-wrapper.jar`).
3. يجمع أجزاء مفتاح التوقيع الثلاثة من الـ Secrets ويفك
   تشفيرها.
4. يبني كل وحدات الـ extensions بـ `gradle assembleRelease`
   ويوقعها بالمفتاح الثابت.
5. يشغل `scripts/generate_index.py` عشان يولد
   `index.min.json` و`index.json` وأيقونات `icon/<pkg>.png`
   من بيانات `extension.json` النصية.
6. ينشر الناتج في فرع **`repo`** في نفس الـ repository.

تابع التقدم من تبويب **Actions** في GitHub. لو خطوة فشلت، دوس
عليها واقرأ رسالة الخطأ؛ غالبًا سببها بسيط (قيمة مش متطابقة،
خطأ ترجمة في الكود، أو Secret ناقص).

### 7.4 التحقق من فرع `repo` والفهرس

بعد نجاح الـ workflow:

1. افتح الـ repository على GitHub وبدّل الفرع لـ `repo`.
   المفروض تلاقي: `index.min.json` و`index.json` ومجلد `apk/`
   فيه ملفات الـ APK ومجلد `icon/` فيه أيقونة لكل extension.
2. افتح رابط الفهرس في المتصفح واتأكد إنه بيرد وبيحتوي موقعك
   الجديد:
   `https://raw.githubusercontent.com/midoosman3200/mido-tachiyomi-extensions/repo/index.min.json`
3. اتأكد إن `code` و`version` واسم الـ APK في الفهرس مطابقين
   للي في `extension.json`.

### 7.5 إضافة الـ repository في Tachiyomi

مرة واحدة بس (وبعدها أي موقع جديد بيظهر تلقائيًا):

1. في Tachiyomi الأصلي (0.15.2+): **Settings** ← **Browse** ←
   **Extension repos** ← **Add**.
2. الصق الرابط:
   `https://raw.githubusercontent.com/midoosman3200/mido-tachiyomi-extensions/repo/index.min.json`
3. ارجع **Browse** ← **Extensions**، هتلاقي extensions بتاعتك.
   ثبّت اللي عايزه.
4. عند أول استخدام ممكن يطلب الثقة بالمصدر: اختر **Trust**،
   وفعّل المصدر **Enable** من قائمة المصادر لو لزم.

---

## 8. تحديث extension موجودة

لما تصلح غلطة أو الموقع يتغير:

1. عدّل الكود.
2. زوّد **`extVersionCode`** بواحد في `build.gradle.kts`
   (مثلًا من 1 إلى 2).
3. حدّث `extension.json` بما يطابق: `code` يبقى 2،
   و`version` تبقى `1.4.2`، واسم `apk` يبقى
   `tachiyomi-ar.example-v1.4.2.apk`.
4. ادفع على `main`، والـ workflow هينشر التحديث، وهيظهر
   للمستخدمين جوه Tachiyomi كتحديث متاح.

قواعد ذهبية ما تتكسرش أبدًا بعد النشر:

- ما تغيرش **حزمة** الـ extension.
- ما تغيرش **`id`** المصدر.
- ما تغيرش **مفتاح التوقيع**.
- `versionName` دايمًا بيبدأ بـ `1.4.`.
- كل تحديث لازم `extVersionCode` أكبر من اللي قبله، وإلا
  Tachiyomi مش هيشوفه كتحديث.

---

## 9. استكشاف الأخطاء الشائعة

### الـ extension مش ظاهرة في Tachiyomi أصلًا

- اتأكد إن رابط الـ repository مضاف صح وبيفتح في المتصفح.
- اتأكد إن الـ workflow نجح وفرع `repo` اتحدث فعلًا.
- اتأكد إن `index.min.json` فيه مدخل لموقعك.
- اسحب لتحت في شاشة Extensions لتحديث القائمة، أو اقفل
  Tachiyomi وافتحه.
- اتأكد إن إصدار Tachiyomi عندك 0.15.2 أو 0.15.3 (الأصلي).
  على Mihon الحديث الـ extensions دي مش هتظهر/تشتغل لأن
  الصيغة مختلفة.

### ظهرت بس التثبيت فشل

- غالبًا تعارض توقيع: عندك نسخة debug قديمة مثبتة. امسحها
  الأول وبعدين ثبّت نسخة النشر.
- أو اسم الـ APK في الفهرس مش مطابق للملف الموجود في فرع
  `repo` (راجع `extension.json`).

### بتفتح بس القوائم فاضية

- الـ selectors غلط أو الموقع غيّر بنيته. افتح الموقع في
  المتصفح وقارن HTML الحالي باللي الكود بيدور عليه.
- الموقع بيحمل المحتوى بـ JavaScript وانت بتحلل HTML فاضي.
  ارجع لتبويب Network ودور على API.
- الموقع بيرد بصفحة تحقق Cloudflare بدل المحتوى (شوف تحت).

### خطأ HTTP 403 (ممنوع)

- الموقع بيحجب الطلبات اللي شكلها مش متصفح. اتأكد من هيدرز
  `Referer` و`Accept-Language`، وإن `baseUrl` هو الدومين
  الحالي الصح (مش دومين قديم بيحول).
- ممكن يكون Cloudflare: افتح الموقع من WebView جوه Tachiyomi
  (من صفحة المصدر) وعدّي التحقق بنفسك، وبعدها جرّب تاني.
  لو التحقق بيظهر كل مرة، الموقع ده صعب يبقى extension مستقرة،
  وممنوع نحاول نتجاوز الحماية برمجيًا.

### خطأ HTTP 404

- الرابط غلط: مسار العمل أو الفصل اتغير، أو `baseUrl` ناقص
  `https://`، أو فيه شرطة مائلة زيادة/ناقصة لما بتلزق
  `baseUrl + manga.url`. خلي `manga.url` دايمًا يبدأ بـ `/`
  و`baseUrl` من غير `/` في الآخر.

### الصفحات بتفتح بس الصور مكسورة

- سيرفر الصور محتاج `Referer`. اتأكد إنه بيتبعت (قسم 5.9).
- روابط الصور نسبية ومش متحولة لرابط كامل: استخدم `absUrl`.
- الرابط الحقيقي في `data-src` وانت بتاخد `src` اللي فيه
  صورة placeholder. بص على HTML القارئ في DevTools.

### الفصول ناقصة (أحدث 25 بس مثلًا)

- الموقع بيقسم الفصول على صفحات أو بيحملها بزر «عرض الكل».
  دور في Network على طلب بيجيب بقية الفصول، أو جرّب باراميتر
  صفحات على رابط العمل. مثال عملي في كود AzoraFly
  (`fetchChapterList`).

### أرقام الفصول أو ترتيبها ملخبط

- راجع استخراج الرقم من الاسم (المجلد قبل الفصل، فصول
  إضافية `.5`، أرقام عربية مشرقية ١٢٣ ممكن تحتاج تحويل).
- اتأكد من ترتيب القائمة: الأحدث أولًا.

### الـ workflow فشل على GitHub

- افتح تبويب Actions واقرأ أول خطأ أحمر.
- `Signing key secrets are missing`: واحد أو أكتر من أسرار
  أجزاء مفتاح التوقيع مش مضاف أو اسمه غلط (الأسماء حساسة
  لحالة الحروف).
- خطأ ترجمة Kotlin: غالبًا خطأ كتابة أو import ناقص؛ الرسالة
  بتقول الملف والسطر.
- `APK not found`: اسم الـ APK في `extension.json` مش مطابق
  لاسم الملف الناتج من `build.gradle.kts`.

---

## 10. الصيانة: لما الموقع يغير شكله

المواقع بتتغير، والـ extension اللي شغالة النهاردة ممكن تقف
بكرة. دي طبيعة الشغلانة، والتعامل معاها بسيط:

1. **اتأكد إن المشكلة من الموقع فعلًا**: افتحه في المتصفح،
   شوف شكله اتغير؟ الدومين اتغير؟ بقى ورا Cloudflare؟
2. **قارن HTML الجديد بالـ selectors بتاعتك** في DevTools،
   وحدّث الـ Parser.
3. **حدّث اختبارات الـ Parser** بالبنية الجديدة عشان الغلطة
   ما ترجعش.
4. **زوّد `extVersionCode`** وحدّث `extension.json` وادفع.
   التحديث هيوصل للمستخدمين تلقائيًا.
5. لو الدومين اتغير بس المسارات زي ما هي، عدّل `baseUrl` في
   الكود و`extension.json` بس، والأعمال المحفوظة هتفضل شغالة
   لأننا بنخزن المسارات النسبية.

نصايح تخلي الصيانة أسهل من الأول:

- اختار selectors ثابتة (class واضح خاص بالعنصر) وابعد عن
  الاعتماد على ترتيب العناصر أو classes شكلية بتتغير مع كل
  تحديث تصميم.
- خلي التحليل كله في ملف Parser واحد، واكتب تعليق فوق كل
  selector بيشرح هو بيجيب إيه.
- ما تعتمدش على نصوص عربية حرفية في المنطق إلا للضرورة
  (زي حالة العمل)، ولو اعتمدت خلي البديل الآمن موجود.

---

## 11. قائمة مراجعة سريعة لكل موقع جديد

- [ ] فحصت الموقع: روابط، بحث، صفحات، صور، SSR ولا API
- [ ] راجعت `robots.txt` والشروط، والمحتوى عام بس
- [ ] اخترت اسم المجلد والحزمة و`id` ثابت وفريد
- [ ] عملت `build.gradle.kts` و`extension.json` و`AndroidManifest.xml`
      والقيم متطابقة بينهم حرفيًا
- [ ] الأيقونة ملفات XML نصية وحقول `iconLetter`/الألوان مضبوطة
- [ ] كتبت دوال: popular / latest / search+filters / details /
      chapters / pages، والهيدرز فيها `Referer`
- [ ] الفصول مرتبة الأحدث أولًا، أرقامها وتواريخها صح،
      والمدفوع معلّم بقفل من غير تجاوز
- [ ] اختبارات Parser ناجحة
- [ ] جربت APK debug على الموبايل وكل بنود قسم 6.2 تمام
- [ ] دفعت على `main` والـ workflow نجح
- [ ] اتأكدت من فرع `repo` والفهرس والرابط
- [ ] الـ extension ظهرت في Tachiyomi واتثبتت واشتغلت

لو مشيت على القائمة دي كل مرة، هتضيف مواقع جديدة بثقة ومن غير
مفاجآت. بالتوفيق يا ميدو، وكل موقع جديد هيبقى أسهل من اللي قبله.
