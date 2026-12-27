/* FedoraTube landing page — interactions + live release info */
(function () {
  "use strict";

  var REPO = "muhammadmarowan/FedoraTube";
  var reduceMotion = window.matchMedia ? window.matchMedia("(prefers-reduced-motion: reduce)") : { matches: false, addEventListener: null };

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

  /* ---------- Sticky nav shadow, reading progress, active section ---------- */
  var nav = document.getElementById("nav");
  var navProgress = document.getElementById("navProgress");
  var docEl = document.documentElement;

  function onScroll() {
    if (nav) nav.classList.toggle("scrolled", window.scrollY > 8);
    if (navProgress) {
      var max = docEl.scrollHeight - window.innerHeight;
      var progress = max > 0 ? Math.min(1, Math.max(0, window.scrollY / max)) : 0;
      navProgress.style.transform = "scaleX(" + progress.toFixed(4) + ")";
    }
  }

  var scrollTicking = false;
  function requestScroll() {
    if (scrollTicking) return;
    scrollTicking = true;
    window.requestAnimationFrame(function () {
      scrollTicking = false;
      onScroll();
    });
  }
  window.addEventListener("scroll", requestScroll, { passive: true });
  window.addEventListener("resize", requestScroll);
  onScroll();

  /* Highlight the nav link for the section crossing the middle of the viewport. */
  var sectionAnchors = [];
  Array.prototype.forEach.call(document.querySelectorAll('#navLinks a[href^="#"]'), function (a) {
    var id = a.getAttribute("href").slice(1);
    if (document.getElementById(id)) sectionAnchors.push({ id: id, link: a });
  });
  if (sectionAnchors.length && "IntersectionObserver" in window) {
    var inBand = {};
    var sectionObserver = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          inBand[entry.target.id] = entry.isIntersecting;
        });
        var currentId = "";
        sectionAnchors.forEach(function (item) {
          if (!currentId && inBand[item.id]) currentId = item.id;
        });
        sectionAnchors.forEach(function (item) {
          if (item.id === currentId) item.link.setAttribute("aria-current", "true");
          else item.link.removeAttribute("aria-current");
        });
      },
      { rootMargin: "-42% 0px -52% 0px", threshold: 0 }
    );
    sectionAnchors.forEach(function (item) {
      sectionObserver.observe(document.getElementById(item.id));
    });
  }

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
    revealEls.forEach(function (el) {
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

  /* ---------- Hero noise filter (canvas) ---------- */
  var noiseDemo = document.getElementById("noiseDemo");
  var noiseCanvas = document.getElementById("noiseCanvas");
  var noiseToggle = document.getElementById("noiseToggle");

  if (noiseDemo && noiseCanvas && noiseToggle && noiseCanvas.getContext) {
    (function () {
      var ctx = noiseCanvas.getContext("2d");
      var quiet = false; // starts noisy, then settles once on first paint
      var calm = 0; // 0 = noise, 1 = calm
      var width = 0;
      var height = 0;
      var dpr = 1;
      var phases = [];
      var visible = true;
      var running = false;
      var lastNow = 0;
      var introTimer = 0;

      for (var p = 0; p < 96; p++) {
        phases.push({
          a: Math.random() * Math.PI * 2,
          s: 0.55 + Math.random() * 1.3,
          p: Math.random()
        });
      }

      function sizeCanvas() {
        var rect = noiseCanvas.getBoundingClientRect();
        if (!rect.width || !rect.height) return;
        dpr = Math.min(window.devicePixelRatio || 1, 2);
        width = rect.width;
        height = rect.height;
        noiseCanvas.width = Math.round(width * dpr);
        noiseCanvas.height = Math.round(height * dpr);
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      }

      function draw(now) {
        if (!width || !height) sizeCanvas();
        if (!width || !height) return;

        var dt = lastNow ? Math.min(42, now - lastNow) : 16.67;
        lastNow = now;
        var target = quiet ? 1 : 0;
        if (reduceMotion.matches) {
          calm = target;
        } else {
          calm += (target - calm) * (1 - Math.exp(-dt / 175));
        }
        var e = calm * calm * (3 - 2 * calm); // smoothstep

        ctx.clearRect(0, 0, width, height);

        var count = Math.max(20, Math.round(width / 9.5));
        var step = width / count;
        var barW = Math.max(3, Math.min(6, step * 0.44));
        var baseY = height - 5;
        var usableH = height - 14;
        var t = now;

        for (var i = 0; i < count; i++) {
          var ph = phases[i % phases.length];

          // Calm: a slow, low, breathing wave.
          var q = 0.18 + 0.115 * Math.sin(i * 0.36 + t * 0.00055) + 0.05 * Math.sin(i * 0.15 - t * 0.0004);
          if (q < 0.045) q = 0.045;

          // Noise: layered fast oscillation, different for every bar.
          var fast = t * 0.0032;
          var n1 = 0.5 + 0.5 * Math.sin(fast * ph.s + ph.a + Math.sin(fast * 0.31 + i * 0.7) * 1.6);
          var n2 = 0.5 + 0.5 * Math.sin(fast * 0.83 * ph.s + i * 2.13 + ph.p * 6.28);
          var loud = 0.14 + 0.8 * Math.pow(n1 * 0.62 + n2 * 0.38, 1.35);

          var hNorm = loud + (q - loud) * e;
          var h = Math.max(3, hNorm * usableH);

          // Grey noise settles into brand blue.
          var grayT = 0.35 + 0.45 * ph.p;
          var gr = 168 - 36 * grayT;
          var gg = 184 - 34 * grayT;
          var gb = 204 - 28 * grayT;
          var r = Math.round(gr + (42 - gr) * e);
          var g = Math.round(gg + (167 - gg) * e);
          var b = Math.round(gb + (223 - gb) * e);
          var alpha = 0.55 + 0.35 * e;

          ctx.fillStyle = "rgba(" + r + "," + g + "," + b + "," + alpha.toFixed(3) + ")";
          var x = i * step + (step - barW) / 2;
          var y = baseY - h;
          if (ctx.roundRect) {
            ctx.beginPath();
            ctx.roundRect(x, y, barW, h, barW / 2);
            ctx.fill();
          } else {
            ctx.fillRect(x, y, barW, h);
          }
        }
      }

      function frame(now) {
        running = false;
        draw(now);
        if (visible && !document.hidden && !reduceMotion.matches) schedule();
      }

      function schedule() {
        if (running || reduceMotion.matches || document.hidden || !visible) return;
        running = true;
        window.requestAnimationFrame(frame);
      }

      function softRedraw() {
        if (reduceMotion.matches) {
          lastNow = 0;
          draw(window.performance ? window.performance.now() : Date.now());
        } else {
          schedule();
        }
      }

      function applyMode() {
        noiseDemo.setAttribute("data-mode", quiet ? "quiet" : "loud");
        noiseToggle.setAttribute("aria-checked", quiet ? "true" : "false");
      }

      sizeCanvas();
      applyMode();

      if (reduceMotion.matches) {
        quiet = true;
        calm = 1;
        applyMode();
        softRedraw();
      } else {
        schedule();
        // One authored moment: noise flickers, then quiet mode settles in.
        introTimer = window.setTimeout(function () {
          introTimer = 0;
          quiet = true;
          applyMode();
          schedule();
        }, 520);
      }

      noiseToggle.addEventListener("click", function () {
        if (introTimer) {
          window.clearTimeout(introTimer);
          introTimer = 0;
        }
        quiet = !quiet;
        applyMode();
        if (reduceMotion.matches) calm = quiet ? 1 : 0;
        softRedraw();
      });

      if ("IntersectionObserver" in window) {
        new IntersectionObserver(
          function (entries) {
            visible = entries[0].isIntersecting;
            if (visible) schedule();
          },
          { threshold: 0.04 }
        ).observe(noiseDemo);
      } else {
        visible = true;
        schedule();
      }

      window.addEventListener("resize", function () {
        sizeCanvas();
        softRedraw();
      });
      document.addEventListener("visibilitychange", function () {
        if (!document.hidden) schedule();
      });

      if (reduceMotion.addEventListener) {
        reduceMotion.addEventListener("change", function () {
          if (reduceMotion.matches) {
            calm = quiet ? 1 : 0;
            softRedraw();
          } else {
            schedule();
          }
        });
      }
    })();
  }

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
    var dlItems = Array.prototype.slice.call(dlMenu.querySelectorAll(".dl-item"));

    dlToggle.addEventListener("click", function (e) {
      e.stopPropagation();
      setDlMenu(dlMenu.hidden);
    });
    dlToggle.addEventListener("keydown", function (e) {
      if (e.key === "ArrowDown") {
        e.preventDefault();
        setDlMenu(true);
        if (dlItems[0]) dlItems[0].focus();
      }
    });
    dlMenu.addEventListener("keydown", function (e) {
      var idx = dlItems.indexOf(document.activeElement);
      if (e.key === "ArrowDown") {
        e.preventDefault();
        dlItems[(idx + 1) % dlItems.length].focus();
      } else if (e.key === "ArrowUp") {
        e.preventDefault();
        dlItems[(idx - 1 + dlItems.length) % dlItems.length].focus();
      } else if (e.key === "Home") {
        e.preventDefault();
        dlItems[0].focus();
      } else if (e.key === "End") {
        e.preventDefault();
        dlItems[dlItems.length - 1].focus();
      } else if (e.key === "Escape") {
        e.preventDefault();
        setDlMenu(false);
        dlToggle.focus();
      }
    });
    dlMenu.addEventListener("click", function (e) {
      if (e.target.closest("a")) setDlMenu(false);
    });
    document.addEventListener("click", function (e) {
      if (dlMenu.hidden) return;
      if (!e.target.closest("#dlSplit")) setDlMenu(false);
    });
    document.addEventListener("focusin", function (e) {
      if (!dlMenu.hidden && !e.target.closest("#dlSplit")) setDlMenu(false);
    });
    document.addEventListener("keydown", function (e) {
      if (e.key === "Escape" && !dlMenu.hidden) {
        setDlMenu(false);
        dlToggle.focus();
      }
    });
  }

  /* ---------- Screenshot lightbox ---------- */
  var lightbox = document.getElementById("lightbox");
  if (lightbox && typeof lightbox.showModal === "function") {
    var lbImage = document.getElementById("lightboxImage");
    var lbNum = document.getElementById("lightboxNum");
    var lbTitle = document.getElementById("lightboxTitle");
    var lbDesc = document.getElementById("lightboxDesc");
    var lbClose = document.getElementById("lightboxClose");
    var lbPrev = document.getElementById("lightboxPrev");
    var lbNext = document.getElementById("lightboxNext");
    var shots = [];
    var currentShot = 0;

    Array.prototype.forEach.call(document.querySelectorAll(".shot"), function (fig) {
      var img = fig.querySelector("img");
      var cap = fig.querySelector("figcaption");
      var openBtn = fig.querySelector(".shot-open");
      if (!img || !cap || !openBtn) return;
      var numEl = cap.querySelector(".shot-num");
      var titleEl = cap.querySelector("strong");
      var index = shots.length;
      shots.push({
        src: img.getAttribute("src"),
        alt: img.getAttribute("alt") || "",
        num: numEl ? numEl.textContent.trim() : "",
        title: titleEl ? titleEl.textContent.trim() : "",
        trigger: openBtn
      });
      openBtn.addEventListener("click", function () {
        openLightbox(index);
      });
    });

    function renderShot() {
      var s = shots[currentShot];
      if (!s || !lbImage) return;
      lbImage.src = s.src;
      lbImage.alt = s.alt;
      if (lbNum) lbNum.textContent = s.num;
      if (lbTitle) lbTitle.textContent = s.title;
      if (lbDesc) lbDesc.textContent = s.alt;
    }

    function openLightbox(index) {
      currentShot = index;
      renderShot();
      if (!lightbox.open) lightbox.showModal();
      document.body.classList.add("lightbox-open");
    }

    function stepShot(dir) {
      if (!shots.length) return;
      currentShot = (currentShot + dir + shots.length) % shots.length;
      renderShot();
    }

    if (lbClose) {
      lbClose.addEventListener("click", function () {
        lightbox.close();
      });
    }
    if (lbPrev) {
      lbPrev.addEventListener("click", function () {
        stepShot(-1);
      });
    }
    if (lbNext) {
      lbNext.addEventListener("click", function () {
        stepShot(1);
      });
    }
    lightbox.addEventListener("keydown", function (e) {
      if (e.key === "ArrowLeft") {
        e.preventDefault();
        stepShot(-1);
      } else if (e.key === "ArrowRight") {
        e.preventDefault();
        stepShot(1);
      }
    });
    lightbox.addEventListener("click", function (e) {
      if (!e.target.closest(".lightbox-figure") && !e.target.closest(".lightbox-btn")) lightbox.close();
    });
    lightbox.addEventListener("close", function () {
      document.body.classList.remove("lightbox-open");
      var s = shots[currentShot];
      if (s && s.trigger) s.trigger.focus();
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
