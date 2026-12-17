// D-Zelo website translations.
// English is read from the page itself (index.html is the English source),
// so only Kurdish (Kurmancî) and Arabic live here, plus the strings app.js builds.
// Terms follow the app's own wording (app/src/main/java/com/zelloD/ui/Localization.kt).

(() => {
  const LANGS = ["en", "ku", "ar"];
  const RTL = ["ar"];
  const STORE = "dzelo-lang";

  const GH = "https://github.com/Torevar4X/D-zelo";
  const a = (href, text) => `<a href="${href}" rel="noopener">${text}</a>`;

  // Strings built in JavaScript ({v} version, {size} size, {abi} CPU type)
  const JS = {
    en: {
      "js.latest": "Latest version", "js.version": "Version {v}", "js.sizeApk": "{size} APK",
      "js.download": "Download · {size}", "js.downloadApk": "Download APK", "js.recommended": "Recommended",
      "js.mb": "MB", "js.aria": "Download D-Zelo {v} for Android ({abi}, {size})"
    },
    ku: {
      "js.latest": "Guhertoya herî nû", "js.version": "Guherto {v}", "js.sizeApk": "{size} APK",
      "js.download": "Daxîne · {size}", "js.downloadApk": "APK daxîne", "js.recommended": "Pêşniyarkirî",
      "js.mb": "MB", "js.aria": "D-Zelo {v} ji bo Android daxîne ({abi}, {size})"
    },
    ar: {
      "js.latest": "أحدث إصدار", "js.version": "الإصدار {v}", "js.sizeApk": "ملف APK بحجم {size}",
      "js.download": "تنزيل · {size}", "js.downloadApk": "تنزيل APK", "js.recommended": "موصى به",
      "js.mb": "ميغابايت", "js.aria": "تنزيل D-Zelo {v} لأندرويد ({abi}، {size})"
    }
  };

  const DICT = {
    ku: {
      "meta.title": "D-Zelo: Daxênera vîdyo û dengan a belaş ji bo Android",
      "meta.desc": "D-Zelo sepaneke Android a belaş û çavkaniya vekirî ye ku vîdyo û dengan ji hezaran malperan dadixe. Heta 4K, MP3 û M4A, lîsteyên lêdanê û binnivîs, bê reklam û bê şopandin.",
      "skip": "Derbasî naverokê bibe",
      "brand.aria": "Rûpela sereke ya D-Zelo",
      "lang.label": "Ziman",
      "nav.features": "Taybetmendî",
      "nav.how": "Çawa dixebite",
      "nav.faq": "Pirs",
      "nav.download": "Daxistin",

      "hero.eyebrow": "Belaş û çavkaniya vekirî · Android",
      "hero.title": 'Her vîdyo an stranê daxîne. <span class="lime">Her û her bihêle.</span>',
      "hero.lede": "D-Zelo vîdyo û dengan ji hezaran malperan rasterast li ser telefona te dadixe, heta bi kalîteya 4K an jî wekî MP3. Bê reklam, bê hesab, bê şopandin.",
      "hero.cta": "Ji bo Android daxîne",
      "hero.source": "Koda çavkaniyê",
      "hero.other": "Guhertoyên din",
      "hero.chipPlaylists": "Lîste",
      "trust.ads": "Bê reklam û şopîner",
      "trust.oss": "Çavkaniya vekirî ya GPL-3.0",
      "trust.account": "Hesab ne pêwîst e",

      "features.kicker": "Taybetmendî",
      "features.title": 'Her tiştê ku pêwîst e, <span class="lime">tiştekî zêde tune</span>',
      "features.sub": "Bi hêza yt-dlp û FFmpeg, di sepaneke Android a hêsan û bilez de.",
      "f1.t": "Bi parvekirinê daxîne",
      "f1.d": "Di her sepanê de li Parve bike (Share) bitikîne û D&#8209;Zelo hilbijêre. Daxistin yekser dest pê dike.",
      "f2.t": "Vîdyo heta 4K",
      "f2.d": "MP4 an WEBM bi 480p, 720p, 1080p, 1440p, 2160p, an jî bi kalîteya herî baş a heyî.",
      "f3.t": "Tenê deng",
      "f3.d": "Dengê vîdyoyê wekî MP3 an M4A derxe, ji bo her lêdereke muzîkê amade.",
      "f4.t": "Lîsteyên temam",
      "f4.d": "Lîsteyeke lêdanê (playlist) ya temam bi carekê daxîne.",
      "f5.t": "Binnivîsên hundirîn",
      "f5.d": "Binnivîsan (subtitles) di nav pelê vîdyoyê de bihêle.",
      "f6.t": "Di paşxanê de dixebite",
      "f6.d": "Dema tu sepanên din bi kar tînî, agahdariyek pêşveçûna daxistinê nîşanî te dide.",
      "f7.t": "Dîrok û vebijarkên sereke",
      "f7.d": "Daxistinên xwe yên berê bibîne, û format û kalîteya xwe ya bijare tomar bike.",
      "f8.t": "3 ziman",
      "f8.d": 'Îngilîzî, Kurdî (Kurmancî) û <bdi lang="ar">العربية</bdi>.',

      "how.kicker": "Çawa dixebite",
      "how.title": 'Sê tikandin <span class="lime">ji zencîreyê heta pelê</span>',
      "s1.t": "Zencîreyekê bixe an parve bike",
      "s1.d": "Zencîreyê bixe nav D&#8209;Zelo, an jî wê ji YouTube, TikTok, Instagram an geroka xwe parve bike.",
      "s2.t": "Format û kalîteyê hilbijêre",
      "s2.d": "Vîdyo an deng, ji 480p heta 4K, bi vebijarkên lîsteyê û binnivîsan.",
      "s3.t": "Daxîne",
      "s3.d": "Daxistin di paşxanê de dixebite û pel li ser telefona te tê tomarkirin.",

      "dl.kicker": "Daxistin",
      "dl.title": '<span class="lime">D-Zelo</span> <span data-release="version-inline"></span> bistîne',
      "dl.sub": "Pelê ku li gorî telefona te ye hilbijêre. Ne bawer î? <strong>arm64-v8a</strong> hilbijêre; ew ji bo hema hema hemû telefonên van salên dawî guncaw e.",
      "apk.arm64": "Piraniya telefonan (64-bit)",
      "apk.v7a": "Telefonên kevn ên 32-bit",
      "apk.x86": "Emulator û Chromebook",
      "install.title": "Sazkirina APK-ê",
      "install.s1": "Pelê daxistî ji agahdariyan an ji peldanka <strong>Downloads</strong> veke.",
      "install.s2": "Eger Android bipirse, destûrê bide geroka xwe ku <strong>sepanên nenas saz bike</strong> (install unknown apps).",
      "install.s3": "Eger Play Protect bibêje ku sepan nenas e, li <strong>More details → Install anyway</strong> bitikîne. Ev peyam xuya dibe ji ber ku D&#8209;Zelo ne li ser Google Play e.",
      "install.foot": `Dixwazî pelê xwe kontrol bikî? Wî bi ${a(GH + "/releases/latest/download/SHA256SUMS.txt", "checksumên SHA-256")} re berhev bike. ${a(GH + "/releases", "Hemû weşan û guhertinan")} bibîne.`,

      "oss.kicker": "Çavkaniya vekirî",
      "oss.title": 'Tiştek veşartî tune. <span class="lime">Her rêzekê bixwîne.</span>',
      "oss.sub": "D-Zelo di bin lîsansa GPL-3.0 de ye. Kod giştî ye, her weşan rasterast ji wê kodê li ser GitHub tê avakirin, û tu azad î ku wê bixwînî, biguherînî û parve bikî.",
      "oss.star": "Li GitHub stêrkê bide",
      "oss.bug": "Çewtiyekê ragihîne",
      "oss.l1": "<strong>Bê reklam, bê analîtîk.</strong> Di sepanê de tu pirtûkxaneyên şopandinê tune ne.",
      "oss.l2": "<strong>Bê hesab.</strong> Saz bike û dest bi daxistinê bike.",
      "oss.l3": "<strong>Weşanên zelal.</strong> APK-yên îmzekirî bi GitHub Actions ji koda giştî tên avakirin.",
      "oss.l4": "<strong>Li ser amûrên pêbawer hatiye avakirin:</strong> yt-dlp û FFmpeg.",

      "faq.kicker": "Pirs",
      "faq.title": "Pirs û bersiv",
      "faq.q1": "Gelo D-Zelo belaş e?",
      "faq.a1": "Erê. Ew belaş û çavkaniya vekirî ye di bin lîsansa GPL-3.0 de, bê reklam, bê abonetî û bê kirînên di nav sepanê de.",
      "faq.q2": "Sazkirina wê ewle ye?",
      "faq.a2": "Hemû koda çavkaniyê li ser GitHub giştî ye, û her APK bi xebatkareke otomatîk a GitHub ji wê kodê tê avakirin û îmzekirin. Her weşan checksumên SHA-256 dide da ku tu daxistina xwe kontrol bikî. D-Zelo tenê ji vê malperê an ji weşanên fermî yên GitHub daxîne.",
      "faq.q3": "Çima ne li ser Google Play e?",
      "faq.a3": "Polîtîkayên Google Play destûrê nadin sepanên ku ji YouTube dadixin, loma D-Zelo rasterast wekî APK tê belavkirin. Ji ber vê jî Android ji te dipirse ku destûrê bidî sazkirina sepanên nenas.",
      "faq.q4": "Kîjan APK daxînim?",
      "faq.a4": "Ji bo hema hema her telefoneke van çend salên dawî <strong>arm64-v8a</strong> hilbijêre. <strong>armeabi-v7a</strong> tenê ji bo telefonên kevn ên 32-bit e, û <strong>x86_64</strong> ji bo emulator an Chromebookên x86 e. Eger yek saz nebe, yeke din biceribîne.",
      "faq.q5": "Guhertoya iPhone heye?",
      "faq.a5": "Na. D-Zelo tenê ji bo Android e (Android 7.0 an nûtir).",
      "faq.q6": "Ez çawa nû bikim?",
      "faq.a6": `APK-ya herî nû ji vê rûpelê daxîne û li ser ya kevn saz bike. Dîrok û sazkariyên te tên parastin. Ji bo guhertoyên nû, li ${a(GH + "/releases", "weşanên GitHub")} binêre.`,
      "faq.q7": "Daxistina vîdyoyan qanûnî ye?",
      "faq.a7": "Ev girêdayî naverokê û welatê te ye. Tenê naveroka ku ya te ye an destûra te heye daxîne, û şertên malperên ku tu bi kar tînî bişopîne. D-Zelo amûrek e, û berpirsiyariya bikaranînê ya te ye.",

      "final.title": 'Amade yî ku <span class="lime">her tiştî daxînî?</span>',
      "final.sub": "Belaş, çavkaniya vekirî, bê reklam. Android 7.0+.",
      "footer.text": `Nermalava azad di bin ${a(GH + "/blob/main/LICENSE", "GPL-3.0")} de. Bi ${a("https://github.com/yt-dlp/yt-dlp", "yt-dlp")} û ${a("https://ffmpeg.org/", "FFmpeg")} hatiye avakirin.`,
      "footer.gh": "D-Zelo li ser GitHub"
    },

    ar: {
      "meta.title": "D-Zelo: تطبيق مجاني لتنزيل الفيديو والصوت على أندرويد",
      "meta.desc": "D-Zelo تطبيق أندرويد مجاني ومفتوح المصدر لتنزيل الفيديو والصوت من آلاف المواقع. دقة تصل إلى 4K، وصيغ MP3 وM4A، وقوائم التشغيل والترجمات، بلا إعلانات ولا تتبّع.",
      "skip": "انتقل إلى المحتوى",
      "brand.aria": "الصفحة الرئيسية لـ D-Zelo",
      "lang.label": "اللغة",
      "nav.features": "المميزات",
      "nav.how": "كيف يعمل",
      "nav.faq": "الأسئلة الشائعة",
      "nav.download": "تنزيل",

      "hero.eyebrow": "مجاني ومفتوح المصدر · أندرويد",
      "hero.title": 'نزّل أي فيديو أو أغنية. <span class="lime">واحتفظ بها للأبد.</span>',
      "hero.lede": "يحفظ D-Zelo الفيديو والصوت من آلاف المواقع مباشرةً على هاتفك، بدقة تصل إلى 4K أو بصيغة MP3. بلا إعلانات، بلا حساب، بلا تتبّع.",
      "hero.cta": "تنزيل لأندرويد",
      "hero.source": "الشيفرة المصدرية",
      "hero.other": "إصدارات أخرى",
      "hero.chipPlaylists": "قوائم التشغيل",
      "trust.ads": "بلا إعلانات أو أدوات تتبّع",
      "trust.oss": "مفتوح المصدر بترخيص GPL-3.0",
      "trust.account": "لا حاجة إلى حساب",

      "features.kicker": "المميزات",
      "features.title": 'كل ما تحتاجه، <span class="lime">ولا شيء زائد</span>',
      "features.sub": "مبني على yt-dlp وFFmpeg، في تطبيق أندرويد بسيط وسريع.",
      "f1.t": "التنزيل بالمشاركة",
      "f1.d": "في أي تطبيق، اضغط «مشاركة» واختر D&#8209;Zelo، وسيبدأ التنزيل فورًا.",
      "f2.t": "فيديو بدقة تصل إلى 4K",
      "f2.d": "بصيغة MP4 أو WEBM بدقة 480p أو 720p أو 1080p أو 1440p أو 2160p، أو بأفضل جودة متاحة.",
      "f3.t": "الصوت فقط",
      "f3.d": "استخرج الصوت بصيغة MP3 أو M4A، جاهزًا لأي مشغّل موسيقى.",
      "f4.t": "قوائم تشغيل كاملة",
      "f4.d": "نزّل قائمة تشغيل كاملة دفعةً واحدة.",
      "f5.t": "ترجمات مدمجة",
      "f5.d": "احتفظ بالترجمة داخل ملف الفيديو نفسه.",
      "f6.t": "يعمل في الخلفية",
      "f6.d": "يُطلعك إشعار على تقدّم التنزيل بينما تستخدم تطبيقات أخرى.",
      "f7.t": "السجل والإعدادات الافتراضية",
      "f7.d": "اعثر على تنزيلاتك السابقة، واحفظ الصيغة والجودة المفضّلتين لديك.",
      "f8.t": "3 لغات",
      "f8.d": "الإنجليزية، والكردية (الكرمانجية)، والعربية.",

      "how.kicker": "كيف يعمل",
      "how.title": 'ثلاث نقرات <span class="lime">من الرابط إلى الملف</span>',
      "s1.t": "الصق رابطًا أو شاركه",
      "s1.d": "الصق الرابط في D&#8209;Zelo، أو شاركه من يوتيوب أو تيك توك أو إنستغرام أو متصفحك.",
      "s2.t": "اختر الصيغة والجودة",
      "s2.d": "فيديو أو صوت، من 480p حتى 4K، مع خيارات قوائم التشغيل والترجمة.",
      "s3.t": "نزّل",
      "s3.d": "يعمل التنزيل في الخلفية، ويُحفظ الملف على هاتفك.",

      "dl.kicker": "تنزيل",
      "dl.title": 'احصل على <span class="lime">D-Zelo</span> <span data-release="version-inline"></span>',
      "dl.sub": "اختر الملف المناسب لهاتفك. لست متأكدًا؟ اختر <strong>arm64-v8a</strong>، فهو يناسب معظم الهواتف الصادرة في السنوات الأخيرة.",
      "apk.arm64": "معظم الهواتف (64 بت)",
      "apk.v7a": "الهواتف القديمة (32 بت)",
      "apk.x86": "المحاكيات وأجهزة Chromebook",
      "install.title": "تثبيت ملف APK",
      "install.s1": "افتح الملف الذي نزّلته من الإشعارات أو من مجلد <strong>التنزيلات</strong>.",
      "install.s2": "إذا طلب أندرويد ذلك، فاسمح لمتصفحك بـ<strong>تثبيت التطبيقات غير المعروفة</strong>.",
      "install.s3": "إذا ظهرت رسالة من Play Protect تقول إن التطبيق غير معروف، فاضغط <strong>مزيد من التفاصيل ← التثبيت على أي حال</strong>. تظهر هذه الرسالة لأن D&#8209;Zelo غير موجود على Google Play.",
      "install.foot": `هل تريد التحقق من الملف؟ قارنه بـ${a(GH + "/releases/latest/download/SHA256SUMS.txt", "بصمات SHA-256")}. واطّلع على ${a(GH + "/releases", "جميع الإصدارات وسجلات التغييرات")}.`,

      "oss.kicker": "مفتوح المصدر",
      "oss.title": 'لا شيء مخفي. <span class="lime">اقرأ كل سطر.</span>',
      "oss.sub": "يُرخَّص D-Zelo بموجب GPL-3.0. الشيفرة متاحة للجميع، وكل إصدار يُبنى على GitHub من هذه الشيفرة مباشرةً، ولك الحرية في دراستها وتعديلها ومشاركتها.",
      "oss.star": "ضع نجمة على GitHub",
      "oss.bug": "الإبلاغ عن خطأ",
      "oss.l1": "<strong>بلا إعلانات ولا تحليلات.</strong> لا يحتوي التطبيق على أي مكتبات تتبّع.",
      "oss.l2": "<strong>بلا حساب.</strong> ثبّته وابدأ التنزيل.",
      "oss.l3": "<strong>إصدارات شفافة.</strong> تُبنى ملفات APK الموقّعة عبر GitHub Actions من الشيفرة العامة.",
      "oss.l4": "<strong>مبني على أدوات موثوقة:</strong> yt-dlp وFFmpeg.",

      "faq.kicker": "الأسئلة الشائعة",
      "faq.title": "أسئلة وأجوبة",
      "faq.q1": "هل D-Zelo مجاني؟",
      "faq.a1": "نعم. هو مجاني ومفتوح المصدر بترخيص GPL-3.0، بلا إعلانات ولا اشتراكات ولا مشتريات داخل التطبيق.",
      "faq.q2": "هل تثبيته آمن؟",
      "faq.a2": "الشيفرة المصدرية كاملةً متاحة على GitHub، وكل ملف APK يُبنى ويُوقَّع تلقائيًا عبر GitHub من تلك الشيفرة. ويتضمن كل إصدار بصمات SHA-256 لتتحقق من الملف الذي نزّلته. نزّل D-Zelo فقط من هذا الموقع أو من صفحة الإصدارات الرسمية على GitHub.",
      "faq.q3": "لماذا ليس على Google Play؟",
      "faq.a3": "لا تسمح سياسات Google Play بالتطبيقات التي تنزّل من يوتيوب، لذلك يُوزَّع D-Zelo مباشرةً كملف APK. ولهذا السبب أيضًا يطلب منك أندرويد السماح بتثبيت التطبيقات غير المعروفة.",
      "faq.q4": "أي ملف APK أنزّل؟",
      "faq.a4": "اختر <strong>arm64-v8a</strong> لأي هاتف تقريبًا صدر في السنوات الأخيرة. واختر <strong>armeabi-v7a</strong> للهواتف القديمة بنظام 32 بت فقط، و<strong>x86_64</strong> للمحاكيات أو أجهزة Chromebook بمعالج x86. إذا لم يُثبَّت أحدها، فجرّب غيره.",
      "faq.q5": "هل يوجد إصدار للآيفون؟",
      "faq.a5": "لا. D-Zelo متاح لأندرويد فقط (أندرويد 7.0 أو أحدث).",
      "faq.q6": "كيف أحدّث التطبيق؟",
      "faq.a6": `نزّل أحدث ملف APK من هذه الصفحة وثبّته فوق النسخة القديمة، وسيُحتفظ بسجلك وإعداداتك. تابع ${a(GH + "/releases", "إصدارات GitHub")} لتعرف بالإصدارات الجديدة.`,
      "faq.q7": "هل تنزيل الفيديوهات قانوني؟",
      "faq.a7": "يعتمد ذلك على المحتوى وعلى البلد الذي تعيش فيه. نزّل فقط المحتوى الذي تملكه أو لديك إذن بحفظه، والتزم بشروط المواقع التي تستخدمها. D-Zelo أداة، وأنت مسؤول عن طريقة استخدامها.",

      "final.title": 'هل أنت مستعد <span class="lime">لتنزيل أي شيء؟</span>',
      "final.sub": "مجاني، مفتوح المصدر، بلا إعلانات. أندرويد 7.0 أو أحدث.",
      "footer.text": `برنامج حر بترخيص ${a(GH + "/blob/main/LICENSE", "GPL-3.0")}. مبني على ${a("https://github.com/yt-dlp/yt-dlp", "yt-dlp")} و${a("https://ffmpeg.org/", "FFmpeg")}.`,
      "footer.gh": "D-Zelo على GitHub"
    }
  };

  // Shared keys that reuse another key's text
  const ALIAS = { "final.cta": "hero.cta" };

  const lang = LANGS.includes(document.documentElement.lang) ? document.documentElement.lang : "en";
  const en = {};

  function t(key, vars) {
    const k = ALIAS[key] || key;
    let s = (lang !== "en" && DICT[lang] && DICT[lang][k]) ||
            (JS[lang] && JS[lang][k]) || en[k] || JS.en[k] || "";
    if (vars) Object.keys(vars).forEach((v) => { s = s.split(`{${v}}`).join(vars[v]); });
    return s;
  }

  function apply() {
    // Capture English from the page, then replace with the chosen language
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.dataset.i18n;
      if (!(key in en)) en[key] = el.innerHTML;
      if (lang !== "en") {
        const v = t(key);
        if (v) el.innerHTML = v;
      }
    });
    document.querySelectorAll("[data-i18n-attr]").forEach((el) => {
      el.dataset.i18nAttr.split(";").forEach((pair) => {
        const [attr, key] = pair.split(":").map((s) => s.trim());
        if (!attr || !key) return;
        if (!(key in en)) en[key] = el.getAttribute(attr) || "";
        if (lang !== "en") {
          const v = t(key);
          if (v) el.setAttribute(attr, v);
        }
      });
    });
    if (lang !== "en") {
      document.title = t("meta.title");
      const desc = document.querySelector('meta[name="description"]');
      if (desc) desc.setAttribute("content", t("meta.desc"));
    }

    // Language menu: mark the current language
    document.querySelectorAll(".lang-menu a[hreflang]").forEach((link) => {
      if (link.hreflang === lang) link.setAttribute("aria-current", "true");
      else link.removeAttribute("aria-current");
    });
    const current = document.querySelector(".lang-current");
    if (current) current.textContent = { en: "EN", ku: "KU", ar: "ع" }[lang];

    document.documentElement.classList.remove("i18n-pending");
  }

  // Remember an explicit choice (?lang=xx) for next visits
  try {
    const q = new URLSearchParams(location.search).get("lang");
    if (LANGS.includes(q)) localStorage.setItem(STORE, q);
  } catch (_) { /* ignore */ }

  apply();
  window.DZ_I18N = { lang, dir: RTL.includes(lang) ? "rtl" : "ltr", t };
})();
