(() => {
  const one = (s) => document.querySelector(s);
  const all = (s) => [...document.querySelectorAll(s)];
  const html = document.documentElement;

  /* Matrix canvas refs hoisted before applyTheme() to avoid TDZ errors */
  const matrix = one('#matrix');
  const ctx = matrix ? matrix.getContext('2d') : null;
  let width = 0;
  let height = 0;
  let pitch = 44;
  let cells = [];
  let tilePath = null;
  let pointer = null;
  let elapsed = 0;

  /* ---------------- Theme Switcher (Dark -> AMOLED -> Light) ---------------- */
  const themes = ['dark', 'amoled', 'light'];
  const themeBtn = one('#theme-btn');
  const themeIcon = one('#theme-icon use');
  const metaTheme = one('meta[name="theme-color"]');
  const savedTheme = localStorage.getItem('ochord_web_theme');
  let themeIdx = Math.max(0, themes.indexOf(savedTheme || 'dark'));

  function applyTheme() {
    const mode = themes[themeIdx];
    html.setAttribute('data-theme', mode);
    localStorage.setItem('ochord_web_theme', mode);
    const label = mode === 'amoled' ? 'AMOLED' : mode === 'light' ? 'Light' : 'Dark';
    themeBtn.title = `Theme: ${label}`;
    themeBtn.setAttribute('aria-label', `Current theme ${label}. Click to switch.`);
    themeIcon.setAttribute('href', mode === 'light' ? '#ico-sun' : '#ico-moon');
    if (metaTheme) metaTheme.setAttribute('content', mode === 'light' ? '#f6f7fa' : mode === 'amoled' ? '#000000' : '#070709');
    if (cells.length) drawMatrix();
  }
  applyTheme();
  themeBtn.addEventListener('click', () => {
    themeIdx = (themeIdx + 1) % themes.length;
    applyTheme();
  });

  /* ---------------- Live Dynamic Color Accent Picker ---------------- */
  function setAccent(name) {
    html.setAttribute('data-accent', name);
    all('[data-accent-pick]').forEach((b) => b.classList.toggle('active', b.dataset.accentPick === name));
    drawMatrix();
  }
  all('[data-accent-pick]').forEach((btn) => {
    btn.addEventListener('click', () => setAccent(btn.dataset.accentPick));
  });

  /* ---------------- Mobile Nav ---------------- */
  const navToggle = one('.nav-toggle');
  const mainNav = one('#main-nav');
  function setMenu(open) {
    navToggle.setAttribute('aria-expanded', String(open));
    mainNav.classList.toggle('open', open);
  }
  navToggle.addEventListener('click', () => setMenu(navToggle.getAttribute('aria-expanded') !== 'true'));
  document.addEventListener('click', (e) => {
    if (!navToggle.contains(e.target) && !mainNav.contains(e.target)) setMenu(false);
  });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && mainNav.classList.contains('open')) {
      setMenu(false);
      navToggle.focus();
    }
  });

  /* ---------------- Real Mockup + Interactive Phone Carousel ---------------- */
  const slides = all('#front-slot .slide');
  const rearSlot = one('#rear-slot');
  const counterEl = one('#slide-counter');
  const titleEl = one('#slide-title');
  const captionEl = one('#slide-caption');
  let slideIdx = 0;

  function syncRear() {
    const nextSlide = slides[(slideIdx + 1) % slides.length];
    const clone = nextSlide.cloneNode(true);
    clone.hidden = false;
    clone.querySelectorAll('[id]').forEach((el) => el.removeAttribute('id'));
    rearSlot.replaceChildren(clone);
  }

  function showSlide(nextIdx) {
    slideIdx = ((nextIdx % slides.length) + slides.length) % slides.length;
    slides.forEach((s, i) => { s.hidden = i !== slideIdx; });
    const stageEl = one('#carousel-stage');
    if (stageEl) stageEl.classList.toggle('is-wide-active', slides[slideIdx].classList.contains('is-wide-hero'));
    counterEl.textContent = `${String(slideIdx + 1).padStart(2, '0')} / ${String(slides.length).padStart(2, '0')}`;
    titleEl.textContent = slides[slideIdx].dataset.name || '';
    if (captionEl) captionEl.textContent = slides[slideIdx].dataset.caption || '';
    syncRear();
    if (!matchMedia('(prefers-reduced-motion: reduce)').matches) {
      one('#front-slot').animate(
        [{ opacity: 0.65, transform: 'scale(0.97)' }, { opacity: 1, transform: 'scale(1)' }],
        { duration: 240, easing: 'cubic-bezier(.22,1,.36,1)' },
      );
    }
  }
  const initStage = one('#carousel-stage');
  if (initStage && slides[0]?.classList.contains('is-wide-hero')) initStage.classList.add('is-wide-active');
  syncRear();
  one('.next').addEventListener('click', () => showSlide(slideIdx + 1));
  one('.prev').addEventListener('click', () => showSlide(slideIdx - 1));
  one('.showcase').addEventListener('keydown', (e) => {
    if (e.key === 'ArrowRight') { e.preventDefault(); showSlide(slideIdx + 1); }
    if (e.key === 'ArrowLeft') { e.preventDefault(); showSlide(slideIdx - 1); }
  });
  let touchStart = null;
  one('#carousel-stage').addEventListener('touchstart', (e) => { touchStart = e.touches[0]; }, { passive: true });
  one('#carousel-stage').addEventListener('touchend', (e) => {
    if (!touchStart) return;
    const t = e.changedTouches[0];
    const dx = t.clientX - touchStart.clientX;
    if (Math.abs(dx) > Math.max(42, Math.abs(t.clientY - touchStart.clientY))) showSlide(slideIdx + (dx < 0 ? 1 : -1));
    touchStart = null;
  });

  // Trio showcase cards jump straight to the matching hero mockup & smooth-scroll up
  all('[data-jump-slide]').forEach((btn) => {
    btn.addEventListener('click', () => {
      showSlide(Number(btn.dataset.jumpSlide));
      one('#top').scrollIntoView({ behavior: 'smooth' });
    });
  });

  /* ---------------- Interactive Slide Demos ---------------- */
  const diceBtn = one('#demo-dice-btn');
  const diceStatus = one('#demo-dice-status');
  if (diceBtn) {
    const tiles = all('#demo-dial .m-dial-tile:not(.m-dice-tile)');
    let rolling = false;
    diceBtn.addEventListener('click', () => {
      if (rolling) return;
      rolling = true;
      diceStatus.textContent = 'Rolling Feeling Lucky…';
      let step = 0;
      const total = 10 + Math.floor(Math.random() * 6);
      const tick = () => {
        tiles.forEach((t) => t.classList.remove('lit'));
        const pick = tiles[step % tiles.length];
        pick.classList.add('lit');
        step++;
        if (step < total) {
          setTimeout(tick, 60 + step * 16);
        } else {
          diceStatus.textContent = `Playing "${pick.textContent.trim()}"`;
          rolling = false;
        }
      };
      tick();
    });
  }

  const saveBtn = one('#demo-save-btn');
  const saveIco = one('#demo-save-ico use');
  const saveToast = one('#demo-save-toast');
  if (saveBtn && saveIco) {
    let saved = false;
    let toastTimer = null;
    saveBtn.addEventListener('click', () => {
      saved = !saved;
      saveBtn.classList.toggle('saved', saved);
      saveIco.setAttribute('href', saved ? '#ico-down' : '#ico-plus');
      saveToast.textContent = saved ? 'Added to Library' : 'Removed from Library';
      saveToast.hidden = false;
      clearTimeout(toastTimer);
      toastTimer = setTimeout(() => { saveToast.hidden = true; }, 1600);
    });
  }

  /* ---------------- 21 Bundled OCHORD App Icons Gallery ---------------- */
  const ICONS = [
    { file: 'ic_icon_preview_red_white.png',           name: 'Default',         group: 'OCHORD Default',      accent: 'red' },
    { file: 'ic_icon_preview_liquid_glass_silver.png', name: 'Liquid Silver',   group: 'Liquid Glass Series', accent: 'blue' },
    { file: 'ic_icon_preview_liquid_glass_obsidian.png', name: 'Liquid Obsidian', group: 'Liquid Glass Series', accent: 'violet' },
    { file: 'ic_icon_preview_liquid_glass_frost.png',  name: 'Liquid Frost',    group: 'Liquid Glass Series', accent: 'blue' },
    { file: 'ic_icon_preview_liquid_glass_ruby.png',   name: 'Liquid Ruby',     group: 'Liquid Glass Series', accent: 'red' },
    { file: 'ic_icon_preview_ochord_black.png',        name: 'Black',           group: 'Color Collection',    accent: 'blue' },
    { file: 'ic_icon_preview_ochord_red.png',          name: 'Red',             group: 'Color Collection',    accent: 'red' },
    { file: 'ic_icon_preview_ochord_yellow.png',       name: 'Yellow',          group: 'Color Collection',    accent: 'gold' },
    { file: 'ic_icon_preview_ochord_blue.png',         name: 'Blue',            group: 'Color Collection',    accent: 'blue' },
    { file: 'ic_icon_preview_ochord_orange.png',       name: 'Orange',          group: 'Color Collection',    accent: 'gold' },
    { file: 'ic_icon_preview_ochord_green.png',        name: 'Green',           group: 'Color Collection',    accent: 'emerald' },
    { file: 'ic_icon_preview_ochord_pink.png',         name: 'Pink',            group: 'Color Collection',    accent: 'red' },
    { file: 'ic_icon_preview_ochord_purple.png',       name: 'Purple',          group: 'Color Collection',    accent: 'violet' },
    { file: 'ic_icon_preview_ochord_neon_cyan.png',    name: 'Neon Cyan',       group: 'Neon Series',         accent: 'blue' },
    { file: 'ic_icon_preview_ochord_neon_pink.png',    name: 'Neon Pink',       group: 'Neon Series',         accent: 'red' },
    { file: 'ic_icon_preview_ochord_neon_purple.png',  name: 'Neon Purple',     group: 'Neon Series',         accent: 'violet' },
    { file: 'ic_icon_preview_ochord_neon_lime.png',    name: 'Neon Lime',       group: 'Neon Series',         accent: 'emerald' },
    { file: 'ic_icon_preview_apple_glass_prism.png',   name: 'Glass Prism',     group: 'Apple Music–style',   accent: 'blue' },
    { file: 'ic_icon_preview_apple_white_black.png',   name: 'Pure White',      group: 'Apple Music–style',   accent: 'blue' },
    { file: 'ic_icon_preview_apple_dark_pink.png',     name: 'Dark Pink',       group: 'Apple Music–style',   accent: 'red' },
    { file: 'ic_icon_preview_apple_red_glass.png',     name: 'Red Glass',       group: 'Apple Music–style',   accent: 'red' },
  ];

  const iconGrid = one('#icon-grid');
  const selImg = one('#selected-icon-img');
  const selName = one('#selected-icon-name');
  const selGroup = one('#selected-icon-group');
  ICONS.forEach((icon, i) => {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'icon-item' + (i === 1 ? ' active' : '');
    btn.setAttribute('role', 'option');
    btn.setAttribute('aria-selected', String(i === 1));
    btn.innerHTML = `<img src="assets/icons/${icon.file}" alt="${icon.name} icon" loading="lazy"><span>${icon.name}</span>`;
    btn.addEventListener('click', () => {
      all('.icon-item').forEach((el) => {
        el.classList.remove('active');
        el.setAttribute('aria-selected', 'false');
      });
      btn.classList.add('active');
      btn.setAttribute('aria-selected', 'true');
      selImg.src = `assets/icons/${icon.file}`;
      selImg.alt = `${icon.name} icon preview`;
      selName.textContent = icon.name;
      selGroup.textContent = icon.group;
      setAccent(icon.accent);
    });
    iconGrid.appendChild(btn);
  });

  /* ---------------- GitHub Releases Download Dialog ---------------- */
  const dialog = one('#download-dialog');
  const buildsList = one('#builds-list');
  const sourceTag = one('#release-source');
  const repo = 'https://github.com/moaajib/OCHORD';
  const buildSpecs = [
    { key: 'arm64-v8a',   name: 'ARM64',      hint: 'Most modern phones & tablets', recommended: true },
    { key: 'universal',   name: 'Universal',  hint: 'Works on all Android devices (larger)', recommended: false },
    { key: 'armeabi-v7a', name: 'ARM 32-bit', hint: 'Older 32-bit Android phones', recommended: false },
    { key: 'x86_64',      name: 'x86-64',     hint: 'Emulators & Intel/AMD tablets', recommended: false },
  ];

  function fmtSize(bytes) {
    return typeof bytes === 'number' && bytes > 0 ? ` · ${(bytes / (1024 * 1024)).toFixed(1)} MB` : '';
  }

  function renderBuilds(version, assets, sourceLabel) {
    const rows = buildSpecs.map((spec) => {
      const hit = Array.isArray(assets)
        ? assets.find((a) => a.name.toLowerCase().includes(spec.key))
        : null;
      const a = document.createElement('a');
      a.href = hit ? hit.downloadUrl : `${repo}/releases/latest`;
      a.target = '_blank';
      a.rel = 'noopener';
      const badge = spec.recommended ? ' <span class="rec">Recommended</span>' : '';
      const sizeText = hit ? fmtSize(hit.sizeBytes) : '';
      a.innerHTML = `<span><strong>${spec.name}${badge}</strong><small>${spec.hint}${sizeText}</small></span><svg><use href="#ico-down"/></svg>`;
      return a;
    });
    buildsList.replaceChildren(...rows);
    all('[data-version]').forEach((el) => { el.textContent = version; });
    if (sourceTag) sourceTag.textContent = sourceLabel || '';
  }

  renderBuilds('v1.1', [], '');
  fetch('https://api.github.com/repos/moaajib/OCHORD/releases/latest', {
    headers: { Accept: 'application/vnd.github+json' },
  })
    .then((r) => (r.ok ? r.json() : null))
    .then((data) => {
      if (!data || !data.tag_name) return;
      const assets = Array.isArray(data.assets)
        ? data.assets.map((a) => ({
            name: a.name || '',
            downloadUrl: a.browser_download_url || `${repo}/releases/latest`,
            sizeBytes: a.size || 0,
          }))
        : [];
      renderBuilds(data.tag_name, assets, 'Live via GitHub');
    })
    .catch(() => {});

  all('[data-download]').forEach((link) => {
    link.addEventListener('click', (e) => {
      if (!dialog.showModal || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return;
      e.preventDefault();
      dialog.showModal();
    });
  });
  dialog.addEventListener('click', (e) => {
    const r = dialog.getBoundingClientRect();
    if (e.target === dialog && (e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom)) {
      dialog.close();
    }
  });

  /* ---------------- Dial-inspired Cursor-Reactive Grid Canvas ---------------- */
  const atmo = one('.atmosphere');
  const motionBtn = one('#motion-btn');
  const reduce = matchMedia('(prefers-reduced-motion: reduce)');
  let paused = reduce.matches;
  let raf = 0;
  let lastTime = 0;

  function clearPointer() { pointer = null; }
  document.addEventListener('pointermove', (e) => {
    if (e.pointerType === 'touch' || dialog.open) return clearPointer();
    pointer = { x: e.clientX, y: e.clientY };
  }, { passive: true });
  document.documentElement.addEventListener('pointerleave', clearPointer);
  window.addEventListener('blur', clearPointer);

  function layoutMatrix() {
    width = window.innerWidth;
    height = window.innerHeight;
    const dpr = Math.min(1.5, window.devicePixelRatio || 1);
    matrix.width = Math.round(width * dpr);
    matrix.height = Math.round(height * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    pitch = Math.max(30, Math.min(54, Math.round(width / 30)));
    const size = Math.round(pitch * 0.78);
    tilePath = new Path2D();
    tilePath.roundRect(-size / 2, -size / 2, size, size, size * 0.22);
    cells = [];
    for (let y = 0; y <= height + pitch; y += pitch) {
      for (let x = Math.round((width % pitch) / 2); x <= width + pitch; x += pitch) {
        const rx = x / width;
        const ry = y / height;
        const edge = 0.08 + 0.92 * Math.min(1, Math.pow(Math.abs(rx - 0.5) * 1.9, 2.2) + Math.pow(Math.abs(ry - 0.42) * 1.5, 2.4));
        cells.push({
          x, y,
          light: 0,
          base: edge * (0.06 + 0.22 * Math.random() ** 2),
          offset: Math.random() * 6.28,
          speed: 0.35 + Math.random() * 0.55,
          glow: Math.random() < 0.22,
        });
      }
    }
    drawMatrix();
  }

  function drawMatrix() {
    if (!ctx || !tilePath) return;
    ctx.clearRect(0, 0, width, height);
    const accent = getComputedStyle(html).getPropertyValue('--accent').trim() || '#fa2d48';
    const isLight = html.getAttribute('data-theme') === 'light';
    const time = elapsed / 1000;
    const px = pointer ? pointer.x : -9999;
    const py = pointer ? pointer.y : -9999;
    const scale = isLight ? 0.45 : 0.85;
    ctx.fillStyle = accent;

    for (const c of cells) {
      const pulse = (0.5 + 0.5 * Math.cos(time * c.speed + c.offset)) ** 4;
      const d2 = ((c.x - px) ** 2 + (c.y - py) ** 2) / (pitch * pitch);
      const hover = 0.14 * Math.max(0, 1 - d2 / 3.2) ** 2;
      c.light += (hover - c.light) * (hover > c.light ? 0.55 : 0.2);
      const alpha = c.base * scale * (0.16 + pulse * (c.glow ? 0.72 : 0.22)) + c.light;
      if (alpha < 0.01) continue;
      ctx.save();
      ctx.translate(c.x, c.y);
      ctx.globalAlpha = Math.min(0.42, alpha);
      ctx.fill(tilePath);
      ctx.restore();
    }
    ctx.globalAlpha = 1;
  }

  function tick(now) {
    if (!lastTime) lastTime = now;
    if (now - lastTime >= 55) {
      elapsed += Math.min(140, now - lastTime);
      lastTime = now;
      drawMatrix();
    }
    raf = requestAnimationFrame(tick);
  }

  function syncMotion() {
    cancelAnimationFrame(raf);
    const running = !paused && !document.hidden;
    atmo.classList.toggle('paused', !running);
    motionBtn.title = paused ? 'Play background animation' : 'Pause background animation';
    motionBtn.setAttribute('aria-label', motionBtn.title);
    motionBtn.querySelector('path').setAttribute('d', paused ? 'M7 5l11 7-11 7Z' : 'M9 5v14M15 5v14');
    if (running) {
      lastTime = 0;
      raf = requestAnimationFrame(tick);
    } else {
      clearPointer();
      cells.forEach((c) => { c.light = 0; });
      drawMatrix();
    }
  }
  motionBtn.addEventListener('click', () => { paused = !paused; syncMotion(); });
  reduce.addEventListener('change', () => { paused = reduce.matches; syncMotion(); });
  window.addEventListener('resize', layoutMatrix, { passive: true });
  document.addEventListener('visibilitychange', syncMotion);
  layoutMatrix();
  syncMotion();
})();
