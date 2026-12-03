// ==================== LENIS SMOOTH SCROLL ====================
if (typeof Lenis !== 'undefined') {
  const lenis = new Lenis({ duration: 1.15, smoothWheel: true });
  function raf(time) { lenis.raf(time); requestAnimationFrame(raf); }
  requestAnimationFrame(raf);
}

// ==================== 1. PIXEL GIGSHUB -> 3D CONCERT STAGE -> ZOOM-IN -> 2D FEEL THE CROWD ====================
const canvas = document.getElementById('crowd-canvas');
const ctx = canvas.getContext('2d');
let cw = 0, ch = 0, mouseX = 0.5, mouseY = 0.45, targetMouseX = 0.5, targetMouseY = 0.45;
let scrollP = 0; // 0..1 across hero-dive

const PALETTE = ['#f5f3ee', '#5487f5', '#ea4c9b', '#59bf83', '#ffb547'];
let stageParticles = [];
const crowd = [];
const sparks = [];

const PIXEL_FONT = {
  G: ['01110','10001','10000','10111','10001','10001','01110'],
  I: ['11111','00100','00100','00100','00100','00100','11111'],
  S: ['01111','10000','10000','01110','00001','00001','11110'],
  H: ['10001','10001','10001','11111','10001','10001','10001'],
  U: ['10001','10001','10001','10001','10001','10001','01110'],
  B: ['11110','10001','10001','11110','10001','10001','11110']
};

function initParticlesAndCrowd() {
  stageParticles = [];

  // 1) Sample crisp 2D positions for "GIGSHUB" (centered in 3D plane z = 0)
  const word = 'GIGSHUB';
  const cell = Math.max(7, Math.min(12, Math.floor(cw / 64)));
  const step = cell + 3;
  const charW = 5 * step + step * 1.3;
  const totalW = word.length * charW - step * 1.3;
  const textPts = [];

  for (let c = 0; c < word.length; c++) {
    const glyph = PIXEL_FONT[word[c]];
    for (let r = 0; r < glyph.length; r++) {
      for (let col = 0; col < glyph[r].length; col++) {
        if (glyph[r][col] === '1') {
          textPts.push({
            x: (c * charW + col * step) - totalW / 2,
            y: (r * step) - (7 * step) / 2 - 10,
            z: 0,
            color: r >= 5 ? PALETTE[1 + ((c + col) % 4)] : (Math.random() > 0.82 ? '#5487f5' : '#f5f3ee')
          });
        }
      }
    }
  }

  // 2) Build rich 3D Concert Stage + Tiered Curved Audience Amphitheater (~360 voxel targets in 3D x,y,z)
  const stageTargets = [];

  // Main Stage Platform & Overhead Rig (back-center, z = -220..-140)
  for (let gx = -180; gx <= 180; gx += 24) {
    // Stage front edge (bright cream/blue)
    stageTargets.push({ x: gx, y: 20, z: -155, color: '#f5f3ee', role: 'stage' });
    // Overhead truss bar
    stageTargets.push({ x: gx, y: -115, z: -185, color: gx % 48 === 0 ? '#5487f5' : '#3a3a3a', role: 'rig' });
  }
  // Left & Right 3D Stage Pillars
  for (let py = -105; py <= 20; py += 22) {
    stageTargets.push({ x: -180, y: py, z: -175, color: '#ea4c9b', role: 'rig' });
    stageTargets.push({ x: 180, y: py, z: -175, color: '#59bf83', role: 'rig' });
  }

  // 8 Curved 3D Concert Audience Tiers (VIP Front Pit -> Festival Fan -> Elevated Tribune)
  const tiers = [
    { r: 175, count: 22, y: 45,  color: '#5487f5' },
    { r: 225, count: 28, y: 42,  color: '#5487f5' },
    { r: 275, count: 34, y: 34,  color: '#ea4c9b' },
    { r: 325, count: 40, y: 22,  color: '#59bf83' },
    { r: 380, count: 46, y: 6,   color: '#ffb547' },
    { r: 435, count: 52, y: -14, color: '#f5f3ee' },
    { r: 495, count: 56, y: -38, color: '#5487f5' }
  ];
  tiers.forEach((tier, tIdx) => {
    for (let i = 0; i < tier.count; i++) {
      // Semicircle fan facing the concert stage (-72 deg to +72 deg)
      const angle = ((i / (tier.count - 1)) - 0.5) * Math.PI * 0.86;
      const x = Math.sin(angle) * tier.r * 1.18;
      const z = -140 + Math.cos(angle) * tier.r * 0.95;
      const isHighlight = Math.random() > 0.62;
      stageTargets.push({
        x,
        y: tier.y,
        z,
        color: isHighlight ? tier.color : '#26262a',
        role: 'tier',
        tierIdx: tIdx
      });
    }
  });

  // Pair every 3D stage target with a starting point from "GIGSHUB" pixel text (or subtle ambient star)
  const totalCount = Math.max(textPts.length, stageTargets.length);
  for (let i = 0; i < totalCount; i++) {
    const isText = i < textPts.length;
    const src = isText
      ? textPts[i]
      : {
          x: (Math.random() - 0.5) * cw * 0.95,
          y: (Math.random() - 0.5) * ch * 0.85,
          z: (Math.random() - 0.5) * 200,
          color: '#1f1f24'
        };
    const dst = stageTargets[i % stageTargets.length];

    stageParticles.push({
      ax: src.x, ay: src.y, az: src.z,
      bx: dst.x, by: dst.y, bz: dst.z,
      isText,
      baseColor: src.color,
      stageColor: dst.color,
      role: dst.role || 'tier',
      size: isText ? cell * 0.84 : 5.5,
      phase: Math.random() * Math.PI * 2
    });
  }

  // 2D Dancing Concert Crowd (3 depth rows for Phase 3: "FEEL THE CROWD. OWN THE NIGHT.")
  crowd.length = 0;
  const rows = [
    { count: 38, yBase: 0.94, scale: 1.05, color: '#040404', speed: 2.0 },
    { count: 46, yBase: 0.89, scale: 0.84, color: '#0e0e0e', speed: 1.6 },
    { count: 55, yBase: 0.84, scale: 0.66, color: '#181818', speed: 1.3 }
  ];
  rows.forEach((r, rowIdx) => {
    for (let i = 0; i < r.count; i++) {
      crowd.push({
        nx: (i + Math.random() * 0.6) / r.count,
        yBase: r.yBase, scale: r.scale * (0.88 + Math.random() * 0.25),
        color: r.color, phase: Math.random() * Math.PI * 2,
        speed: r.speed * (0.8 + Math.random() * 0.55),
        handsUp: Math.random() > 0.45, hasGlow: Math.random() > 0.82,
        glowColor: ['#5487f5', '#ea4c9b', '#59bf83', '#ffb547'][rowIdx % 4], rowIdx
      });
    }
  });
  // Ambient Concert Sparks / Stage Embers (biar background tidak hitam polos)
  sparks.length = 0;
  for (let i = 0; i < 80; i++) {
    sparks.push({
      x: Math.random() * cw,
      y: Math.random() * ch,
      vx: (Math.random() - 0.5) * 0.35,
      vy: -0.25 - Math.random() * 0.65,
      size: 1.2 + Math.random() * 2.2,
      phase: Math.random() * Math.PI * 2,
      color: PALETTE[i % PALETTE.length]
    });
  }
}

