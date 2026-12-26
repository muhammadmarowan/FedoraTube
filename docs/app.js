/* FedoraTube landing page — interactions + live release info */
(function () {
  "use strict";

  var REPO = "muhammadmarowan/FedoraTube";
  var root = document.documentElement;

  /* ---------- No copy / no long-press selection ---------- */
  ["copy", "cut", "contextmenu", "selectstart", "dragstart"].forEach(function (evt) {
    document.addEventListener(
      evt,
      function (e) {
        e.preventDefault();
      },
      { passive: false }
    );
  });

  /* ---------- Theme (light / dark) ---------- */
  var themeToggle = document.getElementById("themeToggle");
  var themeColor = document.getElementById("themeColor");

  function isDark() {
    return root.getAttribute("data-theme") === "dark";
  }

  function syncThemeUI() {
    var dark = isDark();
    if (themeToggle) themeToggle.setAttribute("aria-checked", dark ? "true" : "false");
    if (themeColor) themeColor.setAttribute("content", dark ? "#0b0e15" : "#f4efe5");
  }

  function applyTheme(theme, persist) {
    if (theme === "dark") root.setAttribute("data-theme", "dark");
    else root.removeAttribute("data-theme");
    if (persist) {
      try {
        localStorage.setItem("fedoratube-theme", theme);
      } catch (e) {}
    }
    syncThemeUI();
  }

  if (themeToggle) {
    themeToggle.addEventListener("click", function () {
      applyTheme(isDark() ? "light" : "dark", true);
    });
  }

  try {
    if (!localStorage.getItem("fedoratube-theme") && window.matchMedia) {
      var mq = window.matchMedia("(prefers-color-scheme: dark)");
      var onScheme = function (e) {
        try {
          if (!localStorage.getItem("fedoratube-theme")) applyTheme(e.matches ? "dark" : "light", false);
        } catch (err) {}
      };
      if (mq.addEventListener) mq.addEventListener("change", onScheme);
      else if (mq.addListener) mq.addListener(onScheme);
    }
  } catch (e) {}

  syncThemeUI();

  /* ---------- Sticky nav shadow ---------- */
  var nav = document.getElementById("nav");
  function onScroll() {
    if (!nav) return;
    nav.classList.toggle("scrolled", window.scrollY > 8);
  }
  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

  /* ---------- Mobile navigation ---------- */
  var toggle = document.getElementById("navToggle");
  var links = document.getElementById("navLinks");

  function closeMenu() {
    if (!links || !toggle) return;
    links.classList.remove("open");
    toggle.setAttribute("aria-expanded", "false");
  }

  if (toggle && links) {
    toggle.addEventListener("click", function () {
      var open = links.classList.toggle("open");
      toggle.setAttribute("aria-expanded", open ? "true" : "false");
    });
    links.addEventListener("click", function (e) {
      if (e.target.closest("a")) closeMenu();
    });
    document.addEventListener("click", function (e) {
      if (!links.classList.contains("open")) return;
      if (!e.target.closest("#navLinks") && !e.target.closest("#navToggle")) closeMenu();
    });
    document.addEventListener("keydown", function (e) {
      if (e.key === "Escape") closeMenu();
    });
    window.addEventListener("resize", function () {
      if (window.innerWidth > 960) closeMenu();
    });
  }

  /* ---------- Reveal on scroll ---------- */
  var revealEls = Array.prototype.slice.call(document.querySelectorAll(".reveal"));
  if ("IntersectionObserver" in window && revealEls.length) {
    var io = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (!entry.isIntersecting) return;
          entry.target.classList.add("in");
          io.unobserve(entry.target);
        });
      },
      { rootMargin: "0px 0px -8% 0px", threshold: 0.08 }
    );
    revealEls.forEach(function (el, i) {
      el.style.transitionDelay = (i % 4) * 55 + "ms";
      io.observe(el);
    });
  } else {
    revealEls.forEach(function (el) {
      el.classList.add("in");
    });
  }

  /* ---------- FAQ: keep one item open at a time ---------- */
  var faqItems = Array.prototype.slice.call(document.querySelectorAll(".faq-item"));
  faqItems.forEach(function (item) {
    item.addEventListener("toggle", function () {
      if (!item.open) return;
      faqItems.forEach(function (other) {
        if (other !== item && other.open) other.open = false;
      });
    });
  });

  /* ---------- "More" APK dropdown ---------- */
  var moreToggle = document.getElementById("moreToggle");
  var moreMenu = document.getElementById("moreMenu");
  var moreWrap = moreToggle ? moreToggle.closest(".more-wrap") : null;

  function setMore(open) {
    if (!moreToggle || !moreMenu) return;
    moreMenu.hidden = !open;
    moreToggle.setAttribute("aria-expanded", open ? "true" : "false");
    if (moreWrap) moreWrap.classList.toggle("open", open);
  }

  if (moreToggle && moreMenu) {
    moreToggle.addEventListener("click", function (e) {
      e.stopPropagation();
      setMore(moreMenu.hidden);
    });
    moreMenu.addEventListener("click", function (e) {
      if (e.target.closest("a")) setMore(false);
    });
    document.addEventListener("click", function (e) {
      if (moreMenu.hidden) return;
      if (!e.target.closest(".more-wrap")) setMore(false);
    });
    document.addEventListener("keydown", function (e) {
      if (e.key === "Escape" && !moreMenu.hidden) {
        setMore(false);
        moreToggle.focus();
      }
    });
  }

  /* ---------- Latest release from GitHub API ---------- */
  var ABI_KEYS = ["universal", "arm64-v8a", "armeabi-v7a", "x86_64", "x86"];

  function abiKeyFromAsset(name) {
    if (!name) return null;
    for (var i = 0; i < ABI_KEYS.length; i++) {
      var key = ABI_KEYS[i];
      if (key === "x86") {
        // avoid matching x86_64
        if (/x86(?!_64)/i.test(name)) return key;
      } else if (name.toLowerCase().indexOf(key) !== -1) {
        return key;
      }
    }
    return null;
  }

  function findByAbi(assets, key) {
    for (var i = 0; i < assets.length; i++) {
      var a = assets[i];
      if (!a || !a.name || !/\.apk$/i.test(a.name)) continue;
      if (abiKeyFromAsset(a.name) === key) return a;
    }
    return null;
  }

  function formatMB(bytes) {
    return (bytes / 1048576).toFixed(1) + " MB";
  }

  function formatDate(iso) {
    if (!iso) return "";
    var d = new Date(iso);
    if (isNaN(d.getTime())) return "";
    return d.toLocaleDateString("en-US", { year: "numeric", month: "short", day: "numeric" });
  }

  function applyRelease(rel) {
    if (!rel || !rel.tag_name) return;
    var assets = Array.isArray(rel.assets) ? rel.assets : [];

    // Version + date text
    var versionEl = document.getElementById("dlVersion");
    if (versionEl) versionEl.textContent = rel.tag_name;

    var specVersion = document.getElementById("specVersion");
    if (specVersion) specVersion.textContent = rel.tag_name;

    var dateEl = document.getElementById("dlDate");
    if (dateEl) dateEl.textContent = formatDate(rel.published_at) || "Android 8.0+";

    // Update every download link that carries a data-asset attribute
    var nodes = document.querySelectorAll("[data-asset]");
    Array.prototype.forEach.call(nodes, function (node) {
      var key = abiKeyFromAsset(node.getAttribute("data-asset"));
      if (!key) return;
      var asset = findByAbi(assets, key);
      if (!asset) return;

      if (node.tagName === "A") {
        node.setAttribute("href", asset.browser_download_url);
      }
      if (typeof asset.size === "number" && asset.size > 0) {
        var sizeEl = node.querySelector("[data-size]");
        if (sizeEl) sizeEl.textContent = formatMB(asset.size);
      }
    });
  }

  function loadLatestRelease() {
    if (!("fetch" in window)) return;
    fetch("https://api.github.com/repos/" + REPO + "/releases/latest", {
      headers: { Accept: "application/vnd.github+json" },
    })
      .then(function (res) {
        if (!res.ok) throw new Error("GitHub API " + res.status);
        return res.json();
      })
      .then(applyRelease)
      .catch(function () {
        /* Static fallback links in the HTML stay in place. */
      });
  }

  loadLatestRelease();
})();
