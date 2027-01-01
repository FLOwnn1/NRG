const RAW_BASE = "https://raw.githubusercontent.com/FLOwnn1/NRG/main/website/downloads";

const COPY = {
  az: {
    pageTitle: "NRG IPTV v2.1 — Canlı TV (Mobil və Android TV Box APK Yüklə)",
    navDownload: "Yüklə",
    navFeatures: "Yeniliklər",
    navInstall: "Quraşdırma",
    navFaq: "Sual-cavab",
    pill: "RƏSMİ BURAXILIŞ • v2.1",
    heroTitle: "NRG IPTV — Canlı TV kanalları telefon və TV Box üçün.",
    heroLead:
      "Televizo üslubunda yeni qara-bənövşəyi interfeys, donmasız axıcı keçid və tamamilə pulsuz açıq kanallar. Abunəlik yoxdur — yükləyin və dərhal izləyin.",
    heroDownload: "APK Yüklə (v2.1)",
    heroShare: "Sayt linkini paylaş",
    metaFree: "Abunəlik yoxdur",
    metaDevices: "Android 7.0+ və TV Box",
    metaUpdate: "Daxili avto-yeniləmə",
    rowAll: "Bütün kanallar",
    rowRecent: "Son izlənilən",
    rowFav: "Seçilmişlər",
    rowAz: "Azərbaycan Kanalları",
    rowTr: "Türkiyə Kanalları",
    mockSub: "versiya 2.1",
    mockFree: "PULSUZ",
    dlTitle: "Cihazınıza uyğun versiyanı yükləyin",
    dlLead:
      "Hər iki tətbiq rəsmi v2.1 buraxılışıdır, yeni bənövşəyi NRG loqosu və sürətli qara-bənövşəyi interfeys ilə gəlir.",
    mobileBadge: "TELEFON & PLANŞET",
    mobileMeta: "Versiya 2.1 • Android 7.0+ • ~32 MB",
    mobileL1: "Televizo üslubunda düz və sürətli qara-bənövşəyi interfeys",
    mobileL2: "Abunəlik sistemi silindi — bütün kanallar açıqdır",
    mobileL3: "Google hesabı ilə giriş və daxili avto-yeniləmə",
    mobileL4: "Mini ekran (PiP), keyfiyyət seçimi və sürətli axtarış",
    mobileBtn: "NRG Mobil APK Yüklə",
    tvBadge: "ANDROID TV & TV BOX",
    tvMeta: "Versiya 2.1 • Android TV 7.0+ • ~32 MB",
    tvL1: "NRG Mobil ilə eyni qara-bənövşəyi Televizo TV interfeysi",
    tvL2: "Pultla tam idarə (↑↓ kanal, ←→ səs, 0–9 nömrə, OK)",
    tvL3: "Zəif TV Box-larda donma və çökməyə qarşı optimallaşdırma",
    tvL4: "Kəpəz TV və Indiyskoye Kino stabil yayım düzəlişi",
    tvBtn: "NRG TV APK Yüklə",
    mirrorBtn: "GitHub birbaşa link",
    copyBtn: "Linki kopyala",
    tipTitle: "Android TV Box-da \"Downloader\" tətbiqi ilə quraşdırma",
    tipDesc: "Aşağıdakı birbaşa TV APK linkini kopyalayıb TV Box brauzerinə və ya Downloader proqramına yapışdırın:",
    copyTvUrl: "TV linkini kopyala",
    featTitle: "v2.1 versiyasında nələr yenidir?",
    featLead: "Həm telefonda, həm də Android TV Box-da maksimum sürət və rahatlıq üçün yeniləndi.",
    f1Title: "Tam Televizo üslubu",
    f1Desc: "Bənövşəyi NRG loqosu, qara-bənövşəyi düz siyahılar, üst axtarış, sıralama və ayarlar menyusu həm Mobil, həm TV versiyada eynidir.",
    f2Title: "Donmaya qarşı sürətləndirmə",
    f2Desc: "Lazımsız ekran yenilənmələri, ağır effektlər və böyük logo yükləmələri ləğv edildi — tətbiq daha yüngül və axıcı açılır.",
    f3Title: "Tam pulsuz — abunəliksiz",
    f3Desc: "Bütün ödəniş və abunəlik kilidləri silinib. Google hesabı ilə giriş və seçilmiş kanallar yerində saxlanılıb.",
    f4Title: "Daxili avto-yeniləmə",
    f4Desc: "Yeni versiya yayımlananda tətbiq özü bildiriş göstərir və bir kliklə yenilənir.",
    instTitle: "Necə quraşdırılır?",
    s1Title: "APK faylını endirin",
    s1Desc: "Telefon üçün NRG Mobil, televizor və TV Box üçün NRG TV düyməsini sıxın.",
    s2Title: "Quraşdırma icazəsi verin",
    s2Desc: "Android xəbərdarlıq göstərərsə, Ayarlar bölməsindən bu mənbəyə icazə verin.",
    s3Title: "Quraşdırın və izləyin",
    s3Desc: "Köhnə versiya varsa üzərinə birbaşa yenilənir — yenidən silməyə ehtiyac yoxdur.",
    faqTitle: "Tez-tez verilən suallar",
    q1: "GitHub-da fayla basanda \"we can't show files that are this big\" yazır, nə edim?",
    a1: "Bu normaldır, çünki APK faylı ~32 MB-dır və GitHub onu brauzerdə önizləyə bilmir. Bu saytdakı \"APK Yüklə\" və ya \"GitHub birbaşa link\" düymələrindən birbaşa endirin.",
    q2: "NRG Mobil və NRG TV arasındakı fərq nədir?",
    a2: "NRG Mobil telefon və planşetlər üçün toxunuşlu və mini ekranlı (PiP) versiyadır. NRG TV isə Android TV və TV Box cihazlarında pultla rahat idarə üçün hazırlanıb.",
    q3: "Ödəniş və ya abunəlik tələb olunur?",
    a3: "Xeyr. v2.1 versiyasında abunəlik sistemi tamamilə silinib, bütün kanallar açıqdır.",
    footerNote: "Telefon, Planşet və Android TV Box üçün",
    copied: "Link kopyalandı!",
    shared: "Paylaşım menyusu açıldı."
  },
  tr: {
    pageTitle: "NRG IPTV v2.1 — Canlı TV (Mobil ve Android TV Box APK İndir)",
    navDownload: "İndir",
    navFeatures: "Yenilikler",
    navInstall: "Kurulum",
    navFaq: "SSS",
    pill: "RESMİ SÜRÜM • v2.1",
    heroTitle: "NRG IPTV — Canlı TV kanalları telefon ve TV Box için.",
    heroLead:
      "Televizo tarzında yeni siyah-mor arayüz, donmadan akıcı geçiş ve tamamen ücretsiz açık kanallar. Abonelik yok — indirin ve hemen izleyin.",
    heroDownload: "APK İndir (v2.1)",
    heroShare: "Site linkini paylaş",
    metaFree: "Abonelik yok",
    metaDevices: "Android 7.0+ ve TV Box",
    metaUpdate: "Dahili oto-güncelleme",
    rowAll: "Tüm kanallar",
    rowRecent: "Son izlenen",
    rowFav: "Favoriler",
    rowAz: "Azerbaycan Kanalları",
    rowTr: "Türkiye Kanalları",
    mockSub: "sürüm 2.1",
    mockFree: "ÜCRETSİZ",
    dlTitle: "Cihazınıza uygun sürümü indirin",
    dlLead:
      "Her iki uygulama resmi v2.1 sürümüdür, yeni mor NRG logosu ve hızlı siyah-mor arayüz ile gelir.",
    mobileBadge: "TELEFON & TABLET",
    mobileMeta: "Sürüm 2.1 • Android 7.0+ • ~32 MB",
    mobileL1: "Televizo tarzında düz ve hızlı siyah-mor arayüz",
    mobileL2: "Abonelik sistemi kaldırıldı — tüm kanallar açık",
    mobileL3: "Google hesabı ile giriş ve dahili oto-güncelleme",
    mobileL4: "Mini ekran (PiP), kalite seçimi ve hızlı arama",
    mobileBtn: "NRG Mobil APK İndir",
    tvBadge: "ANDROID TV & TV BOX",
    tvMeta: "Sürüm 2.1 • Android TV 7.0+ • ~32 MB",
    tvL1: "NRG Mobil ile aynı siyah-mor Televizo TV arayüzü",
    tvL2: "Kumanda ile tam kontrol (↑↓ kanal, ←→ ses, 0–9 numara, OK)",
    tvL3: "Düşük donanımlı TV Box'larda donma ve çökmeye karşı optimize",
    tvL4: "Kepez TV ve Indiyskoye Kino stabil yayın düzeltmesi",
    tvBtn: "NRG TV APK İndir",
    mirrorBtn: "GitHub doğrudan link",
    copyBtn: "Linki kopyala",
    tipTitle: "Android TV Box'ta \"Downloader\" uygulaması ile kurulum",
    tipDesc: "Aşağıdaki doğrudan TV APK bağlantısını kopyalayıp TV Box tarayıcısına veya Downloader'a yapıştırın:",
    copyTvUrl: "TV linkini kopyala",
    featTitle: "v2.1 sürümünde neler yeni?",
    featLead: "Hem telefonda hem de Android TV Box'ta maksimum hız ve akıcılık için yenilendi.",
    f1Title: "Tam Televizo tarzı",
    f1Desc: "Mor NRG logosu, siyah-mor düz listeler, üst arama, sıralama ve ayarlar menüsü hem Mobil hem TV sürümünde aynıdır.",
    f2Title: "Donmaya karşı hızlandırma",
    f2Desc: "Gereksiz ekran yenilemeleri, ağır efektler ve büyük logo yüklemeleri kaldırıldı — uygulama daha hafif ve akıcı çalışır.",
    f3Title: "Tamamen ücretsiz — aboneliksiz",
    f3Desc: "Tüm ödeme ve abonelik kilitleri kaldırıldı. Google hesabı ile giriş ve favori kanallar korundu.",
    f4Title: "Dahili oto-güncelleme",
    f4Desc: "Yeni sürüm çıktığında uygulama kendisi bildirim gösterir ve tek dokunuşla güncellenir.",
    instTitle: "Nasıl kurulur?",
    s1Title: "APK dosyasını indirin",
    s1Desc: "Telefon için NRG Mobil, televizyon ve TV Box için NRG TV butonuna basın.",
    s2Title: "Kurulum izni verin",
    s2Desc: "Android uyarı gösterirse, Ayarlar bölümünden bu kaynağa izin verin.",
    s3Title: "Kurun ve izleyin",
    s3Desc: "Eski sürüm varsa üzerine doğrudan güncellenir — silip yeniden kurmanız gerekmez.",
    faqTitle: "Sıkça sorulan sorular",
    q1: "GitHub'da dosyaya tıklayınca \"we can't show files that are this big\" yazıyor, ne yapmalıyım?",
    a1: "Bu normaldir; APK dosyası ~32 MB olduğu için GitHub önizleme göstermez. Bu sitedeki \"APK İndir\" veya \"GitHub doğrudan link\" butonlarıyla doğrudan indirin.",
    q2: "NRG Mobil ve NRG TV arasındaki fark nedir?",
    a2: "NRG Mobil telefon ve tabletler için dokunmatik ve mini ekranlı (PiP) sürümdür. NRG TV ise Android TV ve TV Box cihazlarında kumanda ile kullanım için tasarlanmıştır.",
    q3: "Ücret veya abonelik gerekiyor mu?",
    a3: "Hayır. v2.1 sürümünde abonelik sistemi tamamen kaldırıldı, tüm kanallar açıktır.",
    footerNote: "Telefon, Tablet ve Android TV Box için",
    copied: "Link kopyalandı!",
    shared: "Paylaşım menüsü açıldı."
  }
};