function resizeCanvas() {
  cw = canvas.width = canvas.offsetWidth;
  ch = canvas.height = canvas.offsetHeight;
  initParticlesAndCrowd();
}
window.addEventListener('resize', resizeCanvas);
resizeCanvas();

window.addEventListener('mousemove', (e) => {
  targetMouseX = e.clientX / window.innerWidth;
  targetMouseY = e.clientY / window.innerHeight;
});

function project3D(x, y, z, pitch, yaw, camDist, focusY, focusZ) {
  // Shift world relative to camera focus point so zoom aims dead-center into the Main Stage
  const rx = x;
  const ry = y - focusY;
  const rz = z - focusZ;

  // Rotate Y (yaw)
  const cosY = Math.cos(yaw), sinY = Math.sin(yaw);
  const x1 = rx * cosY - rz * sinY;
  const z1 = rx * sinY + rz * cosY;
  // Rotate X (pitch)
  const cosX = Math.cos(pitch), sinX = Math.sin(pitch);
  const y2 = ry * cosX - z1 * sinX;
  const z2 = ry * sinX + z1 * cosX;

  const dz = z2 + camDist;
  if (dz <= 25) return null;
  const fov = 620;
  const scale = fov / dz;
  return {
    sx: cw * 0.5 + x1 * scale,
    sy: ch * 0.50 + y2 * scale,
    scale,
    dz
  };
}

