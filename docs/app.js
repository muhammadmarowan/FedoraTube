/* FedoraTube landing page — interactions, motion, ambient wind + live release info */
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

  /* ---------- Feature cards: pointer-following spotlight ---------- */
  Array.prototype.forEach.call(document.querySelectorAll(".feature-card"), function (card) {
    card.addEventListener(
      "pointermove",
      function (e) {
        if (e.pointerType === "touch") return;
        var r = card.getBoundingClientRect();
        if (!r.width || !r.height) return;
        card.style.setProperty("--mx", (((e.clientX - r.left) / r.width) * 100).toFixed(1) + "%");
        card.style.setProperty("--my", (((e.clientY - r.top) / r.height) * 100).toFixed(1) + "%");
      },
      { passive: true }
    );
  });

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

  /* ============================================================
     Hero canvas: rotating blue Earth, starfield, orbit + wind streams
     Earth textures come from earth-data.js (NASA Blue Marble / Black Marble).
     ============================================================ */
  function loadPixels(src) {
    return new Promise(function (resolve) {
      if (!src) {
        resolve(null);
        return;
      }
      var img = new Image();
      img.onload = function () {
        try {
          var c = document.createElement("canvas");
          c.width = img.naturalWidth;
          c.height = img.naturalHeight;
          var x = c.getContext("2d");
          x.drawImage(img, 0, 0);
          var id = x.getImageData(0, 0, c.width, c.height);
          resolve({ w: c.width, h: c.height, data: id.data });
        } catch (e) {
          resolve(null);
        }
      };
      img.onerror = function () {
        resolve(null);
      };
      img.src = src;
    });
  }

  function initHeroCanvas() {
    var canvas = document.getElementById("heroCanvas");
    var hero = document.getElementById("top");
    if (!canvas || !hero || !canvas.getContext) return;
    var ctx = canvas.getContext("2d");
    if (!ctx) return;
    var earthSlot = hero.querySelector(".earth-slot");

    var W = 0, H = 0, DPR = 1, cx = 0, cy = 0, R = 0;
    var stars = [], flares = [], streams = [];
    var running = false, visible = true, raf = 0, last = 0, frameNo = 0;
    var rot = -0.55, intro = 0;
    var px = 0, py = 0, tx = 0, ty = 0;
    var tex = null;
    var earthBuf = null, ectx = null, eImg = null, earthD = 0, earthCache = null, earthDirty = true;

    function easeOut(t) {
      return 1 - Math.pow(1 - t, 3);
    }
    function clamp01(v) {
      return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    function prepareTextures() {
      var data = window.FT_EARTH;
      if (!data || !data.day || typeof Promise === "undefined") return;
      Promise.all([loadPixels(data.day), loadPixels(data.clouds), loadPixels(data.lights)]).then(function (res) {
        if (!res[0] || !res[1] || !res[2]) return;
        var day = res[0], clouds = res[1], lights = res[2];
        var dd = day.data;
        var ocean = new Uint8Array(day.w * day.h);
        for (var i = 0, p = 0; i < ocean.length; i++, p += 4) {
          ocean[i] = dd[p + 2] > dd[p + 1] * 1.12 && dd[p + 2] > dd[p] * 1.3 && dd[p + 2] > 16 ? 1 : 0;
        }
        tex = { day: day, clouds: clouds, lights: lights, ocean: ocean };
        earthDirty = true;
        prepareEarth();
        renderEarth();
        if (reduceMotion.matches) draw(window.performance ? window.performance.now() : Date.now(), 0);
      });
    }

    /* Precompute the view-space sphere geometry once per size. */
    function prepareEarth() {
      if (!tex) return;
      var wanted = Math.round(2 * R * Math.min(DPR, 1.25));
      wanted -= wanted % 2;
      wanted = Math.max(280, Math.min(680, wanted));
      if (earthBuf && earthD === wanted && earthCache) return;
      earthD = wanted;
      if (!earthBuf) earthBuf = document.createElement("canvas");
      earthBuf.width = wanted;
      earthBuf.height = wanted;
      ectx = earthBuf.getContext("2d");
      eImg = ectx.createImageData(wanted, wanted);
      earthCache = null;

      var half = wanted / 2;
      var x, y, u, v, d2, n = 0;
      for (y = 0; y < wanted; y++) {
        v = (y + 0.5 - half) / half;
        for (x = 0; x < wanted; x++) {
          u = (x + 0.5 - half) / half;
          if (u * u + v * v < 1) n++;
        }
      }

      var idx = new Uint32Array(n);
      var tx0 = new Float32Array(n);
      var baseDay = new Int32Array(n);
      var baseCloud = new Int32Array(n);
      var baseLight = new Int32Array(n);
      var oceanBase = new Int32Array(n);
      var shade = new Float32Array(n);
      var spec = new Float32Array(n);
      var rim = new Float32Array(n);
      var alpha = new Uint8ClampedArray(n);

      // Sun direction in view space (upper-left, slightly in front) + half vector for the ocean glint
      var Lx = -0.62, Ly = 0.32, Lz = 0.718;
      var ll = Math.sqrt(Lx * Lx + Ly * Ly + Lz * Lz);
      Lx /= ll; Ly /= ll; Lz /= ll;
      var hx = Lx, hy = Ly, hz = Lz + 1;
      var hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
      hx /= hl; hy /= hl; hz /= hl;

      var dw = tex.day.w, dh = tex.day.h, cw = tex.clouds.w, ch = tex.clouds.h, lw = tex.lights.w, lh = tex.lights.h;
      var k = 0;
      for (y = 0; y < wanted; y++) {
        v = (y + 0.5 - half) / half;
        for (x = 0; x < wanted; x++) {
          u = (x + 0.5 - half) / half;
          d2 = u * u + v * v;
          if (d2 >= 1) continue;
          var nx = u, ny = -v;
          var nz = Math.sqrt(1 - d2);
          var d = Math.sqrt(d2);
          var lat = Math.asin(ny);
          var vy = 0.5 - lat / Math.PI;
          var lon = Math.atan2(nx, nz);

          idx[k] = ((y * wanted + x) * 4) >>> 0;
          tx0[k] = lon / TAU + 0.5;
          var dRow = Math.min(dh - 1, Math.max(0, (vy * dh) | 0));
          var cRow = Math.min(ch - 1, Math.max(0, (vy * ch) | 0));
          var lRow = Math.min(lh - 1, Math.max(0, (vy * lh) | 0));
          baseDay[k] = dRow * dw * 4;
          oceanBase[k] = dRow * dw;
          baseCloud[k] = cRow * cw * 4;
          baseLight[k] = lRow * lw * 4;

          var sh = nx * Lx + ny * Ly + nz * Lz;
          shade[k] = sh;
          var sp = nx * hx + ny * hy + nz * hz;
          spec[k] = sp > 0 ? Math.pow(sp, 42) : 0;
          rim[k] = Math.pow(1 - nz, 2.2);
          alpha[k] = Math.max(0, Math.min(1, (1 - d) * half * 0.95)) * 255;
          k++;
        }
      }
      earthCache = {
        n: n,
        idx: idx,
        tx0: tx0,
        baseDay: baseDay,
        baseCloud: baseCloud,
        baseLight: baseLight,
        oceanBase: oceanBase,
        shade: shade,
        spec: spec,
        rim: rim,
        alpha: alpha
      };
    }

    /* Software-shade the globe into an offscreen buffer (textures + lighting + clouds + city lights). */
    function renderEarth() {
      if (!tex || !earthCache || !eImg || !ectx) return;
      var day = tex.day, clouds = tex.clouds, lights = tex.lights, om = tex.ocean;
      var dd = day.data, dc = clouds.data, dl = lights.data;
      var dw = day.w, cw = clouds.w, lw = lights.w;
      var c = earthCache, out = eImg.data, n = c.n;
      var tx0 = c.tx0, baseDay = c.baseDay, baseCloud = c.baseCloud, baseLight = c.baseLight;
      var oceanBase = c.oceanBase, shade = c.shade, spec = c.spec, rim = c.rim, alpha = c.alpha, idx = c.idx;
      var rotD = (rot / TAU) * dw;
      var rotC = ((rot * 1.12 + 0.18) / TAU) * cw;
      var rotL = (rot / TAU) * lw;

      for (var i = 0; i < n; i++) {
        var t0 = tx0[i];
        var sh = shade[i];

        var mix = (sh + 0.14) * 2;
        if (mix < 0) mix = 0;
        else if (mix > 1) mix = 1;
        mix = mix * mix * (3 - 2 * mix);
        var lit = 0.13 + 0.98 * mix;

        // day texture (bilinear horizontally)
        var txd = t0 * dw + rotD;
        txd -= Math.floor(txd / dw) * dw;
        var c0 = txd | 0, f = txd - c0, c1 = c0 + 1;
        if (c1 >= dw) c1 = 0;
        var a4 = baseDay[i] + (c0 << 2), b4 = baseDay[i] + (c1 << 2);
        var r = dd[a4] + (dd[b4] - dd[a4]) * f;
        var g = dd[a4 + 1] + (dd[b4 + 1] - dd[a4 + 1]) * f;
        var b = dd[a4 + 2] + (dd[b4 + 2] - dd[a4 + 2]) * f;
        var isOcean = om[oceanBase[i] + c0];

        if (isOcean) {
          // lift the dark navy oceans into a vivid, luminous blue
          r = r * 0.45 + 4;
          g = g * 0.82 + 22;
          b = b * 1.42 + 68;
        } else {
          r = r * 1.12 + 4;
          g = g * 1.07 + 5;
          b = b * 1.04 + 4;
        }
        r *= lit; g *= lit; b *= lit;

        // drifting cloud layer
        var txc = t0 * cw + rotC;
        txc -= Math.floor(txc / cw) * cw;
        var cc0 = txc | 0, cf = txc - cc0, cc1 = cc0 + 1;
        if (cc1 >= cw) cc1 = 0;
        var ca4 = baseCloud[i] + (cc0 << 2), cb4 = baseCloud[i] + (cc1 << 2);
        var cloudV = dc[ca4] + (dc[cb4] - dc[ca4]) * cf;
        var cov = (cloudV - 30) / 205;
        if (cov < 0) cov = 0;
        else if (cov > 1) cov = 1;
        cov *= 0.88;
        if (cov > 0.012) {
          var cl = 0.14 + 0.98 * mix;
          var inv = 1 - cov;
          r = r * inv + 233 * cl * cov;
          g = g * inv + 241 * cl * cov;
          b = b * inv + 255 * cl * cov;
        }

        // city lights on the night side
        var night = 1 - (sh + 0.08) * 3.2;
        if (night > 0.012) {
          if (night > 1) night = 1;
          var txl = t0 * lw + rotL;
          txl -= Math.floor(txl / lw) * lw;
          var l4 = baseLight[i] + ((txl | 0) << 2);
          var nl = night * 1.15;
          var lr = dl[l4] - 22, lg = dl[l4 + 1] - 22, lb = dl[l4 + 2] - 30;
          if (lr > 0) r += lr * 1.9 * nl;
          if (lg > 0) g += lg * 1.5 * nl;
          if (lb > 0) b += lb * 1.2 * nl;
        }

        // sunlight glinting off the oceans
        if (isOcean) {
          var sp2 = spec[i] * mix;
          if (sp2 > 0.01) {
            r += sp2 * 150;
            g += sp2 * 190;
            b += sp2 * 235;
          }
        }

        // blue atmospheric limb scattering
        var rm = rim[i];
        var side = 0.5 + 0.5 * (sh > 0 ? (sh > 1 ? 1 : sh) : 0);
        r += 44 * rm * side;
        g += 112 * rm * side;
        b += 214 * rm * side;

        var o = idx[i];
        out[o] = r > 255 ? 255 : r;
        out[o + 1] = g > 255 ? 255 : g;
        out[o + 2] = b > 255 ? 255 : b;
        out[o + 3] = alpha[i];
      }
      ectx.putImageData(eImg, 0, 0);
    }

    function drawPlaceholder(ex, ey, Re) {
      var g = ctx.createRadialGradient(ex - Re * 0.35, ey - Re * 0.35, Re * 0.08, ex, ey, Re);
      g.addColorStop(0, "#2a7cc4");
      g.addColorStop(0.55, "#0c4380");
      g.addColorStop(1, "#031024");
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.arc(ex, ey, Re, 0, TAU);
      ctx.fill();
    }

    function strokeOrbit(ex, ey, Re, front) {
      var a = -0.34, ca = Math.cos(a), sa = Math.sin(a);
      var orx = Re * 1.34, ory = Re * 0.34;
      var start = front ? 0 : Math.PI;
      ctx.beginPath();
      for (var k = 0; k <= 72; k++) {
        var tt = start + (k / 72) * Math.PI;
        var ct = Math.cos(tt), st = Math.sin(tt);
        var ox = ex + orx * ct * ca - ory * st * sa;
        var oy = ey + orx * ct * sa + ory * st * ca;
        if (k === 0) ctx.moveTo(ox, oy);
        else ctx.lineTo(ox, oy);
      }
      ctx.strokeStyle = front ? "rgba(140,212,255,0.28)" : "rgba(140,212,255,0.1)";
      ctx.lineWidth = 1;
      ctx.stroke();
    }

    function drawSatellite(ex, ey, Re, t, front) {
      var a = -0.34, ca = Math.cos(a), sa = Math.sin(a);
      var orx = Re * 1.34, ory = Re * 0.34;
      var tt = t * 0.26 + 0.85;
      if (Math.sin(tt) >= 0 !== front) return;
      var ct = Math.cos(tt), st = Math.sin(tt);
      var ox = ex + orx * ct * ca - ory * st * sa;
      var oy = ey + orx * ct * sa + ory * st * ca;
      var g = ctx.createRadialGradient(ox, oy, 0, ox, oy, 11);
      g.addColorStop(0, "rgba(224,245,255,0.95)");
      g.addColorStop(0.25, "rgba(110,200,255,0.55)");
      g.addColorStop(1, "rgba(60,150,255,0)");
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.arc(ox, oy, 11, 0, TAU);
      ctx.fill();
      ctx.fillStyle = "#eaf7ff";
      ctx.beginPath();
      ctx.arc(ox, oy, 1.7, 0, TAU);
      ctx.fill();
    }

    function drawStreams(t, dtSec) {
      var reduce = reduceMotion.matches;
      ctx.lineCap = "round";
      for (var i = 0; i < streams.length; i++) {
        var s = streams[i];
        if (!reduce && dtSec > 0) {
          s.x += s.speed * dtSec;
          if (s.x > W + 80) {
            s.x = -s.len - 80 - Math.random() * 220;
            s.y = H * (0.1 + Math.random() * 0.82);
          }
        }
        var pulse = 0.55 + 0.45 * Math.sin(t * 0.35 + s.ph);
        var al = s.a * pulse;
        if (al <= 0.004) continue;
        var x0 = s.x, x1 = s.x + s.len;
        var grad = ctx.createLinearGradient(x0, 0, x1, 0);
        grad.addColorStop(0, "rgba(140,205,255,0)");
        grad.addColorStop(0.35, "rgba(150,212,255," + (al * 0.7).toFixed(3) + ")");
        grad.addColorStop(0.65, "rgba(214,240,255," + al.toFixed(3) + ")");
        grad.addColorStop(1, "rgba(140,205,255,0)");
        ctx.strokeStyle = grad;
        ctx.lineWidth = s.lw;
        ctx.beginPath();
        for (var q = 0; q <= 12; q++) {
          var xx = x0 + ((x1 - x0) * q) / 12;
          var yy = s.y + Math.sin(xx * s.wf + s.ph + t * 0.5) * s.amp + Math.sin(xx * 0.0042 + s.ph * 2) * s.amp * 0.45;
          if (q === 0) ctx.moveTo(xx, yy);
          else ctx.lineTo(xx, yy);
        }
        ctx.stroke();
      }
    }

    function draw(now, dtSec) {
      if (!W || !H) return;
      var t = now * 0.001;
      var reduce = reduceMotion.matches;
      ctx.clearRect(0, 0, W, H);

      px += (tx - px) * 0.045;
      py += (ty - py) * 0.045;

      var e = reduce ? 1 : easeOut(clamp01(intro));
      var ex = cx + px * 10;
      var ey = cy + py * 7 + (1 - e) * 24;
      var Re = R * (0.9 + 0.1 * e);

      // soft blue depth glow behind the globe
      ctx.globalCompositeOperation = "lighter";
      var bg = ctx.createRadialGradient(ex, ey, 0, ex, ey, Re * 1.9);
      bg.addColorStop(0, "rgba(24,92,170,0.22)");
      bg.addColorStop(0.45, "rgba(14,54,110,0.11)");
      bg.addColorStop(1, "rgba(4,10,24,0)");
      ctx.fillStyle = bg;
      ctx.fillRect(0, 0, W, H);

      // starfield
      for (var i = 0; i < stars.length; i++) {
        var st = stars[i];
        var tw = 0.62 + 0.38 * Math.sin(t * st.sp + st.ph);
        ctx.fillStyle =
          st.c > 0.8
            ? "rgba(150,215,255," + (st.a * tw).toFixed(3) + ")"
            : "rgba(222,235,248," + (st.a * tw).toFixed(3) + ")";
        ctx.beginPath();
        ctx.arc(st.x + px * st.d, st.y + py * st.d * 0.45, st.s, 0, TAU);
        ctx.fill();
      }
      for (var f = 0; f < flares.length; f++) {
        var fl = flares[f];
        var fa = 0.55 + 0.45 * Math.sin(t * 0.8 + fl.ph);
        var fg = ctx.createRadialGradient(fl.x + px * 3, fl.y + py * 2, 0, fl.x + px * 3, fl.y + py * 2, fl.r * 2.4);
        fg.addColorStop(0, "rgba(205,234,255," + (0.75 * fa).toFixed(3) + ")");
        fg.addColorStop(0.3, "rgba(120,195,255," + (0.28 * fa).toFixed(3) + ")");
        fg.addColorStop(1, "rgba(80,160,255,0)");
        ctx.fillStyle = fg;
        ctx.beginPath();
        ctx.arc(fl.x + px * 3, fl.y + py * 2, fl.r * 2.4, 0, TAU);
        ctx.fill();
      }

      // wind streams drifting through the scene
      drawStreams(t, reduce ? 0 : dtSec);

      // orbit (back half) + satellite behind the globe
      ctx.globalCompositeOperation = "lighter";
      strokeOrbit(ex, ey, Re, false);
      drawSatellite(ex, ey, Re, t, false);

      // atmosphere halo
      var glow = ctx.createRadialGradient(ex, ey, Re * 0.86, ex, ey, Re * 1.6);
      glow.addColorStop(0, "rgba(60,155,255,0)");
      glow.addColorStop(0.1, "rgba(72,168,255,0.32)");
      glow.addColorStop(0.18, "rgba(60,150,255,0.42)");
      glow.addColorStop(0.34, "rgba(36,104,210,0.15)");
      glow.addColorStop(0.68, "rgba(18,60,140,0.04)");
      glow.addColorStop(1, "rgba(8,24,70,0)");
      ctx.fillStyle = glow;
      ctx.beginPath();
      ctx.arc(ex, ey, Re * 1.6, 0, TAU);
      ctx.fill();

      // the globe itself
      ctx.globalCompositeOperation = "source-over";
      if (tex && earthBuf && earthCache) {
        ctx.drawImage(earthBuf, ex - Re, ey - Re, Re * 2, Re * 2);
      } else {
        drawPlaceholder(ex, ey, Re);
      }

      // orbit (front half) + satellite over the globe
      ctx.globalCompositeOperation = "lighter";
      strokeOrbit(ex, ey, Re, true);
      drawSatellite(ex, ey, Re, t, true);

      // gentle sun bloom over the lit side
      var bx = ex - Re * 0.62, by = ey - Re * 0.58;
      var bloom = ctx.createRadialGradient(bx, by, 0, bx, by, Re * 0.95);
      bloom.addColorStop(0, "rgba(120,198,255,0.12)");
      bloom.addColorStop(0.5, "rgba(80,160,255,0.035)");
      bloom.addColorStop(1, "rgba(60,140,255,0)");
      ctx.fillStyle = bloom;
      ctx.beginPath();
      ctx.arc(bx, by, Re * 0.95, 0, TAU);
      ctx.fill();

      ctx.globalCompositeOperation = "source-over";
    }

    function build() {
      var rect = hero.getBoundingClientRect();
      W = Math.max(1, Math.round(rect.width));
      H = Math.max(1, Math.round(rect.height));
      DPR = Math.min(window.devicePixelRatio || 1, 1.5);
      canvas.width = Math.round(W * DPR);
      canvas.height = Math.round(H * DPR);
      ctx.setTransform(DPR, 0, 0, DPR, 0, 0);

      var slot = earthSlot ? earthSlot.getBoundingClientRect() : null;
      if (slot && slot.width > 10 && slot.height > 10) {
        cx = slot.left - rect.left + slot.width / 2;
        cy = slot.top - rect.top + slot.height / 2;
        R = Math.min(slot.width, slot.height) * 0.452;
      } else {
        cx = W * 0.74;
        cy = H * 0.5;
        R = Math.min(W * 0.2, H * 0.3);
      }

      var rnd = mulberry(20261227);

      var nStars = Math.round(Math.min(170, Math.max(64, W / 9)));
      stars = [];
      for (var i = 0; i < nStars; i++) {
        stars.push({
          x: rnd() * W,
          y: rnd() * H * 0.96,
          s: 0.45 + Math.pow(rnd(), 3) * 1.5,
          a: 0.14 + rnd() * 0.5,
          ph: rnd() * TAU,
          sp: 0.35 + rnd() * 1.3,
          d: 1.5 + rnd() * 6,
          c: rnd()
        });
      }

      flares = [];
      var nFl = W < 700 ? 2 : 4;
      for (var f = 0; f < nFl; f++) {
        flares.push({ x: rnd() * W, y: rnd() * H * 0.68, r: 5 + rnd() * 5, ph: rnd() * TAU });
      }

      var nStreams = W < 760 ? 10 : 20;
      streams = [];
      for (var j = 0; j < nStreams; j++) {
        streams.push({
          x: rnd() * (W + 500) - 350,
          y: H * (0.1 + rnd() * 0.82),
          len: (110 + rnd() * 250) * Math.max(0.62, Math.min(1, W / 1440)),
          speed: 14 + rnd() * 30,
          amp: 3 + rnd() * 12,
          wf: TAU / (240 + rnd() * 360),
          ph: rnd() * TAU,
          lw: 0.7 + rnd() * 0.9,
          a: 0.08 + rnd() * 0.16
        });
      }

      earthCache = null;
      earthDirty = true;
      prepareEarth();
      renderEarth();
    }

    function paintStatic() {
      intro = 1;
      renderEarth();
      draw(window.performance ? window.performance.now() : Date.now(), 0);
    }

    function frame(now) {
      if (!running) return;
      var dt = last ? Math.min(50, now - last) : 16.7;
      last = now;
      if (!reduceMotion.matches) {
        rot += dt * 0.000094; // ~67 s per rotation
        intro = Math.min(1, intro + dt / 2300);
      }
      frameNo++;
      if (tex && earthCache && (frameNo % 2 === 0 || earthDirty)) {
        earthDirty = false;
        renderEarth();
      }
      draw(now, dt / 1000);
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
    prepareTextures();
    if (reduceMotion.matches) {
      paintStatic();
    } else {
      intro = 0;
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
        if (reduceMotion.matches) {
          paintStatic();
        } else {
          earthDirty = true;
          if (!running) draw(window.performance ? window.performance.now() : Date.now(), 0);
          start();
        }
      }, 140);
    });

    onReduceChange(function () {
      stop();
      if (reduceMotion.matches) {
        paintStatic();
      } else {
        intro = 0;
        build();
        start();
      }
    });
  }
  initHeroCanvas();

  /* ============================================================
     Ambient wind sound — fully synthesized with the Web Audio API.
     Browsers block audio until a gesture: it fades in on the first
     click / tap / key press (never on the toggle itself) and can be
     muted at any time with the Wind pill in the hero.
     ============================================================ */
  function initWindSound() {
    var btn = document.getElementById("windToggle");
    var stateEl = document.getElementById("windState");
    var hero = document.getElementById("top");
    var AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!btn || !AudioCtx) {
      if (btn) btn.hidden = true;
      return;
    }

    var ctx = null, master = null;
    var wantOn = false; // user intent (turned on by the toggle or auto-started on first gesture)
    var started = false;
    var heroVisible = true;
    var gestureSeen = false;

    function build() {
      ctx = new AudioCtx();
      master = ctx.createGain();
      master.gain.value = 0;
      master.connect(ctx.destination);

      var sr = ctx.sampleRate;
      var len = Math.floor(sr * 6);
      var i;

      // brown-ish noise: deep, rolling body
      var brown = ctx.createBuffer(1, len, sr);
      var bd = brown.getChannelData(0);
      var lastN = 0;
      for (i = 0; i < len; i++) {
        var w = Math.random() * 2 - 1;
        lastN = (lastN + 0.022 * w) / 1.022;
        bd[i] = lastN * 3.2;
      }
      // white noise: airy top layers
      var white = ctx.createBuffer(1, len, sr);
      var wd = white.getChannelData(0);
      for (i = 0; i < len; i++) wd[i] = Math.random() * 2 - 1;

      function noiseSource(buf) {
        var s = ctx.createBufferSource();
        s.buffer = buf;
        s.loop = true;
        s.start(0);
        return s;
      }
      function lfo(freq, depth, target) {
        var o = ctx.createOscillator();
        o.type = "sine";
        o.frequency.value = freq;
        var g = ctx.createGain();
        g.gain.value = depth;
        o.connect(g);
        g.connect(target);
        o.start(0);
      }
      function layer(buf, type, freq, q, gain) {
        var s = noiseSource(buf);
        var f = ctx.createBiquadFilter();
        f.type = type;
        f.frequency.value = freq;
        f.Q.value = q;
        var g = ctx.createGain();
        g.gain.value = gain;
        s.connect(f);
        f.connect(g);
        g.connect(master);
        return { f: f, g: g };
      }

      // 1) low rumble, slowly breathing
      var low = layer(brown, "lowpass", 300, 0.8, 0.5);
      lfo(0.07, 110, low.f.frequency);
      lfo(0.09, 0.13, low.g.gain);

      // 2) mid gust body
      var mid = layer(brown, "bandpass", 470, 1.5, 0.42);
      lfo(0.11, 135, mid.f.frequency);
      lfo(0.13, 0.15, mid.g.gain);

      // 3) soft whistling gust
      var air = layer(white, "bandpass", 1150, 2.2, 0.085);
      lfo(0.16, 330, air.f.frequency);
      lfo(0.19, 0.028, air.g.gain);

      // 4) faint high air
      var hiss = layer(white, "highpass", 3200, 0.6, 0.017);
      lfo(0.23, 900, hiss.f.frequency);
    }

    function applyGain() {
      var playable = !!(ctx && ctx.state === "running");
      var on = !!(wantOn && started && heroVisible && playable);
      if (ctx && master) master.gain.setTargetAtTime(on ? 0.5 : 0, ctx.currentTime, 0.45);
      btn.classList.toggle("is-on", on);
      btn.setAttribute("aria-pressed", on ? "true" : "false");
      if (stateEl) stateEl.textContent = on ? "On" : "Off";
    }

    function startAudio() {
      if (!ctx) build();
      started = true;
      wantOn = true;
      try {
        var p = ctx.resume ? ctx.resume() : null;
        if (p && typeof p.then === "function") {
          p.then(applyGain).catch(function () {});
        }
      } catch (e) {
        /* Audio unavailable — the button simply stays Off. */
      }
      applyGain();
    }

    btn.addEventListener("click", function () {
      if (wantOn) {
        wantOn = false;
        applyGain();
      } else {
        startAudio();
      }
    });

    function firstGesture(e) {
      if (gestureSeen) return;
      if (e && e.target && e.target.closest && e.target.closest("#windToggle")) return;
      gestureSeen = true;
      startAudio();
    }
    ["pointerdown", "touchstart", "keydown"].forEach(function (evt) {
      window.addEventListener(evt, firstGesture, { passive: true, capture: true });
    });

    if (hero && "IntersectionObserver" in window) {
      new IntersectionObserver(
        function (entries) {
          heroVisible = entries[0].isIntersecting;
          applyGain();
        },
        { threshold: 0.05 }
      ).observe(hero);
    }
    document.addEventListener("visibilitychange", function () {
      applyGain();
    });
  }
  initWindSound();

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
    var heroRect = heroTop.getBoundingClientRect();
    var naturalTop = heroInner.getBoundingClientRect().top - heroRect.top + liftedBy;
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