let currentLang = "az";
let toastTimer = null;

function showToast(message) {
  const toast = document.getElementById("toast");
  if (!toast) return;
  toast.textContent = message;
  toast.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.remove("show"), 2200);
}

function applyLanguage(lang) {
  currentLang = COPY[lang] ? lang : "az";
  const dict = COPY[currentLang];
  document.documentElement.lang = currentLang;
  document.title = dict.pageTitle;
  document.querySelectorAll("[data-i18n]").forEach((el) => {
    const key = el.getAttribute("data-i18n");
    if (key && dict[key]) el.textContent = dict[key];
  });
  document.querySelectorAll(".lang-btn").forEach((btn) => {
    const isActive = btn.getAttribute("data-lang") === currentLang;
    btn.classList.toggle("active", isActive);
    btn.setAttribute("aria-pressed", String(isActive));
  });
  try {
    localStorage.setItem("nrg_site_lang", currentLang);
  } catch {
    // ignore storage errors
  }
}

async function copyText(text) {
  try {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      await navigator.clipboard.writeText(text);
    } else {
      const ta = document.createElement("textarea");
      ta.value = text;
      ta.style.position = "fixed";
      ta.style.opacity = "0";
      document.body.appendChild(ta);
      ta.select();
      document.execCommand("copy");
      ta.remove();
    }
    showToast(COPY[currentLang].copied);
  } catch {
    showToast(text);
  }
}