function drawHeroExperience(t) {
  const time = t * 0.0024;
  mouseX += (targetMouseX - mouseX) * 0.08;
  mouseY += (targetMouseY - mouseY) * 0.08;
  ctx.clearRect(0, 0, cw, ch);

  // Subtle ambient concert haze + floating stage sparks (aktif terus biar bg tidak hitam polos)
  const bgGlow = ctx.createRadialGradient(cw * (0.45 + (mouseX - 0.5) * 0.15), ch * 0.42, 10, cw * 0.5, ch * 0.5, cw * 0.6);
  bgGlow.addColorStop(0, 'rgba(84, 135, 245, 0.08)');
  bgGlow.addColorStop(0.5, 'rgba(234, 76, 155, 0.04)');
  bgGlow.addColorStop(1, 'rgba(8, 8, 8, 0)');
  ctx.fillStyle = bgGlow;
  ctx.fillRect(0, 0, cw, ch);

  for (let i = 0; i < sparks.length; i++) {
    const s = sparks[i];
    s.x += s.vx + (mouseX - 0.5) * 0.25;
    s.y += s.vy;
    if (s.y < -10) { s.y = ch + 10; s.x = Math.random() * cw; }
    if (s.x < -10) s.x = cw + 10;
    if (s.x > cw + 10) s.x = -10;
    const twinkle = 0.2 + 0.55 * Math.abs(Math.sin(time * 1.8 + s.phase));
    ctx.globalAlpha = twinkle;
    ctx.fillStyle = s.color;
    ctx.fillRect(s.x, s.y, s.size, s.size);
  }
  ctx.globalAlpha = 1;

  // Phase timings across hero scroll (0..1):
  // 0.00 -> 0.36: Pixel "GIGSHUB" morphs into 3D Concert Stage Amphitheater
  // 0.36 -> 0.78: 3D Camera ZOOMS STRAIGHT INTO CENTER OF MAIN STAGE while crowd rises in background
  // 0.56 -> 1.00: Clean 2D "FEEL THE CROWD. OWN THE NIGHT." + lively dancing crowd & spotlights
  const morph = Math.min(1, Math.max(0, (scrollP - 0.03) / 0.33));
  const easeMorph = 1 - Math.pow(1 - morph, 3);
  const zoomIn = Math.min(1, Math.max(0, (scrollP - 0.34) / 0.42));
  const easeZoom = zoomIn * zoomIn * (3 - 2 * zoomIn); // smoothstep dive into stage center
  const stage3DAlpha = Math.max(0, 1 - Math.max(0, (scrollP - 0.54) / 0.22));

  // A. BACKGROUND SPOTLIGHTS & DANCING CROWD (already visible behind the stage as you zoom in!)
  const crowdPhase = Math.min(1, Math.max(0, (scrollP - 0.28) / 0.36));
  if (crowdPhase > 0.01) {
    const beams = [
      { ox: 0.18, color: `rgba(84, 135, 245, ${0.24 * crowdPhase})`, sway: Math.sin(time * 0.8) * 0.08 },
      { ox: 0.50, color: `rgba(234, 76, 155, ${0.22 * crowdPhase})`, sway: Math.cos(time * 0.6) * 0.06 },
      { ox: 0.82, color: `rgba(89, 191, 131, ${0.20 * crowdPhase})`, sway: Math.sin(time * 0.7 + 1.5) * 0.08 }
    ];
    beams.forEach((b) => {
      const startX = cw * b.ox, targetX = cw * (mouseX + b.sway), spread = cw * 0.18;
      const grad = ctx.createLinearGradient(startX, -20, targetX, ch * 0.95);
      grad.addColorStop(0, b.color); grad.addColorStop(1, 'rgba(8, 8, 8, 0)');
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.moveTo(startX - 18, -20); ctx.lineTo(startX + 18, -20);
      ctx.lineTo(targetX + spread, ch * 0.95); ctx.lineTo(targetX - spread, ch * 0.95);
      ctx.closePath(); ctx.fill();
    });

    // Dancing concert crowd enjoying the show in the background during & after zoom-in
    const easeRise = 1 - Math.pow(1 - crowdPhase, 3);
    const yOffset = (1 - easeRise) * 150;
    const sortedCrowd = [...crowd].sort((a, b) => b.rowIdx - a.rowIdx);

    ctx.save();
    ctx.globalAlpha = Math.min(1, crowdPhase * 1.15);
    sortedCrowd.forEach((p) => {
      const px = p.nx * cw;
      const excite = Math.max(0, 1 - Math.abs(p.nx - mouseX) * 3.2) + crowdPhase * 0.7;
      const bounce = Math.abs(Math.sin(time * p.speed + p.phase)) * (8 + excite * 18) * p.scale;
      const swayX = Math.sin(time * 1.4 + p.phase) * 6 * p.scale;
      const py = ch * p.yBase - bounce + yOffset;
      const headR = 11 * p.scale, shoulderW = 28 * p.scale;

      ctx.fillStyle = p.color;
      ctx.beginPath();
      ctx.arc(px + swayX, py + headR * 1.9, shoulderW * 0.6, Math.PI, 0);
      ctx.lineTo(px + swayX + shoulderW * 0.6, ch + 50);
      ctx.lineTo(px + swayX - shoulderW * 0.6, ch + 50);
      ctx.closePath(); ctx.fill();
      ctx.beginPath(); ctx.arc(px + swayX, py, headR, 0, Math.PI * 2); ctx.fill();

      if (p.handsUp || excite > 0.4) {
        const armWave = Math.sin(time * 2.8 + p.phase) * 8 * p.scale;
        ctx.strokeStyle = p.color; ctx.lineWidth = 5.5 * p.scale; ctx.lineCap = 'round';
        ctx.beginPath();
        ctx.moveTo(px + swayX - shoulderW * 0.35, py + headR);
        ctx.lineTo(px + swayX - shoulderW * 0.52 + armWave, py - headR * 2.0);
        ctx.stroke();

        if (p.hasGlow) {
          ctx.fillStyle = p.glowColor;
          ctx.beginPath();
          ctx.arc(px + swayX - shoulderW * 0.52 + armWave, py - headR * 2.15, 3.4 * p.scale, 0, Math.PI * 2);
          ctx.fill();
        }
      }
    });
    ctx.restore();
  }

  // B. 3D PIXEL GIGSHUB -> 3D ISOMETRIC CONCERT STAGE -> ZOOM DEAD-CENTER INTO MAIN STAGE
  if (stage3DAlpha > 0.01) {
    // Pitch flattens back toward 0 as we dive directly into the center of the stage portal!
    const pitch = easeMorph * 0.56 * (1 - easeZoom * 0.85) + (mouseY - 0.5) * 0.16 * easeMorph * (1 - easeZoom);
    const yaw = (mouseX - 0.5) * 0.32 * easeMorph * (1 - easeZoom) + Math.sin(time * 0.35) * 0.05 * easeMorph * (1 - easeZoom);
    // Focus shifts directly onto GIGSHUB MAIN STAGE center (y = -48, z = -170) as zoomIn progresses
    const focusY = -48 * easeZoom;
    const focusZ = -170 * easeZoom;
    // Camera dives straight into the center of the stage (camDist: 620 -> 55)
    const camDist = 620 + easeMorph * 50 - easeZoom * 590;

    const projected = [];
    for (let i = 0; i < stageParticles.length; i++) {
      const p = stageParticles[i];
      const wx = p.ax + (p.bx - p.ax) * easeMorph;
      let wy = p.ay + (p.by - p.ay) * easeMorph;
      const wz = p.az + (p.bz - p.az) * easeMorph;

      if (easeMorph > 0.1 && p.role === 'tier') {
        wy -= Math.abs(Math.sin(time * 2.1 + p.phase - wz * 0.01)) * 9 * easeMorph;
      }

      const proj = project3D(wx, wy, wz, pitch, yaw, camDist, focusY, focusZ);
      if (proj) {
        const alpha = (p.isText ? 1 : (0.18 + easeMorph * 0.82)) * stage3DAlpha;
        projected.push({
          sx: proj.sx,
          sy: proj.sy,
          dz: proj.dz,
          sz: Math.max(2, p.size * proj.scale),
          color: easeMorph > 0.45 ? p.stageColor : p.baseColor,
          alpha
        });
      }
    }

    projected.sort((a, b) => b.dz - a.dz);

    // Draw 3D Stage Frame expanding around the screen as camera zooms dead-center into it
    if (easeMorph > 0.32) {
      const frameA = Math.min(1, (easeMorph - 0.32) * 2) * stage3DAlpha;
      const c1 = project3D(-185, -115, -185, pitch, yaw, camDist, focusY, focusZ);
      const c2 = project3D(185, -115, -185, pitch, yaw, camDist, focusY, focusZ);
      const c3 = project3D(185, 22, -155, pitch, yaw, camDist, focusY, focusZ);
      const c4 = project3D(-185, 22, -155, pitch, yaw, camDist, focusY, focusZ);
      if (c1 && c2 && c3 && c4) {
        ctx.strokeStyle = `rgba(245, 243, 238, ${0.42 * frameA})`;
        ctx.lineWidth = Math.max(1.4, 1.8 * c1.scale);
        ctx.beginPath();
        ctx.moveTo(c1.sx, c1.sy); ctx.lineTo(c2.sx, c2.sy);
        ctx.lineTo(c3.sx, c3.sy); ctx.lineTo(c4.sx, c4.sy);
        ctx.closePath(); ctx.stroke();
      }
    }

    for (let i = 0; i < projected.length; i++) {
      const pt = projected[i];
      ctx.globalAlpha = pt.alpha;
      ctx.fillStyle = pt.color;
      ctx.fillRect(pt.sx - pt.sz / 2, pt.sy - pt.sz / 2, pt.sz, pt.sz);
    }
    ctx.globalAlpha = 1;
  }

  requestAnimationFrame(drawHeroExperience);
}
requestAnimationFrame(drawHeroExperience);

