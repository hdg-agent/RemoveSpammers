/* ==========================================================================
   RemoveSpammers — Interactive Site Logic
   - FR / EN i18n with persistence
   - Light / Dark theme synced with prefers-color-scheme
   - Interactive Material 3 Phone Preview (Home / Settings / ARCEP + presets)
   - Exact JS mirror of FrenchArcepPreset.kt (22 official ARCEP prefixes)
   - Progressive GitHub Releases API check with static fallback
   ========================================================================== */

(function () {
  "use strict";

  const REPO_API_RELEASE = "https://api.github.com/repos/hdg-agent/RemoveSpammers/releases/latest";
  const FALLBACK_VERSION = "v0.2.0";
  const FALLBACK_RELEASE_URL = "https://github.com/hdg-agent/RemoveSpammers/releases/latest";

  /* Exact mirror of FrenchArcepPreset.kt */
  const MAINLAND_RE = /^(33)?0?(162|163|270|271|377|378|424|425|568|569|948|949)\d{6}$/;
  const OVERSEAS_RE = /^((590)?0?(9475|5987)|(594)?0?(9476|5988)|(596)?0?(9477|5989)|(262)?0?(9478|9479|2688|2689))\d{5}$/;

  /* Civic / general-interest ranges from Decision 2025-2215 (explicitly excluded) */
  const CIVIC_RE =
    /^((33)?0?(1510|2810|3410|4410|5410|9410)\d{5}|(590|594|596)?0?(5985\d|5986[0-4]|9470\d)\d{4}|(262)?0?(2687\d|9470\d)\d{4}|(508)?0?50860\d{4})$/;

  const ARCEP_META = {
    "162": { national: "0162", territoryKey: "arcep.tMetro", addedIn2026: false },
    "163": { national: "0163", territoryKey: "arcep.tMetro", addedIn2026: false },
    "270": { national: "0270", territoryKey: "arcep.tMetro", addedIn2026: false },
    "271": { national: "0271", territoryKey: "arcep.tMetro", addedIn2026: false },
    "377": { national: "0377", territoryKey: "arcep.tMetro", addedIn2026: false },
    "378": { national: "0378", territoryKey: "arcep.tMetro", addedIn2026: false },
    "424": { national: "0424", territoryKey: "arcep.tMetro", addedIn2026: false },
    "425": { national: "0425", territoryKey: "arcep.tMetro", addedIn2026: false },
    "568": { national: "0568", territoryKey: "arcep.tMetro", addedIn2026: false },
    "569": { national: "0569", territoryKey: "arcep.tMetro", addedIn2026: false },
    "948": { national: "0948", territoryKey: "arcep.tMetro", addedIn2026: false },
    "949": { national: "0949", territoryKey: "arcep.tMetro", addedIn2026: false },
    "9475": { national: "09475", territoryKey: "arcep.tGuad", addedIn2026: false },
    "5987": { national: "05987", territoryKey: "arcep.tGuad", addedIn2026: true },
    "9476": { national: "09476", territoryKey: "arcep.tGuyane", addedIn2026: false },
    "5988": { national: "05988", territoryKey: "arcep.tGuyane", addedIn2026: true },
    "9477": { national: "09477", territoryKey: "arcep.tMart", addedIn2026: false },
    "5989": { national: "05989", territoryKey: "arcep.tMart", addedIn2026: true },
    "9478": { national: "09478", territoryKey: "arcep.tReunion", addedIn2026: false },
    "9479": { national: "09479", territoryKey: "arcep.tReunion", addedIn2026: false },
    "2688": { national: "02688", territoryKey: "arcep.tReunion", addedIn2026: true },
    "2689": { national: "02689", territoryKey: "arcep.tReunion", addedIn2026: true }
  };

  /* Exact Material 3 theme presets mirrored from ThemePreset.kt */
  const PHONE_PRESETS = {
    shield_teal: { light: "#007d72", lightSoft: "rgba(0,125,114,0.12)", dark: "#36d9c4", darkSoft: "rgba(54,217,196,0.14)" },
    midnight_indigo: { light: "#3b4ec2", lightSoft: "rgba(59,78,194,0.12)", dark: "#8a9bff", darkSoft: "rgba(138,155,255,0.15)" },
    emerald_guard: { light: "#0a7d54", lightSoft: "rgba(10,125,84,0.12)", dark: "#00e5a0", darkSoft: "rgba(0,229,160,0.14)" },
    crimson_defense: { light: "#b72434", lightSoft: "rgba(183,36,52,0.12)", dark: "#ff7575", darkSoft: "rgba(255,117,117,0.14)" },
    slate_minimal: { light: "#3b4d63", lightSoft: "rgba(59,77,99,0.12)", dark: "#9fb5ce", darkSoft: "rgba(159,181,206,0.15)" }
  };

  let currentLang = "fr";
  let currentTheme = "light";
  let currentPhonePreset = "shield_teal";

  function t(key) {
    const dict = (window.RS_I18N && window.RS_I18N[currentLang]) || {};
    return dict[key] || (window.RS_I18N && window.RS_I18N.fr && window.RS_I18N.fr[key]) || key;
  }

  /* ------------------------------------------------------------------------
     Theme & Language
     ------------------------------------------------------------------------ */

  function detectInitialLang() {
    const params = new URLSearchParams(window.location.search);
    const paramLang = params.get("lang");
    if (paramLang === "fr" || paramLang === "en") return paramLang;
    try {
      const saved = localStorage.getItem("rs_lang");
      if (saved === "fr" || saved === "en") return saved;
    } catch (_) {}
    const browserLang = (navigator.language || "fr").toLowerCase();
    return browserLang.startsWith("en") ? "en" : "fr";
  }

  function detectInitialTheme() {
    try {
      const saved = localStorage.getItem("rs_theme");
      if (saved === "light" || saved === "dark") return saved;
    } catch (_) {}
    return window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches
      ? "dark"
      : "light";
  }

  function applyPhonePreset(presetKey) {
    currentPhonePreset = PHONE_PRESETS[presetKey] ? presetKey : "shield_teal";
    const p = PHONE_PRESETS[currentPhonePreset];
    const root = document.documentElement;
    root.style.setProperty("--phone-primary", currentTheme === "dark" ? p.dark : p.light);
    root.style.setProperty("--phone-primary-soft", currentTheme === "dark" ? p.darkSoft : p.lightSoft);

    document.querySelectorAll("[data-preset]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.getAttribute("data-preset") === currentPhonePreset));
    });
  }

  function applyTheme(theme) {
    currentTheme = theme === "dark" ? "dark" : "light";
    document.documentElement.setAttribute("data-theme", currentTheme);
    try {
      localStorage.setItem("rs_theme", currentTheme);
    } catch (_) {}

    const sunIcon = document.getElementById("icon-sun");
    const moonIcon = document.getElementById("icon-moon");
    if (sunIcon && moonIcon) {
      sunIcon.style.display = currentTheme === "dark" ? "block" : "none";
      moonIcon.style.display = currentTheme === "dark" ? "none" : "block";
    }
    applyPhonePreset(currentPhonePreset);
  }

  function applyLang(lang) {
    currentLang = lang === "en" ? "en" : "fr";
    document.documentElement.lang = currentLang;
    try {
      localStorage.setItem("rs_lang", currentLang);
    } catch (_) {}

    const page = document.body.getAttribute("data-page");
    const titleKey =
      page === "privacy"
        ? "meta.privacyTitle"
        : page === "obtainium"
          ? "meta.obtainiumTitle"
          : "meta.title";
    const descKey =
      page === "privacy"
        ? "meta.privacyDesc"
        : page === "obtainium"
          ? "meta.obtainiumDesc"
          : "meta.desc";
    document.title = t(titleKey);
    const descMeta = document.querySelector('meta[name="description"]');
    if (descMeta) {
      descMeta.setAttribute("content", t(descKey));
    }

    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.getAttribute("data-i18n");
      el.textContent = t(key);
    });

    document.querySelectorAll("[data-i18n-placeholder]").forEach((el) => {
      el.setAttribute("placeholder", t(el.getAttribute("data-i18n-placeholder")));
    });

    document.querySelectorAll("[data-i18n-aria]").forEach((el) => {
      el.setAttribute("aria-label", t(el.getAttribute("data-i18n-aria")));
    });

    document.querySelectorAll("[data-lang-btn]").forEach((btn) => {
      btn.setAttribute("aria-pressed", String(btn.getAttribute("data-lang-btn") === currentLang));
    });

    updatePhoneProtectionCopy();
    evaluateArcepInput();
  }

  /* ------------------------------------------------------------------------
     Interactive Phone Preview
     ------------------------------------------------------------------------ */

  function updatePhoneProtectionCopy() {
    const sw = document.getElementById("phone-master-switch");
    if (!sw) return;
    const isOn = sw.getAttribute("aria-checked") === "true";
    const titleEl = document.getElementById("phone-protection-title");
    const subEl = document.getElementById("phone-protection-sub");
    if (titleEl) titleEl.textContent = t(isOn ? "phone.protectionOn" : "phone.protectionOff");
    if (subEl) subEl.textContent = t(isOn ? "phone.subOn" : "phone.subOff");
  }

  function initPhonePreview() {
    const sw = document.getElementById("phone-master-switch");
    if (sw) {
      sw.addEventListener("click", () => {
        const next = sw.getAttribute("aria-checked") !== "true";
        sw.setAttribute("aria-checked", String(next));
        updatePhoneProtectionCopy();
      });
    }

    document.querySelectorAll(".channel-chip").forEach((chip) => {
      chip.addEventListener("click", () => {
        const next = chip.getAttribute("aria-pressed") !== "true";
        chip.setAttribute("aria-pressed", String(next));
      });
    });

    document.querySelectorAll("[data-phone-tab]").forEach((tabBtn) => {
      tabBtn.addEventListener("click", () => {
        const target = tabBtn.getAttribute("data-phone-tab");
        document.querySelectorAll("[data-phone-tab]").forEach((b) => {
          b.setAttribute("aria-selected", String(b === tabBtn));
        });
        document.querySelectorAll("[data-phone-view]").forEach((view) => {
          view.classList.toggle("active", view.getAttribute("data-phone-view") === target);
        });
      });
    });

    const simpleBtn = document.getElementById("phone-mode-simple");
    const expertBtn = document.getElementById("phone-mode-expert");
    const simpleList = document.getElementById("phone-settings-simple");
    const expertList = document.getElementById("phone-settings-expert");

    function setPhoneSettingsMode(mode) {
      if (!simpleBtn || !expertBtn || !simpleList || !expertList) return;
      const isExpert = mode === "expert";
      simpleBtn.setAttribute("aria-pressed", String(!isExpert));
      expertBtn.setAttribute("aria-pressed", String(isExpert));
      simpleList.style.display = isExpert ? "none" : "block";
      expertList.style.display = isExpert ? "block" : "none";
    }

    if (simpleBtn && expertBtn) {
      simpleBtn.addEventListener("click", () => setPhoneSettingsMode("simple"));
      expertBtn.addEventListener("click", () => setPhoneSettingsMode("expert"));
    }

    document.querySelectorAll("[data-preset]").forEach((btn) => {
      btn.addEventListener("click", () => {
        applyPhonePreset(btn.getAttribute("data-preset"));
      });
    });
  }

  /* ------------------------------------------------------------------------
     Exact French ARCEP Live Tester (mirrors FrenchArcepPreset.kt)
     ------------------------------------------------------------------------ */

  function clearNumber(raw) {
    if (!/^[0-9\s+\-()]*$/.test(raw)) {
      return raw;
    }
    return raw.replace(/^0+/, "").replace(/[-+\s()]/g, "");
  }

  function matchArcep(raw) {
    const trimmed = raw.trim();
    if (!trimmed) return { state: "empty", normalized: "" };

    const normalized = clearNumber(trimmed);

    const mMain = normalized.match(MAINLAND_RE);
    if (mMain) {
      const sig = mMain[2];
      return { state: "blocked", normalized, meta: ARCEP_META[sig] };
    }

    const mOver = normalized.match(OVERSEAS_RE);
    if (mOver) {
      const sig = mOver[3] || mOver[5] || mOver[7] || mOver[9];
      return { state: "blocked", normalized, meta: ARCEP_META[sig] };
    }

    if (CIVIC_RE.test(normalized)) {
      return { state: "civic", normalized };
    }

    return { state: "allowed", normalized };
  }

  function evaluateArcepInput() {
    const input = document.getElementById("arcep-input");
    const box = document.getElementById("arcep-verdict");
    const titleEl = document.getElementById("arcep-verdict-title");
    const detailEl = document.getElementById("arcep-verdict-detail");
    const normEl = document.getElementById("arcep-verdict-norm");
    if (!input || !box || !titleEl || !detailEl || !normEl) return;

    const result = matchArcep(input.value);
    box.classList.remove("is-blocked", "is-allowed");

    if (result.state === "empty") {
      titleEl.textContent = t("arcep.verdictEmptyTitle");
      detailEl.textContent = t("arcep.verdictEmptyDetail");
      normEl.style.display = "none";
      return;
    }

    normEl.style.display = "inline-block";
    normEl.textContent = `${t("arcep.normalized")} ${result.normalized}`;

    if (result.state === "blocked" && result.meta) {
      box.classList.add("is-blocked");
      titleEl.textContent = t("arcep.verdictBlockedTitle");
      const decision = t(result.meta.addedIn2026 ? "arcep.decision2026" : "arcep.decision2023");
      const territory = t(result.meta.territoryKey);
      detailEl.textContent = t("arcep.verdictBlockedDetail")
        .replace("{prefix}", result.meta.national)
        .replace("{territory}", territory)
        .replace("{decision}", decision);
    } else if (result.state === "civic") {
      box.classList.add("is-allowed");
      titleEl.textContent = t("arcep.verdictCivicTitle");
      detailEl.textContent = t("arcep.verdictCivicDetail");
    } else {
      box.classList.add("is-allowed");
      titleEl.textContent = t("arcep.verdictAllowedTitle");
      detailEl.textContent = t("arcep.verdictAllowedDetail");
    }
  }

  function initArcepTester() {
    const input = document.getElementById("arcep-input");
    const clearBtn = document.getElementById("arcep-clear");
    if (!input) return;

    input.addEventListener("input", evaluateArcepInput);
    if (clearBtn) {
      clearBtn.addEventListener("click", () => {
        input.value = "";
        evaluateArcepInput();
        input.focus();
      });
    }

    document.querySelectorAll("[data-sample-number]").forEach((btn) => {
      btn.addEventListener("click", () => {
        input.value = btn.getAttribute("data-sample-number") || "";
        evaluateArcepInput();
      });
    });

    evaluateArcepInput();
  }

  /* ------------------------------------------------------------------------
     Copy SHA-256 Command & Mobile Menu
     ------------------------------------------------------------------------ */

  function initUtilities() {
    document.querySelectorAll("[data-copy-target]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const targetId = btn.getAttribute("data-copy-target");
        const targetEl = targetId ? document.getElementById(targetId) : null;
        if (!targetEl) return;
        const text = targetEl.textContent.trim();
        if (navigator.clipboard && navigator.clipboard.writeText) {
          navigator.clipboard.writeText(text).then(() => {
            btn.textContent = t("install.copied");
            setTimeout(() => {
              btn.textContent = t("install.copy");
            }, 1800);
          });
        }
      });
    });

    const menuBtn = document.getElementById("menu-toggle");
    const drawer = document.getElementById("mobile-drawer");
    if (menuBtn && drawer) {
      menuBtn.addEventListener("click", () => {
        const isOpen = drawer.classList.toggle("open");
        menuBtn.setAttribute("aria-expanded", String(isOpen));
      });
      drawer.querySelectorAll("a").forEach((link) => {
        link.addEventListener("click", () => {
          drawer.classList.remove("open");
          menuBtn.setAttribute("aria-expanded", "false");
        });
      });
    }
  }

  function initObtainiumRedirect() {
    const openBtn = document.getElementById("obtainium-open-btn");
    const hintEl = document.getElementById("obtainium-hint");
    if (!openBtn) return;

    const deepLink = openBtn.getAttribute("href");
    if (!deepLink || !deepLink.startsWith("obtainium://")) return;

    const isAndroid = /Android/i.test(navigator.userAgent || "");
    if (!isAndroid) return;

    let navigatedAway = false;
    const markNavigated = () => {
      navigatedAway = true;
    };
    window.addEventListener("blur", markNavigated, { once: true });
    document.addEventListener("visibilitychange", () => {
      if (document.hidden) markNavigated();
    });

    window.location.href = deepLink;
    setTimeout(() => {
      if (!navigatedAway && hintEl) {
        hintEl.setAttribute("data-i18n", "obtainium.hintBlocked");
        hintEl.textContent = t("obtainium.hintBlocked");
      }
    }, 1800);
  }

  /* ------------------------------------------------------------------------
     Progressive GitHub Release Enhancement (graceful static fallback)
     ------------------------------------------------------------------------ */

  function enhanceReleaseLinks() {
    const versionEl = document.getElementById("release-version");
    const downloadBtn = document.getElementById("hero-download-btn");
    if (!versionEl && !downloadBtn) return;

    fetch(REPO_API_RELEASE, { headers: { Accept: "application/vnd.github+json" } })
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (!data || !data.tag_name) return;
        if (versionEl) {
          versionEl.textContent = data.tag_name;
        }
        const apkAsset = Array.isArray(data.assets)
          ? data.assets.find((a) => typeof a.name === "string" && a.name.endsWith(".apk"))
          : null;
        if (downloadBtn) {
          downloadBtn.href = apkAsset && apkAsset.browser_download_url
            ? apkAsset.browser_download_url
            : data.html_url || FALLBACK_RELEASE_URL;
        }
      })
      .catch(() => {
        if (versionEl) versionEl.textContent = FALLBACK_VERSION;
      });
  }

  /* ------------------------------------------------------------------------
     Boot
     ------------------------------------------------------------------------ */

  document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll("[data-lang-btn]").forEach((btn) => {
      btn.addEventListener("click", () => applyLang(btn.getAttribute("data-lang-btn")));
    });

    const themeBtn = document.getElementById("theme-toggle");
    if (themeBtn) {
      themeBtn.addEventListener("click", () => {
        applyTheme(currentTheme === "dark" ? "light" : "dark");
      });
    }

    initPhonePreview();
    initArcepTester();
    initUtilities();

    applyTheme(detectInitialTheme());
    applyLang(detectInitialLang());
    enhanceReleaseLinks();
    initObtainiumRedirect();
  });
})();
