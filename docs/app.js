/* FedoraTube landing page — interactions, motion + live release info */
(function () {
  "use strict";

  var REPO = "muhammadmarowan/FedoraTube";
  var TAU = Math.PI * 2;
  var reduceMotion = window.matchMedia
    ? window.matchMedia("(prefers-reduced-motion: reduce)")
    : { matches: false, addEventListener: null };

  function mulberry(seed) {
    return function () {
      seed |= 0;
      seed = (seed + 0x6d2b79f5) | 0;
      var t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  function onReduceChange(fn) {
    if (reduceMotion.addEventListener) reduceMotion.addEventListener("change", fn);
    else if (reduceMotion.addListener) reduceMotion.addListener(fn);
  }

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
    if (nav) nav.classList.toggle("scrolled", window.scrollY > 12);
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
  Array.prototype.forEach.call(document.querySelectorAll("#navLinks a[data-nav]"), function (a) {
    var id = a.getAttribute("data-nav");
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
        if (!currentId) return;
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
      if (window.innerWidth > 980) closeMenu();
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

  /* ---------- Hero canvas: particle planet + stars + drifting sparks ---------- */
  function initHeroCanvas() {
    var canvas = document.getElementById("heroCanvas");
    var hero = document.getElementById("top");
    if (!canvas || !hero || !canvas.getContext) return;
    var ctx = canvas.getContext("2d");
    if (!ctx) return;

    var W = 0, H = 0, DPR = 1, cx = 0, topY = 0, R = 0, cy = 0;
    var stars = [], dots = [], sparks = [];
    var running = false, visible = true, raf = 0, last = 0;
    var rot = 0.35, rise = 0;
    var px = 0, py = 0, tx = 0, ty = 0;

    function build() {
      var rect = hero.getBoundingClientRect();
      W = Math.max(1, Math.round(rect.width));
      H = Math.max(1, Math.round(rect.height));
      DPR = Math.min(window.devicePixelRatio || 1, 1.5);
      canvas.width = Math.round(W * DPR);
      canvas.height = Math.round(H * DPR);
      ctx.setTransform(DPR, 0, 0, DPR, 0, 0);

      cx = W / 2;
      topY = H * (W < 760 ? 0.69 : 0.665);
      R = Math.max(W * 1.16, 820);
      cy = topY + R;

      var rnd = mulberry(20261227);

      // Dots on the visible cap of a large sphere (a slow-turning planet horizon)
      var sinMin = Math.max(0, (cy - H * 1.03) / R);
      var latMin = Math.asin(Math.min(0.995, sinMin));
      var n = Math.round(Math.min(3000, Math.max(1100, W * 1.65)));
      dots = [];
      for (var i = 0; i < n; i++) {
        var u = rnd();
        dots.push({
          lat: latMin + (Math.PI / 2 - latMin) * Math.pow(u, 1.2),
          lon: rnd() * TAU,
          s: 0.55 + Math.pow(rnd(), 2.4) * 1.75,
          a: 0.22 + rnd() * 0.72,
          tw: rnd() * TAU,
          sp: 0.3 + rnd() * 1.3,
          c: rnd()
        });
      }

      // Stars in the sky above the horizon
      var nst = Math.round(Math.min(150, Math.max(60, W / 11)));
      stars = [];
      for (var k = 0; k < nst; k++) {
        stars.push({
          x: rnd() * W,
          y: rnd() * topY * 1.02,
          s: 0.5 + Math.pow(rnd(), 3.2) * 1.4,
          a: 0.14 + rnd() * 0.55,
          ph: rnd() * TAU,
          sp: 0.35 + rnd() * 1.25,
          c: rnd()
        });
      }

      // Sparks of "noise" drifting up from the horizon and dissolving
      var ns = Math.round(Math.min(120, Math.max(46, W / 12)));
      sparks = [];
      for (var j = 0; j < ns; j++) {
        var sy = topY - 30 + rnd() * (H - topY) * 0.85;
        sparks.push({
          x: rnd() * W,
          y: Math.min(H - 4, sy),
          vx: (rnd() - 0.5) * 0.14,
          vy: -(0.05 + rnd() * 0.16),
          s: 0.6 + rnd() * 1.5,
          a: 0.1 + rnd() * 0.42,
          ph: rnd() * TAU,
          c: rnd()
        });
      }

      if (reduceMotion.matches) {
        rise = 0;
      }
    }

    function draw(now) {
      if (!W || !H) return;
      var t = now * 0.001;
      ctx.clearRect(0, 0, W, H);

      px += (tx - px) * 0.045;
      py += (ty - py) * 0.045;

      // Soft horizon glow
      var gx = cx + px * 14, gy = topY + 86 + py * 8;
      var rad = Math.max(W * 0.6, 520);
      var g = ctx.createRadialGradient(gx, gy, 0, gx, gy, rad);
      g.addColorStop(0, "rgba(42,167,223,0.22)");
      g.addColorStop(0.45, "rgba(24,110,170,0.1)");
      g.addColorStop(1, "rgba(5,8,12,0)");
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, W, H);

      ctx.globalCompositeOperation = "lighter";

      // Stars
      for (var i = 0; i < stars.length; i++) {
        var st = stars[i];
        var tw = 0.62 + 0.38 * Math.sin(t * st.sp + st.ph);
        ctx.fillStyle = "rgba(214,232,246," + (st.a * tw).toFixed(3) + ")";
        ctx.beginPath();
        ctx.arc(st.x + px * (2 + st.c * 5), st.y + py * 2, st.s, 0, TAU);
        ctx.fill();
      }

      // Drifting sparks
      for (var j = 0; j < sparks.length; j++) {
        var s = sparks[j];
        if (!reduceMotion.matches) {
          s.y += s.vy;
          s.x += s.vx + Math.sin(t * 0.6 + s.ph) * 0.08;
          if (s.y < topY - 70) {
            s.y = H * (0.86 + Math.random() * 0.16);
            s.x = Math.random() * W;
          }
        }
        var fade = Math.min(1, Math.max(0, (s.y - (topY - 70)) / 110));
        var sa = s.a * fade * (0.6 + 0.4 * Math.sin(t * 1.4 + s.ph));
        if (sa <= 0.002) continue;
        ctx.fillStyle =
          s.c > 0.42
            ? "rgba(120,205,245," + sa.toFixed(3) + ")"
            : "rgba(190,186,176," + sa.toFixed(3) + ")";
        ctx.beginPath();
        ctx.arc(s.x, s.y, s.s, 0, TAU);
        ctx.fill();
      }

      // Planet shell
      var rotNow = rot + px * 0.00045;
      var yShift = cy + rise + py * 4;
      var xShift = cx + px * 8;
      for (var d = 0; d < dots.length; d++) {
        var p = dots[d];
        var cosL = Math.cos(p.lat), sinL = Math.sin(p.lat);
        var ang = p.lon + rotNow;
        var zn = Math.cos(ang);
        var x = xShift + R * cosL * Math.sin(ang);
        var y = yShift - R * sinL;
        if (y > H + 8 || x < -8 || x > W + 8) continue;
        var depth = 0.55 + 0.45 * (zn * 0.5 + 0.5);
        var twk = 0.58 + 0.42 * Math.sin(t * p.sp + p.tw);
        var a = p.a * depth * twk;
        var sz = p.s * (0.8 + depth * 0.35);
        if (p.c < 0.58) ctx.fillStyle = "rgba(226,241,252," + (a * 0.85).toFixed(3) + ")";
        else if (p.c < 0.9) ctx.fillStyle = "rgba(104,196,242," + a.toFixed(3) + ")";
        else ctx.fillStyle = "rgba(150,224,255," + (a * 0.95).toFixed(3) + ")";
        ctx.beginPath();
        ctx.arc(x, y, sz, 0, TAU);
        ctx.fill();
      }

      ctx.globalCompositeOperation = "source-over";
    }

    function frame(now) {
      if (!running) return;
      var dt = last ? Math.min(50, now - last) : 16.7;
      last = now;
      if (rise > 0.1) rise *= Math.exp(-dt / 420);
      else rise = 0;
      rot += dt * 0.000026;
      draw(now);
      if (visible && !document.hidden && !reduceMotion.matches) {
        raf = window.requestAnimationFrame(frame);
      } else {
        running = false;
      }
    }

    function start() {
      if (running || reduceMotion.matches || document.hidden || !visible) return;
      running = true;
      last = 0;
      raf = window.requestAnimationFrame(frame);
    }

    function stop() {
      running = false;
      if (raf) window.cancelAnimationFrame(raf);
    }

    build();
    if (reduceMotion.matches) {
      draw(window.performance ? window.performance.now() : Date.now());
    } else {
      rise = 150;
      start();
    }

    hero.addEventListener(
      "pointermove",
      function (e) {
        if (e.pointerType === "touch") return;
        var r = hero.getBoundingClientRect();
        tx = ((e.clientX - r.left) / r.width - 0.5) * 2;
        ty = ((e.clientY - r.top) / r.height - 0.5) * 2;
      },
      { passive: true }
    );
    hero.addEventListener("pointerleave", function () {
      tx = 0;
      ty = 0;
    });

    if ("IntersectionObserver" in window) {
      new IntersectionObserver(
        function (entries) {
          visible = entries[0].isIntersecting;
          if (visible) start();
          else stop();
        },
        { threshold: 0.01 }
      ).observe(hero);
    }

    document.addEventListener("visibilitychange", function () {
      if (!document.hidden) start();
      else stop();
    });

    var resizeTimer = 0;
    window.addEventListener("resize", function () {
      window.clearTimeout(resizeTimer);
      resizeTimer = window.setTimeout(function () {
        build();
        if (!running) draw(window.performance ? window.performance.now() : Date.now());
        start();
      }, 140);
    });

    onReduceChange(function () {
      stop();
      build();
      draw(window.performance ? window.performance.now() : Date.now());
      start();
    });
  }
  initHeroCanvas();

  /* ---------- Screenshot stage: quiet starfield ---------- */
  function initShotsStars() {
    var canvas = document.getElementById("shotsStars");
    var sec = document.getElementById("screenshots");
    if (!canvas || !sec || !canvas.getContext) return;
    var ctx = canvas.getContext("2d");
    if (!ctx) return;

    function paint() {
      var rect = sec.getBoundingClientRect();
      var W = Math.round(rect.width), H = Math.round(rect.height);
      if (!W || !H) return;
      var dpr = Math.min(window.devicePixelRatio || 1, 1.5);
      canvas.width = Math.round(W * dpr);
      canvas.height = Math.round(H * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.clearRect(0, 0, W, H);

      var rnd = mulberry(77);
      var n = Math.round(Math.min(150, Math.max(50, W / 11)));
      for (var i = 0; i < n; i++) {
        var x = rnd() * W, y = rnd() * H;
        var s = 0.4 + Math.pow(rnd(), 3) * 1.5;
        var a = 0.1 + rnd() * 0.5;
        ctx.fillStyle = rnd() > 0.78 ? "rgba(140,215,250," + a.toFixed(3) + ")" : "rgba(225,236,248," + a.toFixed(3) + ")";
        ctx.beginPath();
        ctx.arc(x, y, s, 0, TAU);
        ctx.fill();
      }
      for (var j = 0; j < 5; j++) {
        var gx = rnd() * W, gy = rnd() * H * 0.9;
        var gr = ctx.createRadialGradient(gx, gy, 0, gx, gy, 7);
        gr.addColorStop(0, "rgba(180,230,255,0.85)");
        gr.addColorStop(1, "rgba(120,200,245,0)");
        ctx.fillStyle = gr;
        ctx.beginPath();
        ctx.arc(gx, gy, 7, 0, TAU);
        ctx.fill();
      }
    }

    paint();
    var tmr = 0;
    window.addEventListener("resize", function () {
      window.clearTimeout(tmr);
      tmr = window.setTimeout(paint, 180);
    });
  }
  initShotsStars();

  /* ---------- Statement: scroll-driven word reveal ---------- */
  function initStatement() {
    var root = document.getElementById("statementText");
    var pin = document.getElementById("statementPin");
    if (!root || !pin) return;

    var words = [];
    var targets = [];
    var FROM = [203, 202, 196];
    var INK = [11, 11, 12];
    var BLUE = [10, 110, 158];
    var FADE = 4.2;
    var SPREAD = 0.8;

    function wrap(node, accent) {
      var kids = Array.prototype.slice.call(node.childNodes);
      kids.forEach(function (child) {
        if (child.nodeType === 3) {
          if (!/\S/.test(child.nodeValue)) return;
          var parts = child.nodeValue.split(/(\s+)/);
          var frag = document.createDocumentFragment();
          parts.forEach(function (part) {
            if (!part) return;
            if (/^\s+$/.test(part)) {
              frag.appendChild(document.createTextNode(part));
              return;
            }
            var isAccent = accent || (node.nodeType === 1 && node.classList && node.classList.contains("accent"));
            var span = document.createElement("span");
            span.className = "w" + (isAccent ? " accent" : "");
            span.textContent = part;
            frag.appendChild(span);
            words.push(span);
            targets.push(isAccent ? BLUE : INK);
          });
          node.replaceChild(frag, child);
        } else if (child.nodeType === 1) {
          var acc = accent || (child.classList && child.classList.contains("accent"));
          wrap(child, acc);
        }
      });
    }
    wrap(root, false);
    if (!words.length) return;

    function mix(a, b, t) {
      return Math.round(a + (b - a) * t);
    }

    function tint() {
      var n = words.length;
      if (reduceMotion.matches) {
        for (var c = 0; c < n; c++) words[c].style.color = "";
        return;
      }
      var rect = pin.getBoundingClientRect();
      var vh = window.innerHeight || docEl.clientHeight || 800;
      var total = rect.height - vh;
      var p = total > 0 ? Math.min(1, Math.max(0, -rect.top / total)) : 1;
      var head = (p / SPREAD) * (n + FADE);
      for (var i = 0; i < n; i++) {
        var t = Math.min(1, Math.max(0, (head - i) / FADE));
        t = t * t * (3 - 2 * t);
        var c2 = targets[i];
        words[i].style.color =
          "rgb(" + mix(FROM[0], c2[0], t) + "," + mix(FROM[1], c2[1], t) + "," + mix(FROM[2], c2[2], t) + ")";
      }
    }

    var ticking = false;
    function requestTint() {
      if (ticking) return;
      ticking = true;
      window.requestAnimationFrame(function () {
        ticking = false;
        tint();
      });
    }
    window.addEventListener("scroll", requestTint, { passive: true });
    window.addEventListener("resize", requestTint);
    onReduceChange(requestTint);
    tint();
  }
  initStatement();

  /* ---------- Hero APK builds dropdown ---------- */
  var dlToggle = document.getElementById("dlToggle");
  var dlMenu = document.getElementById("dlMenu");
  var dlSplit = document.getElementById("dlSplit");

  var heroTop = document.getElementById("top");
  var heroInner = heroTop ? heroTop.querySelector(".hero-inner") : null;

  function liftHero(px) {
    if (!heroTop || !heroInner) return;
    if (px > 0.5) {
      heroTop.style.setProperty("--lift", Math.round(px) + "px");
      heroTop.classList.add("lift");
    } else {
      heroTop.classList.remove("lift");
      heroTop.style.removeProperty("--lift");
    }
  }

  function setDlMenu(open) {
    if (!dlToggle || !dlMenu) return;
    dlMenu.hidden = !open;
    dlToggle.setAttribute("aria-expanded", open ? "true" : "false");
    if (!dlSplit) return;
    // If re-measuring while a previous lift is still transitioning, measure from the natural spot.
    var liftedBy = 0;
    if (heroTop && heroTop.classList.contains("lift")) {
      liftedBy = parseFloat(heroTop.style.getPropertyValue("--lift")) || 0;
    }
    dlSplit.classList.toggle("open", open);
    dlSplit.classList.remove("drop-up");
    dlMenu.style.maxHeight = "";
    dlMenu.style.overflowY = "";
    liftHero(0);
    if (!open) return;

    var GAP = 14;
    var EDGE = 12;
    var rect = dlSplit.getBoundingClientRect();
    var menuH = dlMenu.offsetHeight;
    var overhang = rect.bottom + liftedBy + GAP + menuH - (window.innerHeight - EDGE);
    if (overhang <= 0) return;

    // Not enough room below: try lifting the hero copy a little so the menu still drops down,
    // otherwise flip it above the button (and cap + scroll it on very short screens).
    var navH = nav ? nav.offsetHeight : 72;
    var naturalTop = heroTop && heroInner
      ? heroTop.getBoundingClientRect().top + heroInner.offsetTop
      : 0;
    var liftLimit = Math.max(0, naturalTop - Math.round(navH * 0.6) - EDGE);
    if (overhang <= liftLimit) {
      liftHero(overhang);
    } else {
      dlSplit.classList.add("drop-up");
      var cap = rect.top + liftedBy - GAP - (navH + 10);
      if (menuH > cap) {
        dlMenu.style.maxHeight = Math.max(120, cap) + "px";
        dlMenu.style.overflowY = "auto";
      }
    }
  }
  window.addEventListener("resize", function () {
    if (dlMenu && !dlMenu.hidden) setDlMenu(true);
  });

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