// ==================== 2. SCROLL CHOREOGRAPHY ====================
const heroSection = document.getElementById('top');
const heroWrap = document.getElementById('hero-headline-wrap');
const scrollCue = document.getElementById('scroll-cue');
const scrollProgress = document.getElementById('scroll-progress');
const scrollPct = document.getElementById('scroll-pct');

window.addEventListener('scroll', () => {
  const sy = window.scrollY;
  const maxScroll = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
  const totalPct = Math.min(100, Math.max(0, (sy / maxScroll) * 100));
  scrollPct.textContent = String(Math.round(totalPct)).padStart(2, '0') + '%';
  if (scrollProgress) scrollProgress.style.width = totalPct + '%';

  const heroScrollable = Math.max(1, heroSection.offsetHeight - window.innerHeight);
  scrollP = Math.min(1, Math.max(0, sy / heroScrollable));

  // Headline 2D "FEEL THE CROWD. OWN THE NIGHT." muncul mulus setelah zoom-in dari 3D panggung!
  const heroIn = Math.min(1, Math.max(0, (scrollP - 0.56) / 0.24));
  heroWrap.style.opacity = heroIn;
  heroWrap.style.transform = `scale(${0.92 + heroIn * 0.08}) translateY(${(1 - heroIn) * 24}px)`;
  heroWrap.style.pointerEvents = heroIn > 0.5 ? 'auto' : 'none';

  if (scrollCue) scrollCue.style.opacity = scrollP > 0.72 ? 0 : 1;
});

const observer = new IntersectionObserver((entries) => {
  entries.forEach(e => { if (e.isIntersecting) e.target.classList.add('in-view'); });
}, { threshold: 0.12 });
document.querySelectorAll('.reveal').forEach(el => observer.observe(el));

// ==================== 3. STATE & API CALLS ====================
const TRACK_COLORS = ['#5487f5', '#ea4c9b', '#59bf83', '#ffb547'];
let concerts = [];
let activeCity = 'ALL', sortByDist = false;
let userCoords = { city: 'Bandung', lat: -6.9175, lon: 107.6191 };
let currentUser = JSON.parse(localStorage.getItem('gigshub_user') || 'null');
let activeConcert = null, activeTicket = null, qty = 1, activePromoKode = '', activeDiscount = 0, payMethod = 'QRIS';
let regRole = 'PEMBELI';

const formatRp = (n) => 'Rp ' + Math.round(n || 0).toLocaleString('id-ID');

// ==================== 4. LEAFLET OPENSTREETMAP ====================
let map = null;
let markersLayer = null;
let distanceLine = null;

function initMap() {
  map = L.map('leaflet-map').setView([-6.58, 107.22], 9);
  // Dark Matter OpenStreetMap tiles (crisp & matches #080808 theme)
  L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
    attribution: '&copy; OpenStreetMap contributors &copy; CARTO',
    maxZoom: 19
  }).addTo(map);
  markersLayer = L.layerGroup().addTo(map);
}

function renderMapPins() {
  if (!map) return;
  markersLayer.clearLayers();
  if (distanceLine) { map.removeLayer(distanceLine); distanceLine = null; }

  // User Marker
  const userIcon = L.divIcon({
    className: '',
    html: `<div style="width:14px;height:14px;background:#59bf83;border:2px solid #080808;box-shadow:0 0 12px #59bf83;"></div>`,
    iconSize: [14, 14], iconAnchor: [7, 7]
  });
  L.marker([userCoords.lat, userCoords.lon], { icon: userIcon })
    .addTo(markersLayer)
    .bindPopup(`<strong>LOKASI KAMU</strong><br/>${userCoords.city} (${userCoords.lat.toFixed(4)}, ${userCoords.lon.toFixed(4)})`);

  // Concert Pins
  concerts.forEach((c, idx) => {
    const color = TRACK_COLORS[idx % TRACK_COLORS.length];
    const icon = L.divIcon({
      className: '',
      html: `<div style="display:flex;flex-direction:column;align-items:center;">
        <div style="width:18px;height:18px;background:${color};border:2px solid #f5f3ee;"></div>
        <div style="margin-top:3px;padding:1px 5px;background:#080808;border:1px solid ${color};color:#f5f3ee;font-size:10px;white-space:nowrap;">${c.id} · ${c.jarakKm} KM</div>
      </div>`,
      iconSize: [18, 36], iconAnchor: [9, 9]
    });
    const m = L.marker([c.latitude, c.longitude], { icon }).addTo(markersLayer);
    m.on('click', () => selectPin(c.id));
  });

  if (concerts.length > 0) selectPin(concerts[0].id);
}