document.addEventListener("DOMContentLoaded", () => {
  let saved = "az";
  try {
    const stored = localStorage.getItem("nrg_site_lang");
    if (stored === "az" || stored === "tr") saved = stored;
  } catch {
    // ignore
  }
  applyLanguage(saved);

  document.querySelectorAll(".lang-btn").forEach((btn) => {
    btn.addEventListener("click", () => applyLanguage(btn.getAttribute("data-lang")));
  });

  document.querySelectorAll("[data-copy-apk]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const file = btn.getAttribute("data-copy-apk");
      if (file) copyText(`${RAW_BASE}/${file}`);
    });
  });

  const shareBtn = document.getElementById("shareBtn");
  const statusLine = document.getElementById("shareStatus");
  if (shareBtn) {
    shareBtn.addEventListener("click", async () => {
      const url = window.location.href;
      try {
        if (navigator.share) {
          await navigator.share({
            title: "NRG IPTV v2.1",
            text: currentLang === "tr" ? "NRG IPTV ve NRG TV v2.1 APK indir:" : "NRG IPTV və NRG TV v2.1 APK yüklə:",
            url
          });
          if (statusLine) statusLine.textContent = COPY[currentLang].shared;
        } else {
          await copyText(url);
          if (statusLine) statusLine.textContent = COPY[currentLang].copied;
        }
      } catch {
        // user dismissed share sheet
      }
    });
  }
});
