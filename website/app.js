// D-Zelo download page.
// Fills in the latest release version and APK sizes from GitHub, and points
// the main buttons at the APK that fits the visitor's device.
// Without JavaScript or if GitHub is unreachable, every link still works:
// they all point at /releases/latest/download/<file>.

(() => {
  const REPO = "Torevar4X/D-zelo";
  const API = `https://api.github.com/repos/${REPO}/releases/latest`;
  const CACHE_KEY = "dzelo-release-v1";
  const CACHE_MS = 30 * 60 * 1000;
  const ABIS = ["arm64-v8a", "armeabi-v7a", "x86_64"];

  const $all = (sel) => Array.from(document.querySelectorAll(sel));
  const setText = (key, text) => $all(`[data-release="${key}"]`).forEach((el) => { el.textContent = text; });
  const i18n = window.DZ_I18N || { t: (k, v) => k };
  const t = i18n.t;
  const mb = (bytes) => `${(bytes / 1048576).toFixed(0)} ${t("js.mb")}`;

  // Language menu: close on Escape or a click outside
  const langMenu = document.querySelector(".lang-menu");
  if (langMenu) {
    document.addEventListener("click", (e) => { if (!langMenu.contains(e.target)) langMenu.open = false; });
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape" && langMenu.open) { langMenu.open = false; langMenu.querySelector("summary").focus(); }
    });
  }

  // Sticky nav border once the page scrolls
  const nav = document.querySelector(".nav");
  const onScroll = () => nav && nav.classList.toggle("scrolled", window.scrollY > 8);
  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

  // Pick the APK for this device. Chrome on Android exposes the CPU through
  // User-Agent Client Hints; everything else gets arm64-v8a, which fits most phones.
  async function detectAbi() {
    try {
      // Only phones/tablets running Android get a tailored pick. Desktop visitors are
      // usually fetching the file for a phone, so they get the common arm64-v8a build.
      const isAndroid = /Android/i.test(navigator.userAgent) ||
        (navigator.userAgentData && navigator.userAgentData.platform === "Android");
      if (!isAndroid) return "arm64-v8a";

      const uad = navigator.userAgentData;
      if (uad && uad.getHighEntropyValues) {
        const { architecture, bitness } = await uad.getHighEntropyValues(["architecture", "bitness"]);
        if (architecture === "x86") return bitness === "64" ? "x86_64" : null;
        if (architecture === "arm") return bitness === "32" ? "armeabi-v7a" : "arm64-v8a";
      }
      const ua = navigator.userAgent;
      if (/Android/i.test(ua) && /armv7|armv8l/i.test(ua) && !/aarch64|arm64/i.test(ua)) return "armeabi-v7a";
    } catch (_) { /* fall through */ }
    return "arm64-v8a";
  }

  async function loadRelease() {
    try {
      const cached = JSON.parse(sessionStorage.getItem(CACHE_KEY) || "null");
      if (cached && Date.now() - cached.t < CACHE_MS) return cached.data;
    } catch (_) { /* ignore */ }

    const res = await fetch(API, { headers: { Accept: "application/vnd.github+json" } });
    if (!res.ok) throw new Error(`GitHub API ${res.status}`);
    const json = await res.json();
    const data = {
      tag: json.tag_name,
      assets: Object.fromEntries((json.assets || []).map((a) => [a.name, { size: a.size, url: a.browser_download_url }])),
    };
    try { sessionStorage.setItem(CACHE_KEY, JSON.stringify({ t: Date.now(), data })); } catch (_) { /* ignore */ }
    return data;
  }

  async function init() {
    const abi = await detectAbi();

    // Mark the recommended card
    $all(".apk").forEach((card) => {
      const isRec = card.dataset.apk === abi;
      card.classList.toggle("is-recommended", isRec);
      const badge = card.querySelector(".badge");
      if (isRec && !badge) {
        const b = document.createElement("span");
        b.className = "badge";
        b.textContent = t("js.recommended");
        card.prepend(b);
      } else if (!isRec && badge) {
        badge.remove();
      }
    });

    const fileFor = (a) => `D-Zelo-${a}.apk`;
    const fallbackUrl = (a) => `https://github.com/${REPO}/releases/latest/download/${fileFor(a)}`;
    $all('[data-apk="recommended"]').forEach((el) => { el.href = fallbackUrl(abi); });

    let release;
    try {
      release = await loadRelease();
    } catch (_) {
      setText("version", t("js.latest"));
      return; // links already point at /latest/download
    }

    const version = release.tag || "";
    setText("version", version ? t("js.version", { v: version.replace(/^v/, "") }) : t("js.latest"));
    setText("version-inline", version);

    ABIS.forEach((a) => {
      const asset = release.assets[fileFor(a)];
      if (!asset) return;
      setText(`size-${a}`, t("js.download", { size: mb(asset.size) }));
      $all(`.apk[data-apk="${a}"]`).forEach((el) => { el.href = asset.url; });
    });

    const rec = release.assets[fileFor(abi)];
    if (rec) {
      setText("size-recommended", t("js.sizeApk", { size: mb(rec.size) }));
      $all('[data-apk="recommended"]').forEach((el) => {
        el.href = rec.url;
        el.setAttribute("aria-label", t("js.aria", { v: version, abi, size: mb(rec.size) }));
      });
    }
  }

  init();
})();