function selectPin(id) {
  const idx = concerts.findIndex(x => x.id === id);
  if (idx < 0) return;
  const c = concerts[idx];
  const color = TRACK_COLORS[idx % TRACK_COLORS.length];

  if (distanceLine) map.removeLayer(distanceLine);
  distanceLine = L.polyline([[userCoords.lat, userCoords.lon], [c.latitude, c.longitude]], {
    color, weight: 2, dashArray: '6, 6'
  }).addTo(map);
  map.flyTo([c.latitude, c.longitude], 12, { duration: 0.9 });

  document.getElementById('pin-detail').innerHTML = `
    <div>
      <div class="font-mono-tech text-xs uppercase tracking-widest mb-2" style="color:${color}">SELECTED PIN // ${c.id}</div>
      <h3 class="font-display text-2xl sm:text-3xl mb-2">${c.nama}</h3>
      <p class="text-sm text-[#a6a6a3] mb-6">${c.artis}</p>
      <div class="space-y-3 font-mono-tech text-xs border-t border-[#232323] pt-4">
        <div class="flex justify-between gap-2"><span class="text-[#92928f]">VENUE</span><span class="text-right">${c.venue}</span></div>
        <div class="flex justify-between gap-2"><span class="text-[#92928f]">COORDS</span><span>${c.latitude}, ${c.longitude}</span></div>
        <div class="flex justify-between gap-2"><span class="text-[#92928f]">DISTANCE</span><span class="text-[#59bf83]">${c.jarakKm} km dari ${userCoords.city}</span></div>
      </div>
    </div>
    <button onclick="openCheckoutDrawer('${c.id}')" class="mt-6 w-full font-mono-tech text-xs uppercase tracking-widest py-3.5 bg-[#f5f3ee] text-[#080808] hover:bg-[#59bf83] ease-out-expo">
      Book This Venue &rarr;
    </button>`;
}

function detectBrowserGPS() {
  if (!navigator.geolocation) return alert('Browser tidak mendukung GPS.');
  navigator.geolocation.getCurrentPosition(
    (pos) => setManualCoords('GPS Kamu', pos.coords.latitude, pos.coords.longitude),
    () => alert('Izin lokasi ditolak. Gunakan tombol Bandung / Jakarta.')
  );
}

function setManualCoords(city, lat, lon) {
  userCoords = { city, lat, lon };
  loadConcerts(true);
}

// ==================== 5. LOAD CONCERTS FROM JAVA API ====================
let nextShowTarget = new Date('2026-12-20T19:00:00');

async function loadConcerts(withCoords) {
  const url = withCoords
    ? `/api/concerts?lat=${userCoords.lat}&lon=${userCoords.lon}`
    : `/api/concerts?lat=${userCoords.lat}&lon=${userCoords.lon}`;
  try {
    const res = await fetch(url);
    concerts = await res.json();
    if (concerts.length > 0) {
      document.getElementById('next-show-name').textContent = concerts[0].nama.toUpperCase();
      if (concerts[0].tanggal) nextShowTarget = new Date(concerts[0].tanggal + 'T19:00:00');
      const statKonser = document.getElementById('hero-stat-konser');
      if (statKonser) statKonser.textContent = String(concerts.length).padStart(2, '0');
    }
    renderConcerts();
    renderMapPins();
  } catch (err) {
    document.getElementById('concert-list').innerHTML =
      `<div class="py-8 font-mono-tech text-xs text-[#ea4c9b]">Gagal terhubung ke server Java (/api/concerts). Pastikan GigsHubWebServer & MySQL Laragon menyala.</div>`;
  }
}

function renderConcerts() {
  let list = concerts.filter(c => activeCity === 'ALL' || c.kota.toLowerCase() === activeCity.toLowerCase());
  if (sortByDist) list = [...list].sort((a, b) => a.jarakKm - b.jarakKm);

  if (list.length === 0) {
    document.getElementById('concert-list').innerHTML = `<div class="py-10 font-mono-tech text-xs text-[#92928f]">Tidak ada konser di kategori ini.</div>`;
    return;
  }

  document.getElementById('concert-list').innerHTML = list.map((c, idx) => {
    const color = TRACK_COLORS[idx % TRACK_COLORS.length];
    const minPrice = c.tickets.length ? Math.min(...c.tickets.map(t => t.harga)) : 0;
    const totalSisa = c.tickets.reduce((s, t) => s + t.sisaKuota, 0);
    return `
      <div class="poster-row py-8 px-2 sm:px-5 grid grid-cols-1 lg:grid-cols-12 gap-6 items-center" style="--track-color:${color}">
        <div class="lg:col-span-2 font-mono-tech text-xs space-y-1">
          <div style="color:${color}">0${idx + 1} // ${c.id}</div>
          <div class="text-[#92928f]">${c.tanggal}</div>
        </div>
        <div class="lg:col-span-5">
          <h3 class="row-title font-display text-3xl sm:text-4xl ease-out-expo">${c.nama}</h3>
          <p class="text-sm text-[#a6a6a3] mt-1.5">${c.artis} &mdash; <span class="text-[#92928f]">${c.venue}</span></p>
        </div>
        <div class="lg:col-span-3 font-mono-tech text-xs space-y-1">
          <div class="text-[#f5f3ee]">FROM ${formatRp(minPrice)}</div>
          <div class="text-[#59bf83]">${totalSisa} TICKETS LEFT · ${c.jarakKm} KM</div>
        </div>
        <div class="lg:col-span-2 flex lg:justify-end">
          <button onclick="openCheckoutDrawer('${c.id}')" class="row-cta font-mono-tech text-xs uppercase tracking-widest px-5 py-3 border border-[#3a3a3a] ease-out-expo">
            Tickets &rarr;
          </button>
        </div>
      </div>`;
  }).join('');
}

