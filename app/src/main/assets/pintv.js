/* PinTV — script injected into pinterest.com.
 * Kotlin prepends:  window.__PINTV_CSS = "...";
 * Exposes window.PinTV with: move(dir), activate(), ensure(), setDark(on), scroll(dy, smooth)
 * Talks back to the app through window.PinTVBridge.openPin(pageUrl, imageUrl, fallbackUrl, title)
 */
(function () {
  if (window.PinTV && window.PinTV.__v === 1) { window.PinTV.ensureStyle(); return; }

  var cur = null;
  var STYLE_ID = 'pintv-style';
  var HEADER = 90; // Pinterest's fixed top bar

  function ensureStyle() {
    if (document.getElementById(STYLE_ID)) return;
    var target = document.head || document.documentElement;
    if (!target) return;
    var s = document.createElement('style');
    s.id = STYLE_ID;
    s.textContent = window.__PINTV_CSS || '';
    target.appendChild(s);
  }

  function isPinLink(a) {
    if (!a || a.tagName !== 'A') return false;
    var h = a.getAttribute('href') || '';
    if (!/\/pin\/[^\/?#]+/.test(h) || /\/pin\/create|pin-builder|\/edit/.test(h)) return false;
    return !!a.querySelector('img');
  }

  function pins() {
    var out = [], seen = {};
    var list = document.querySelectorAll('a[href*="/pin/"]');
    for (var i = 0; i < list.length; i++) {
      var a = list[i];
      if (!isPinLink(a)) continue;
      var r = a.getBoundingClientRect();
      if (r.width < 60 || r.height < 60) continue;
      var key = Math.round(r.left) + ',' + Math.round(r.top + window.scrollY);
      if (seen[key]) continue;
      seen[key] = 1;
      out.push({ el: a, r: r });
    }
    return out;
  }

  function valid() {
    return cur && document.documentElement.contains(cur) && cur.getBoundingClientRect().width > 0;
  }

  function setCur(el) {
    if (cur && cur !== el) cur.classList.remove('pintv-focus');
    cur = el;
    if (!el) return;
    el.classList.add('pintv-focus');
    var r = el.getBoundingClientRect(), vh = window.innerHeight;
    if (r.top < HEADER || r.bottom > vh - 20) {
      window.scrollBy({ top: (r.top + r.height / 2) - (vh + HEADER) / 2, behavior: 'smooth' });
    }
  }

  function firstVisible(ps) {
    var vh = window.innerHeight, best = null, bs = Infinity;
    ps.forEach(function (p) {
      if (p.r.bottom < HEADER || p.r.top > vh) return;
      var s = Math.max(p.r.top, 0) * 3 + p.r.left;
      if (s < bs) { bs = s; best = p; }
    });
    return best || ps[0];
  }

  function ensure() {
    ensureStyle();
    var ps = pins();
    if (!ps.length) return 'none';
    if (!valid()) setCur(firstVisible(ps).el);
    return 'ok';
  }

  function move(dir) {
    ensureStyle();
    var ps = pins();
    if (!ps.length) { cur = null; return 'none'; }
    if (!valid()) { setCur(firstVisible(ps).el); return 'ok'; }

    var c = cur.getBoundingClientRect();
    var cx = c.left + c.width / 2, cy = c.top + c.height / 2;
    var best = null, bs = Infinity;

    ps.forEach(function (p) {
      if (p.el === cur) return;
      var r = p.r, x = r.left + r.width / 2, y = r.top + r.height / 2, d;
      if (dir === 'left')       { if (x >= cx - 10) return; d = (cx - x) + Math.abs(y - cy) * 1.5; }
      else if (dir === 'right') { if (x <= cx + 10) return; d = (x - cx) + Math.abs(y - cy) * 1.5; }
      else if (dir === 'up')    { if (y >= cy - 10) return; d = (cy - y) + Math.abs(x - cx) * 3; }
      else                      { if (y <= cy + 10) return; d = (y - cy) + Math.abs(x - cx) * 3; }
      if (d < bs) { bs = d; best = p; }
    });

    if (!best) {
      if (dir === 'left') return 'edge';
      if (dir === 'down') { window.scrollBy({ top: window.innerHeight * 0.6, behavior: 'smooth' }); return 'scrolled'; }
      if (dir === 'up')   { window.scrollBy({ top: -window.innerHeight * 0.6, behavior: 'smooth' }); return 'scrolled'; }
      return 'end';
    }
    setCur(best.el);
    return 'ok';
  }

  function bestSrc(img) {
    var src = img.currentSrc || img.src || '';
    var ss = img.getAttribute('srcset');
    if (ss) {
      var parts = ss.split(',').map(function (s) { return s.trim().split(/\s+/)[0]; }).filter(Boolean);
      if (parts.length) src = parts[parts.length - 1];
    }
    return src;
  }

  function openPin(a) {
    var img = a.querySelector('img');
    if (!img) return;
    var src = bestSrc(img);
    // i.pinimg.com/236x/ab/cd/... -> i.pinimg.com/originals/ab/cd/...
    var orig = src.replace(/\/\d+x(\d+)?\//, '/originals/');
    var href = a.href.split('?')[0];
    var title = img.getAttribute('alt') || a.getAttribute('aria-label') || '';
    try { window.PinTVBridge.openPin(href, orig, src, title); } catch (e) { }
  }

  function activate() {
    if (!valid()) return 'none';
    openPin(cur);
    return 'ok';
  }

  function setDark(on) {
    document.documentElement.classList.toggle('pintv-dark', !!on);
    try { localStorage.setItem('pintvDark', on ? '1' : '0'); } catch (e) { }
  }

  function scroll(dy, smooth) {
    window.scrollBy({ top: dy, behavior: smooth ? 'smooth' : 'auto' });
  }

  // Clicking a pin (cursor mode or OK) opens the native PinTV pin screen instead of Pinterest's page.
  document.addEventListener('click', function (e) {
    var a = e.target && e.target.closest ? e.target.closest('a[href*="/pin/"]') : null;
    if (!isPinLink(a)) return;
    e.preventDefault();
    e.stopPropagation();
    if (e.stopImmediatePropagation) e.stopImmediatePropagation();
    setCur(a);
    openPin(a);
  }, true);

  try { if (localStorage.getItem('pintvDark') === '1') document.documentElement.classList.add('pintv-dark'); } catch (e) { }
  ensureStyle();
  document.addEventListener('DOMContentLoaded', ensureStyle);

  window.PinTV = {
    __v: 1, move: move, activate: activate, ensure: ensure,
    setDark: setDark, scroll: scroll, ensureStyle: ensureStyle
  };
})();
