/* FedoraTube landing page — interactions + live release info */
(function () {
  "use strict";

  var REPO = "muhammadmarowan/FedoraTube";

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
      if (window.innerWidth > 900) closeMenu();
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

  /* ---------- Hero APK builds dropdown ---------- */
  var dlToggle = document.getElementById("dlToggle");
  var dlMenu = document.getElementById("dlMenu");
  var dlSplit = document.getElementById("dlSplit");

  function setDlMenu(open) {
    if (!dlToggle || !dlMenu) return;
    dlMenu.hidden = !open;
    dlToggle.setAttribute("aria-expanded", open ? "true" : "false");
    if (dlSplit) dlSplit.classList.toggle("open", open);
  }

  if (dlToggle && dlMenu) {
    dlToggle.addEventListener("click", function (e) {
      e.stopPropagation();
      setDlMenu(dlMenu.hidden);
    });
    dlMenu.addEventListener("click", function (e) {
      if (e.target.closest("a")) setDlMenu(false);
    });
    document.addEventListener("click", function (e) {
      if (dlMenu.hidden) return;
      if (!e.target.closest("#dlSplit")) setDlMenu(false);
    });
    document.addEventListener("keydown", function (e) {
      if (e.key === "Escape" && !dlMenu.hidden) {
        setDlMenu(false);
        dlToggle.focus();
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

  function applyRelease(rel) {
    if (!rel || !rel.tag_name) return;
    var assets = Array.isArray(rel.assets) ? rel.assets : [];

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

  var CACHE_KEY = "ft_release_v1";
  var CACHE_TTL = 6 * 60 * 60 * 1000; // 6 hours

  function loadLatestRelease() {
    if (!("fetch" in window)) return;

    // Reuse the last successful response for this tab session to avoid extra API calls.
    try {
      var cached = JSON.parse(sessionStorage.getItem(CACHE_KEY) || "null");
      if (cached && cached.rel && Date.now() - cached.t < CACHE_TTL) {
        applyRelease(cached.rel);
        return;
      }
    } catch (e) {
      /* Storage unavailable — fall through to the network request. */
    }

    fetch("https://api.github.com/repos/" + REPO + "/releases/latest", {
      headers: { Accept: "application/vnd.github+json" },
    })
      .then(function (res) {
        if (!res.ok) throw new Error("GitHub API " + res.status);
        return res.json();
      })
      .then(function (rel) {
        applyRelease(rel);
        try {
          sessionStorage.setItem(CACHE_KEY, JSON.stringify({ t: Date.now(), rel: rel }));
        } catch (e) {
          /* Ignore quota / privacy mode errors. */
        }
      })
      .catch(function () {
        /* Static fallback links in the HTML stay in place. */
      });
  }

  loadLatestRelease();
})();