function filterConcerts(city, btn) {
  activeCity = city; sortByDist = false;
  document.querySelectorAll('.filter-btn').forEach(b => b.className = 'filter-btn font-mono-tech text-xs uppercase tracking-wider px-4 py-2.5 border border-[#232323] text-[#a6a6a3] hover:border-[#f5f3ee] hover:text-[#f5f3ee] ease-out-expo');
  btn.className = 'filter-btn font-mono-tech text-xs uppercase tracking-wider px-4 py-2.5 border border-[#f5f3ee] bg-[#f5f3ee] text-[#080808] ease-out-expo';
  renderConcerts();
}
function sortNearest(btn) {
  sortByDist = true; activeCity = 'ALL';
  document.querySelectorAll('.filter-btn').forEach(b => b.className = 'filter-btn font-mono-tech text-xs uppercase tracking-wider px-4 py-2.5 border border-[#232323] text-[#a6a6a3] hover:border-[#f5f3ee] hover:text-[#f5f3ee] ease-out-expo');
  btn.className = 'filter-btn font-mono-tech text-xs uppercase tracking-wider px-4 py-2.5 border border-[#59bf83] bg-[#59bf83] text-[#080808] ease-out-expo';
  renderConcerts();
}

// ==================== 6. AUTH (REAL PBKDF2 MYSQL) ====================
function syncUserUI() {
  const btn = document.getElementById('nav-auth-btn');
  const ordersBtn = document.getElementById('nav-orders-btn');
  const adminBtn = document.getElementById('nav-admin-btn');

  if (currentUser) {
    btn.textContent = `${currentUser.nama.split(' ')[0]} · LOGOUT`;
    ordersBtn.classList.toggle('hidden', currentUser.role !== 'PEMBELI');
    adminBtn.classList.toggle('hidden', currentUser.role !== 'ADMIN');
    if (currentUser.role === 'PEMBELI' && currentUser.latitude) {
      userCoords = { city: currentUser.kota || 'Domisili', lat: currentUser.latitude, lon: currentUser.longitude };
    }
  } else {
    btn.textContent = 'Sign In';
    ordersBtn.classList.add('hidden');
    adminBtn.classList.add('hidden');
  }
}

function handleNavAuthClick() {
  if (currentUser) {
    currentUser = null;
    localStorage.removeItem('gigshub_user');
    syncUserUI();
    return;
  }
  openAuthModal('login');
}

function openAuthModal(tab) {
  const m = document.getElementById('auth-modal');
  switchAuthTab(tab || 'login');
  m.classList.remove('hidden');
  requestAnimationFrame(() => m.classList.add('auth-open'));
}
function closeAuthModal() {
  const m = document.getElementById('auth-modal');
  m.classList.remove('auth-open');
  setTimeout(() => m.classList.add('hidden'), 280);
}
function switchAuthTab(mode) {
  const isLogin = mode === 'login';
  document.getElementById('form-login').classList.toggle('hidden', !isLogin);
  document.getElementById('form-register').classList.toggle('hidden', isLogin);
  document.getElementById('tab-login').className = isLogin ? 'px-4 py-2 font-mono-tech text-xs uppercase tracking-wider bg-[#f5f3ee] text-[#080808] ease-out-expo' : 'px-4 py-2 font-mono-tech text-xs uppercase tracking-wider text-[#92928f] hover:text-[#f5f3ee] ease-out-expo';
  document.getElementById('tab-register').className = !isLogin ? 'px-4 py-2 font-mono-tech text-xs uppercase tracking-wider bg-[#f5f3ee] text-[#080808] ease-out-expo' : 'px-4 py-2 font-mono-tech text-xs uppercase tracking-wider text-[#92928f] hover:text-[#f5f3ee] ease-out-expo';
  document.getElementById('auth-side-title').innerHTML = isLogin ? 'STEP INTO<br/>THE STAGE.' : 'JOIN THE<br/>FRONT ROW.';
}
function setRegRole(role) {
  regRole = role;
  const isPembeli = role === 'PEMBELI';
  document.getElementById('reg-pembeli-fields').classList.toggle('hidden', !isPembeli);
  document.getElementById('reg-admin-fields').classList.toggle('hidden', isPembeli);
  document.getElementById('role-pembeli').className = isPembeli ? 'py-2 font-mono-tech text-[11px] uppercase border border-[#59bf83] bg-[#59bf83]/15 text-[#59bf83]' : 'py-2 font-mono-tech text-[11px] uppercase border border-[#2a2a2a] text-[#92928f]';
  document.getElementById('role-admin').className = !isPembeli ? 'py-2 font-mono-tech text-[11px] uppercase border border-[#ea4c9b] bg-[#ea4c9b]/15 text-[#ea4c9b]' : 'py-2 font-mono-tech text-[11px] uppercase border border-[#2a2a2a] text-[#92928f]';
}
function togglePass(id, btn) {
  const el = document.getElementById(id);
  el.type = el.type === 'password' ? 'text' : 'password';
  btn.textContent = el.type === 'password' ? 'SHOW' : 'HIDE';
}
function fillRealGps() {
  if (!navigator.geolocation) return;
  navigator.geolocation.getCurrentPosition((pos) => {
    document.getElementById('reg-lat').value = pos.coords.latitude.toFixed(5);
    document.getElementById('reg-lon').value = pos.coords.longitude.toFixed(5);
  });
}

async function submitLogin() {
  const fb = document.getElementById('auth-feedback');
  const email = document.getElementById('login-email').value.trim();
  const password = document.getElementById('login-pass').value;
  fb.textContent = 'Memverifikasi...'; fb.className = 'font-mono-tech text-xs text-[#92928f]';
  const res = await fetch('/api/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password })
  });
  const data = await res.json();
  if (!data.ok) {
    fb.className = 'font-mono-tech text-xs text-[#ea4c9b]';
    fb.textContent = data.message || 'Login gagal.';
    return;
  }
  currentUser = data.user;
  localStorage.setItem('gigshub_user', JSON.stringify(currentUser));
  syncUserUI();
  loadConcerts(true);
  closeAuthModal();
}

async function submitRegister() {
  const fb = document.getElementById('reg-feedback');
  const payload = {
    role: regRole,
    nama: document.getElementById('reg-nama').value.trim(),
    email: document.getElementById('reg-email').value.trim(),
    password: document.getElementById('reg-pass').value,
    kota: document.getElementById('reg-kota').value.trim(),
    latitude: document.getElementById('reg-lat').value.trim(),
    longitude: document.getElementById('reg-lon').value.trim(),
    kodeAkses: document.getElementById('reg-kode').value.trim()
  };
  const res = await fetch('/api/register', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  const data = await res.json();
  if (!data.ok) {
    fb.className = 'font-mono-tech text-xs text-[#ea4c9b]';
    fb.textContent = data.message;
    return;
  }
  switchAuthTab('login');
  document.getElementById('login-email').value = payload.email;
  const lfb = document.getElementById('auth-feedback');
  lfb.className = 'font-mono-tech text-xs text-[#59bf83]';
  lfb.textContent = data.message;
}

// ==================== 7. CHECKOUT & MY TICKETS ====================
function openCheckoutDrawer(concertId) {
  activeConcert = concerts.find(c => c.id === concertId);
  if (!activeConcert || !activeConcert.tickets.length) return alert('Tiket konser belum tersedia.');
  activeTicket = activeConcert.tickets[0];
  qty = 1; activePromoKode = ''; activeDiscount = 0;
  document.getElementById('d-qty').value = 1;
  document.getElementById('d-promo').value = '';
  document.getElementById('d-promo-msg').textContent = '';
  document.getElementById('d-checkout-err').textContent = '';
  document.getElementById('d-konser-id').textContent = `${activeConcert.id} // ${activeConcert.kota.toUpperCase()}`;
  document.getElementById('d-konser-nama').textContent = activeConcert.nama;
  document.getElementById('d-step-checkout').classList.remove('hidden');
  document.getElementById('d-step-eticket').classList.add('hidden');
  renderTicketOptions(); updateTotals();
  openDrawer('checkout-drawer');
}

function openDrawer(id) {
  const d = document.getElementById(id);
  d.classList.remove('hidden');
  requestAnimationFrame(() => d.classList.add('drawer-open'));
}
function closeDrawer(id) {
  const d = document.getElementById(id);
  d.classList.remove('drawer-open');
  setTimeout(() => d.classList.add('hidden'), 350);
}

function renderTicketOptions() {
  document.getElementById('d-ticket-options').innerHTML = activeConcert.tickets.map(t => {
    const selected = t.id === activeTicket.id;
    return `<button onclick="pickTicket('${t.id}')" class="w-full p-4 border text-left ease-out-expo flex items-center justify-between gap-3 ${selected ? 'border-[#5487f5] bg-[#5487f5]/15' : 'border-[#232323] bg-[#080808] hover:border-[#92928f]'}">
      <div><div class="font-display text-xl">${t.kategori}</div><div class="font-mono-tech text-[11px] text-[#a6a6a3] mt-0.5">${t.fasilitas}</div></div>
      <div class="text-right font-mono-tech"><div class="text-sm font-bold">${formatRp(t.harga)}</div><div class="text-[11px] text-[#59bf83]">Sisa ${t.sisaKuota}</div></div>
    </button>`;
  }).join('');
}
function pickTicket(id) { activeTicket = activeConcert.tickets.find(t => t.id === id); activeDiscount = 0; activePromoKode = ''; renderTicketOptions(); updateTotals(); }
function changeQty(d) { qty = Math.max(1, Math.min(activeTicket.sisaKuota || 1, qty + d)); document.getElementById('d-qty').value = qty; activeDiscount = 0; updateTotals(); }

async function applyPromo() {
  const kode = document.getElementById('d-promo').value.trim().toUpperCase();
  const msg = document.getElementById('d-promo-msg');
  const subtotal = activeTicket.harga * qty;
  const res = await fetch('/api/promo/validate', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ kode, idKonser: activeConcert.id, qty, subtotal })
  });
  const data = await res.json();
  if (data.valid) {
    activePromoKode = data.kode; activeDiscount = data.diskon;
    msg.className = 'font-mono-tech text-[11px] mt-1 text-[#59bf83]';
    msg.textContent = data.deskripsi;
  } else {
    activePromoKode = ''; activeDiscount = 0;
    msg.className = 'font-mono-tech text-[11px] mt-1 text-[#ea4c9b]';
    msg.textContent = data.message;
  }
  updateTotals();
}

function selectMethod(m, btn) {
  payMethod = m;
  document.querySelectorAll('.method-btn').forEach(b => b.className = 'method-btn p-3 border border-[#3a3a3a] bg-[#080808] text-[#f5f3ee] font-mono-tech text-xs text-left');
  btn.className = 'method-btn p-3 border border-[#f5f3ee] bg-[#f5f3ee] text-[#080808] font-mono-tech text-xs text-left';
}

function updateTotals() {
  const sub = activeTicket.harga * qty;
  document.getElementById('d-subtotal').textContent = formatRp(sub);
  document.getElementById('d-discount').textContent = '- ' + formatRp(activeDiscount);
  document.getElementById('d-total').textContent = formatRp(Math.max(0, sub - activeDiscount));
}

async function completePayment() {
  const errEl = document.getElementById('d-checkout-err');
  if (!currentUser || currentUser.role !== 'PEMBELI') {
    errEl.textContent = 'Silakan Sign In / Register sebagai Pembeli terlebih dahulu.';
    openAuthModal('login');
    return;
  }
  errEl.textContent = 'Memproses transaksi ke MySQL...';
  const res = await fetch('/api/checkout', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      userId: currentUser.id, ticketId: activeTicket.id, qty,
      kodePromo: activePromoKode, metode: payMethod, bank: 'BCA'
    })
  });
  const data = await res.json();
  if (!data.ok) { errEl.textContent = data.message; return; }

  document.getElementById('et-ref').textContent = data.referensi;
  document.getElementById('et-konser').textContent = `${data.konser} (${qty}x ${activeTicket.kategori})`;
  document.getElementById('et-fasilitas').textContent = data.fasilitas;
  document.getElementById('et-code').textContent = data.kodeEticket;
  document.getElementById('d-step-checkout').classList.add('hidden');
  document.getElementById('d-step-eticket').classList.remove('hidden');
  loadConcerts(true); // refresh sisa kuota di layar!
}

async function openOrdersDrawer() {
  if (!currentUser) return;
  openDrawer('orders-drawer');
  const box = document.getElementById('orders-list');
  box.innerHTML = `<div class="font-mono-tech text-xs text-[#92928f]">Memuat tiket kamu...</div>`;
  const res = await fetch(`/api/orders?userId=${encodeURIComponent(currentUser.id)}`);
  const list = await res.json();
  if (!list.length) { box.innerHTML = `<div class="font-mono-tech text-xs text-[#92928f]">Belum ada pesanan tiket.</div>`; return; }
  box.innerHTML = list.map(o => `
    <div class="border border-[#232323] bg-[#080808] p-4 space-y-2">
      <div class="flex justify-between font-mono-tech text-xs">
        <span class="text-[#5487f5]">${o.idPesanan}</span>
        <span class="${o.status === 'LUNAS' ? 'text-[#59bf83]' : 'text-[#ffb547]'}">${o.status} ${o.sudahCheckin ? '· CHECKED IN' : ''}</span>
      </div>
      <div class="font-display text-xl">${o.konser} (${o.jumlah}x)</div>
      <div class="font-mono-tech text-[11px] text-[#a6a6a3]">${o.fasilitas} · ${formatRp(o.totalAkhir)}</div>
      ${o.kodeEticket ? `<div class="p-2.5 bg-[#121212] border border-[#232323] font-mono-tech text-xs text-[#59bf83]">E-TICKET: ${o.kodeEticket}</div>` : ''}
    </div>`).join('');
}

// ==================== 8. ADMIN PANEL ====================
function openAdminModal() { document.getElementById('admin-modal').classList.remove('hidden'); }
async function submitCheckIn() {
  const kodeEticket = document.getElementById('adm-eticket').value.trim();
  const msg = document.getElementById('adm-checkin-msg');
  const res = await fetch('/api/admin/checkin', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ kodeEticket })
  });
  const data = await res.json();
  msg.className = 'font-mono-tech text-xs ' + (data.ok ? 'text-[#59bf83]' : 'text-[#ea4c9b]');
  msg.textContent = data.message;
}
async function submitAddConcert() {
  const msg = document.getElementById('adm-concert-msg');
  const payload = {
    id: document.getElementById('ac-id').value.trim(),
    tanggal: document.getElementById('ac-tgl').value,
    nama: document.getElementById('ac-nama').value.trim(),
    artis: document.getElementById('ac-artis').value.trim(),
    kota: document.getElementById('ac-kota').value.trim(),
    venue: document.getElementById('ac-venue').value.trim(),
    latitude: document.getElementById('ac-lat').value.trim(),
    longitude: document.getElementById('ac-lon').value.trim()
  };
  const res = await fetch('/api/admin/concerts', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  const data = await res.json();
  msg.className = 'font-mono-tech text-xs ' + (data.ok ? 'text-[#59bf83]' : 'text-[#ea4c9b]');
  msg.textContent = data.ok ? 'Konser tersimpan ke MySQL!' : ('Gagal: ' + (data.message || 'cek input'));
  if (data.ok) loadConcerts(true);
}

function toggleAccordion(btn) {
  const item = btn.closest('.accordion-item');
  const isOpen = item.getAttribute('data-open') === 'true';
  document.querySelectorAll('.accordion-item').forEach(el => {
    el.setAttribute('data-open', 'false');
    el.querySelector('.accordion-body').classList.add('hidden');
  });
  if (!isOpen) { item.setAttribute('data-open', 'true'); item.querySelector('.accordion-body').classList.remove('hidden'); }
}

// Live countdown
setInterval(() => {
  const diff = Math.max(0, nextShowTarget - new Date());
  const d = Math.floor(diff / 86400000);
  const h = Math.floor((diff % 86400000) / 3600000);
  const m = Math.floor((diff % 3600000) / 60000);
  const s = Math.floor((diff % 60000) / 1000);
  document.getElementById('cd-days').textContent = String(d).padStart(2, '0');
  document.getElementById('cd-hours').textContent = String(h).padStart(2, '0');
  document.getElementById('cd-mins').textContent = String(m).padStart(2, '0');
  document.getElementById('cd-secs').textContent = String(s).padStart(2, '0');
  const clock = document.getElementById('et-clock');
  if (clock) clock.textContent = new Date().toTimeString().substring(0, 8);
}, 1000);

// Boot
syncUserUI();
initMap();
loadConcerts(true);
