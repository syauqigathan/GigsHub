const API_BASE = window.__CTX__ || '';
// ==================== LENIS SMOOTH SCROLL + SCROLL LOCK ====================
let lenisInstance = null;
if (typeof Lenis !== 'undefined') {
  lenisInstance = new Lenis({ duration: 1.15, smoothWheel: true });
  function raf(time) { lenisInstance.raf(time); requestAnimationFrame(raf); }
  requestAnimationFrame(raf);
}

let openOverlayCount = 0;
function lockScroll() {
  openOverlayCount++;
  document.body.style.overflow = 'hidden';
  if (lenisInstance) lenisInstance.stop();
}
function unlockScroll() {
  openOverlayCount = Math.max(0, openOverlayCount - 1);
  if (openOverlayCount === 0) {
    document.body.style.overflow = '';
    if (lenisInstance) lenisInstance.start();
  }
}

// ==================== 1. PIXEL GIGSHUB -> 3D CONCERT STAGE -> ZOOM-IN -> 2D FEEL THE CROWD ====================
const canvas = document.getElementById('crowd-canvas');
const ctx = canvas.getContext('2d');
let cw = 0, ch = 0, mouseX = 0.5, mouseY = 0.45, targetMouseX = 0.5, targetMouseY = 0.45;
let scrollP = 0;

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
  const word = 'GIGSHUB';
  const cell = Math.max(7, Math.min(12, Math.floor((cw || window.innerWidth) / 64)));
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

  const stageTargets = [];
  for (let gx = -180; gx <= 180; gx += 24) {
    stageTargets.push({ x: gx, y: 20, z: -155, color: '#f5f3ee', role: 'stage' });
    stageTargets.push({ x: gx, y: -115, z: -185, color: gx % 48 === 0 ? '#5487f5' : '#3a3a3a', role: 'rig' });
  }
  for (let py = -105; py <= 20; py += 22) {
    stageTargets.push({ x: -180, y: py, z: -175, color: '#ea4c9b', role: 'rig' });
    stageTargets.push({ x: 180, y: py, z: -175, color: '#59bf83', role: 'rig' });
  }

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
      const angle = ((i / (tier.count - 1)) - 0.5) * Math.PI * 0.86;
      const x = Math.sin(angle) * tier.r * 1.18;
      const z = -140 + Math.cos(angle) * tier.r * 0.95;
      stageTargets.push({ x, y: tier.y, z, color: Math.random() > 0.62 ? tier.color : '#26262a', role: 'tier', tierIdx: tIdx });
    }
  });

  const totalCount = Math.max(textPts.length, stageTargets.length);
  for (let i = 0; i < totalCount; i++) {
    const isText = i < textPts.length;
    const src = isText ? textPts[i] : {
      x: (Math.random() - 0.5) * (cw || 1200) * 0.95,
      y: (Math.random() - 0.5) * (ch || 800) * 0.85,
      z: (Math.random() - 0.5) * 200,
      color: '#1f1f24'
    };
    const dst = stageTargets[i % stageTargets.length];
    stageParticles.push({
      ax: src.x, ay: src.y, az: src.z,
      bx: dst.x, by: dst.y, bz: dst.z,
      isText, baseColor: src.color, stageColor: dst.color,
      role: dst.role || 'tier', size: isText ? cell * 0.84 : 5.5,
      phase: Math.random() * Math.PI * 2
    });
  }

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

  sparks.length = 0;
  for (let i = 0; i < 80; i++) {
    sparks.push({
      x: Math.random() * (cw || window.innerWidth),
      y: Math.random() * (ch || window.innerHeight),
      vx: (Math.random() - 0.5) * 0.35,
      vy: -0.25 - Math.random() * 0.65,
      size: 1.2 + Math.random() * 2.2,
      phase: Math.random() * Math.PI * 2,
      color: PALETTE[i % PALETTE.length]
    });
  }
}

function resizeCanvas() {
  if (!canvas) return;
  cw = canvas.width = canvas.offsetWidth || window.innerWidth;
  ch = canvas.height = canvas.offsetHeight || window.innerHeight;
  initParticlesAndCrowd();
}
window.addEventListener('resize', resizeCanvas);
resizeCanvas();

window.addEventListener('mousemove', (e) => {
  targetMouseX = e.clientX / window.innerWidth;
  targetMouseY = e.clientY / window.innerHeight;
});

function project3D(x, y, z, pitch, yaw, camDist, focusY, focusZ) {
  const rx = x, ry = y - focusY, rz = z - focusZ;
  const cosY = Math.cos(yaw), sinY = Math.sin(yaw);
  const x1 = rx * cosY - rz * sinY;
  const z1 = rx * sinY + rz * cosY;
  const cosX = Math.cos(pitch), sinX = Math.sin(pitch);
  const y2 = ry * cosX - z1 * sinX;
  const z2 = ry * sinX + z1 * cosX;
  const dz = z2 + camDist;
  if (dz <= 25) return null;
  const scale = 620 / dz;
  return { sx: cw * 0.5 + x1 * scale, sy: ch * 0.50 + y2 * scale, scale, dz };
}

function drawHeroExperience(t) {
  if (document.getElementById('buyer-view').classList.contains('hidden')) {
    requestAnimationFrame(drawHeroExperience);
    return;
  }
  const time = t * 0.0024;
  mouseX += (targetMouseX - mouseX) * 0.08;
  mouseY += (targetMouseY - mouseY) * 0.08;
  ctx.clearRect(0, 0, cw, ch);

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
    ctx.globalAlpha = 0.2 + 0.55 * Math.abs(Math.sin(time * 1.8 + s.phase));
    ctx.fillStyle = s.color;
    ctx.fillRect(s.x, s.y, s.size, s.size);
  }
  ctx.globalAlpha = 1;

  const morph = Math.min(1, Math.max(0, (scrollP - 0.03) / 0.33));
  const easeMorph = 1 - Math.pow(1 - morph, 3);
  const zoomIn = Math.min(1, Math.max(0, (scrollP - 0.34) / 0.42));
  const easeZoom = zoomIn * zoomIn * (3 - 2 * zoomIn);
  const stage3DAlpha = Math.max(0, 1 - Math.max(0, (scrollP - 0.54) / 0.22));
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

  if (stage3DAlpha > 0.01) {
    const pitch = easeMorph * 0.56 * (1 - easeZoom * 0.85) + (mouseY - 0.5) * 0.16 * easeMorph * (1 - easeZoom);
    const yaw = (mouseX - 0.5) * 0.32 * easeMorph * (1 - easeZoom) + Math.sin(time * 0.35) * 0.05 * easeMorph * (1 - easeZoom);
    const focusY = -48 * easeZoom, focusZ = -170 * easeZoom;
    const camDist = 620 + easeMorph * 50 - easeZoom * 590;

    const projected = [];
    for (let i = 0; i < stageParticles.length; i++) {
      const p = stageParticles[i];
      const wx = p.ax + (p.bx - p.ax) * easeMorph;
      let wy = p.ay + (p.by - p.ay) * easeMorph;
      const wz = p.az + (p.bz - p.az) * easeMorph;
      if (easeMorph > 0.1 && p.role === 'tier') wy -= Math.abs(Math.sin(time * 2.1 + p.phase - wz * 0.01)) * 9 * easeMorph;
      const proj = project3D(wx, wy, wz, pitch, yaw, camDist, focusY, focusZ);
      if (proj) {
        projected.push({
          sx: proj.sx, sy: proj.sy, dz: proj.dz, sz: Math.max(2, p.size * proj.scale),
          color: easeMorph > 0.45 ? p.stageColor : p.baseColor,
          alpha: (p.isText ? 1 : (0.18 + easeMorph * 0.82)) * stage3DAlpha
        });
      }
    }
    projected.sort((a, b) => b.dz - a.dz);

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

  if (heroSection && !document.getElementById('buyer-view').classList.contains('hidden')) {
    const heroScrollable = Math.max(1, heroSection.offsetHeight - window.innerHeight);
    scrollP = Math.min(1, Math.max(0, sy / heroScrollable));
    const heroIn = Math.min(1, Math.max(0, (scrollP - 0.56) / 0.24));
    heroWrap.style.opacity = heroIn;
    heroWrap.style.transform = `scale(${0.92 + heroIn * 0.08}) translateY(${(1 - heroIn) * 24}px)`;
    heroWrap.style.pointerEvents = heroIn > 0.5 ? 'auto' : 'none';
    if (scrollCue) scrollCue.style.opacity = scrollP > 0.72 ? 0 : 1;
  }
});

const observer = new IntersectionObserver((entries) => {
  entries.forEach(e => {
    if (e.isIntersecting) {
      e.target.classList.add('in-view');
      if (map && e.target.querySelector('#leaflet-map')) setTimeout(() => map.invalidateSize(), 250);
    }
  });
}, { threshold: 0.12 });
document.querySelectorAll('.reveal').forEach(el => observer.observe(el));

// ==================== 3. GLOBAL STATE ====================
const TRACK_COLORS = ['#5487f5', '#ea4c9b', '#59bf83', '#ffb547'];
let concerts = [], promos = [], userOrders = [];
let activeCity = 'ALL', sortByDist = false;
let userCoords = { city: 'Bandung', lat: -6.9175, lon: 107.6191 };
let currentUser = window.__GIGSHUB_SESSION_USER__ || JSON.parse(localStorage.getItem('gigshub_user') || 'null');
let activeConcert = null, activeTicket = null, qty = 1, activePromoKode = '', activeDiscount = 0, payMethod = 'QRIS';
let regRole = 'PEMBELI';
const formatRp = (n) => 'Rp ' + Math.round(n || 0).toLocaleString('id-ID');

// ==================== 4. LEAFLET OPENSTREETMAP (BUYER VIEW) ====================
let map = null, markersLayer = null, distanceLine = null;
function initMap() {
  if (typeof L === 'undefined' || map) return;
  try {
    map = L.map('leaflet-map').setView([-6.58, 107.22], 9);
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors', maxZoom: 19
    }).addTo(map);
    markersLayer = L.layerGroup().addTo(map);
    setTimeout(() => map.invalidateSize(), 400);
  } catch (e) { console.error(e); }
}

function renderMapPins() {
  if (!map || !markersLayer) return;
  markersLayer.clearLayers();
  if (distanceLine) { map.removeLayer(distanceLine); distanceLine = null; }

  const userIcon = L.divIcon({
    className: '',
    html: `<div style="width:14px;height:14px;background:#59bf83;border:2px solid #080808;box-shadow:0 0 12px #59bf83;"></div>`,
    iconSize: [14, 14], iconAnchor: [7, 7]
  });
  L.marker([userCoords.lat, userCoords.lon], { icon: userIcon }).addTo(markersLayer)
    .bindPopup(`<strong>LOKASI KAMU</strong><br/>${userCoords.city}`);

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
  if (idx < 0 || !map) return;
  const c = concerts[idx];
  const color = TRACK_COLORS[idx % TRACK_COLORS.length];
  if (distanceLine) map.removeLayer(distanceLine);
  distanceLine = L.polyline([[userCoords.lat, userCoords.lon], [c.latitude, c.longitude]], { color, weight: 2, dashArray: '6, 6' }).addTo(map);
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
function setManualCoords(city, lat, lon) { userCoords = { city, lat, lon }; loadConcerts(); }

// ==================== 5. LOAD DATA FROM JAVA API ====================
let nextShowTarget = new Date('2026-12-20T19:00:00');
async function loadConcerts() {
  try {
    const res = await fetch(`${API_BASE}/api/concerts?lat=${userCoords.lat}&lon=${userCoords.lon}`);
    concerts = await res.json();
    if (concerts.length > 0) {
      const ns = document.getElementById('next-show-name');
      if (ns) ns.textContent = concerts[0].nama.toUpperCase();
      if (concerts[0].tanggal) nextShowTarget = new Date(concerts[0].tanggal + 'T19:00:00');
    }
    renderHeroCities();
    renderCityFilters();
    renderMapCityButtons();
    renderConcerts();
    renderMarquee();
    renderMapPins();
    if (currentUser && currentUser.role === 'ADMIN') renderAdminAll();
  } catch (err) {
    const cl = document.getElementById('concert-list');
    if (cl) cl.innerHTML = `<div class="py-8 font-mono-tech text-xs text-[#ea4c9b]">Gagal terhubung ke server Java (/api/concerts).</div>`;
  }
}

function renderMarquee() {
  const track = document.getElementById('marquee-track');
  if (!track || !concerts.length) return;
  const repeatCount = Math.max(2, Math.ceil(6 / concerts.length));
  let itemsHtml = '', colorIdx = 0;
  for (let r = 0; r < repeatCount; r++) {
    concerts.forEach((c) => {
      const col = TRACK_COLORS[colorIdx++ % TRACK_COLORS.length];
      itemsHtml += `<span class="mx-6">${c.nama.toUpperCase()}</span><span style="color:${col}">//</span>`;
    });
  }
  track.innerHTML = `<div class="flex items-center shrink-0">${itemsHtml}</div><div class="flex items-center shrink-0" aria-hidden="true">${itemsHtml}</div>`;
}

let concertSearchQuery = '';

function getUniqueCities() {
  const seen = new Map();
  concerts.forEach(c => {
    const raw = (c.kota || '').trim();
    if (raw && !seen.has(raw.toLowerCase())) seen.set(raw.toLowerCase(), raw);
  });
  return Array.from(seen.values());
}

function renderHeroCities() {
  const cities = getUniqueCities();
  let label = 'INDONESIA';
  if (cities.length > 0 && cities.length <= 3) {
    label = cities.map(c => c.toUpperCase()).join(' · ');
  } else if (cities.length > 3) {
    label = `${cities.slice(0, 2).map(c => c.toUpperCase()).join(' · ')} · +${cities.length - 2} CITIES`;
  }
  const pill = document.getElementById('hero-cities');
  const head = document.getElementById('hero-headline-cities');
  if (pill) pill.textContent = label;
  if (head) head.textContent = label;
}

function renderCityFilters() {
  const bar = document.getElementById('city-filter-bar');
  if (!bar) return;
  const cities = getUniqueCities();
  const inactiveCls = 'filter-btn font-mono-tech text-xs uppercase tracking-wider px-4 py-2.5 border border-[#232323] text-[#a6a6a3] hover:border-[#f5f3ee] hover:text-[#f5f3ee] ease-out-expo';
  const activeCls = 'filter-btn font-mono-tech text-xs uppercase tracking-wider px-4 py-2.5 border border-[#f5f3ee] bg-[#f5f3ee] text-[#080808] ease-out-expo';
  const nearestCls = sortByDist
    ? 'filter-btn font-mono-tech text-xs uppercase tracking-wider px-4 py-2.5 border border-[#59bf83] bg-[#59bf83] text-[#080808] ease-out-expo'
    : 'filter-btn font-mono-tech text-xs uppercase tracking-wider px-4 py-2.5 border border-[#59bf83] text-[#59bf83] hover:bg-[#59bf83] hover:text-[#080808] ease-out-expo';

  let html = `<button onclick="filterConcerts('ALL')" class="${!sortByDist && activeCity === 'ALL' ? activeCls : inactiveCls}">All</button>`;
  cities.forEach(city => {
    const isAct = !sortByDist && activeCity.toLowerCase() === city.toLowerCase();
    const safeCity = city.replace(/'/g, "\\'");
    html += `<button onclick="filterConcerts('${safeCity}')" class="${isAct ? activeCls : inactiveCls}">${city}</button>`;
  });
  html += `<button onclick="sortNearest()" class="${nearestCls}">&#9678; Nearest</button>`;
  bar.innerHTML = html;
}

function renderMapCityButtons() {
  const box = document.getElementById('map-city-buttons');
  if (!box) return;
  const cityCoords = new Map();
  concerts.forEach(c => {
    const raw = (c.kota || '').trim();
    if (raw && !cityCoords.has(raw.toLowerCase())) {
      cityCoords.set(raw.toLowerCase(), { name: raw, lat: c.latitude, lon: c.longitude });
    }
  });
  let html = `<button onclick="detectBrowserGPS()" class="font-mono-tech text-xs px-3.5 py-2 border border-[#59bf83] text-[#59bf83] hover:bg-[#59bf83] hover:text-[#080808] ease-out-expo">&#9678; Detect My GPS</button>`;
  cityCoords.forEach(item => {
    const safeName = item.name.replace(/'/g, "\\'");
    html += `<button onclick="setManualCoords('${safeName}', ${item.lat}, ${item.lon})" class="font-mono-tech text-xs px-3 py-2 border border-[#3a3a3a] text-[#a6a6a3] hover:border-[#f5f3ee] hover:text-[#f5f3ee] ease-out-expo">${item.name}</button>`;
  });
  box.innerHTML = html;
}

function onSearchConcerts(val) {
  concertSearchQuery = (val || '').trim().toLowerCase();
  renderConcerts();
}

function renderConcerts() {
  let list = concerts.filter(c => {
    const cityOk = activeCity === 'ALL' || c.kota.toLowerCase() === activeCity.toLowerCase();
    if (!cityOk) return false;
    if (!concertSearchQuery) return true;
    const hay = `${c.nama} ${c.artis} ${c.kota} ${c.venue}`.toLowerCase();
    return hay.includes(concertSearchQuery);
  });
  if (sortByDist) list = [...list].sort((a, b) => a.jarakKm - b.jarakKm);
  const el = document.getElementById('concert-list');
  if (!el) return;
  if (!list.length) { el.innerHTML = `<div class="py-10 font-mono-tech text-xs text-[#92928f]">Tidak ada konser yang cocok dengan filter / pencarian.</div>`; return; }

  el.innerHTML = list.map((c, idx) => {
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

function filterConcerts(city) {
  activeCity = city; sortByDist = false;
  renderCityFilters();
  renderConcerts();
}
function sortNearest() {
  sortByDist = true; activeCity = 'ALL';
  renderCityFilters();
  renderConcerts();
}

// ==================== 6. ROLE-BASED VIEW SWITCHING & AUTH + LOGOUT CONFIRM ====================
function syncUserUI() {
  const isAdmin = currentUser && currentUser.role === 'ADMIN';
  const isPembeli = currentUser && currentUser.role === 'PEMBELI';

  document.getElementById('buyer-view').classList.toggle('hidden', isAdmin);
  document.getElementById('admin-view').classList.toggle('hidden', !isAdmin);
  document.getElementById('nav-buyer-links').classList.toggle('md:flex', !isAdmin);
  document.getElementById('nav-buyer-links').classList.toggle('hidden', isAdmin);
  document.getElementById('nav-admin-links').classList.toggle('md:flex', isAdmin);
  document.getElementById('nav-admin-links').classList.toggle('hidden', !isAdmin);

  const btn = document.getElementById('nav-auth-btn');
  const ordersBtn = document.getElementById('nav-orders-btn');
  const subtitle = document.getElementById('nav-subtitle');

  if (currentUser) {
    btn.textContent = `${currentUser.nama.split(' ')[0]} · LOGOUT`;
    ordersBtn.classList.toggle('hidden', !isPembeli);
    if (isAdmin) {
      if (subtitle) subtitle.textContent = 'ADMIN // COMMAND CENTER';
      document.getElementById('admin-welcome').textContent = `Logged in as ${currentUser.nama} (${currentUser.email}) · Kode Akses: ${currentUser.kodeAkses || 'ADMIN'}`;
      window.scrollTo(0, 0);
      initAdminPickerMap();
      renderAdminAll();
      loadAdminPromos();
    } else {
      if (subtitle) subtitle.textContent = 'LIVE // INDONESIAN STAGES';
      if (currentUser.latitude) userCoords = { city: currentUser.kota || 'Domisili', lat: currentUser.latitude, lon: currentUser.longitude };
      setTimeout(() => { resizeCanvas(); if (map) map.invalidateSize(); }, 200);
    }
  } else {
    btn.textContent = 'Sign In';
    ordersBtn.classList.add('hidden');
    if (subtitle) subtitle.textContent = 'LIVE // INDONESIAN STAGES';
    setTimeout(() => { resizeCanvas(); if (map) map.invalidateSize(); }, 200);
  }
}

function handleNavAuthClick() {
  if (currentUser) {
    document.getElementById('logout-msg').textContent = `Are you sure you want to log out from ${currentUser.nama} (${currentUser.role})?`;
    document.getElementById('logout-modal').classList.remove('hidden');
    lockScroll();
    return;
  }
  openAuthModal('login');
}
function closeLogoutModal() {
  document.getElementById('logout-modal').classList.add('hidden');
  unlockScroll();
}
function confirmLogout() {
  stopQrScanner();
  fetch(`${API_BASE}/api/logout`, { method: 'POST' }).catch(() => {});
  currentUser = null;
  window.__GIGSHUB_SESSION_USER__ = null;
  localStorage.removeItem('gigshub_user');
  const le = document.getElementById('login-email');
  const lp = document.getElementById('login-pass');
  const af = document.getElementById('auth-feedback');
  const fe = document.getElementById('forgot-email');
  if (le) le.value = '';
  if (lp) lp.value = '';
  if (af) af.textContent = '';
  if (fe) fe.value = '';
  closeLogoutModal();
  syncUserUI();
  loadConcerts();
  loadPublicPromos();
}

function openAuthModal(tab) {
  const m = document.getElementById('auth-modal');
  switchAuthTab(tab || 'login');
  m.classList.remove('hidden');
  lockScroll();
  requestAnimationFrame(() => m.classList.add('auth-open'));
}
function closeAuthModal() {
  const m = document.getElementById('auth-modal');
  m.classList.remove('auth-open');
  setTimeout(() => { m.classList.add('hidden'); unlockScroll(); }, 280);
}
function switchAuthTab(mode) {
  const isLogin = mode === 'login';
  const isReg = mode === 'register';
  const isForgot = mode === 'forgot';
  document.getElementById('form-login').classList.toggle('hidden', !isLogin);
  document.getElementById('form-register').classList.toggle('hidden', !isReg);
  document.getElementById('form-forgot')?.classList.toggle('hidden', !isForgot);
  document.getElementById('tab-login').className = isLogin ? 'px-4 py-2 font-mono-tech text-xs uppercase tracking-wider bg-[#f5f3ee] text-[#080808] ease-out-expo' : 'px-4 py-2 font-mono-tech text-xs uppercase tracking-wider text-[#92928f] hover:text-[#f5f3ee] ease-out-expo';
  document.getElementById('tab-register').className = isReg ? 'px-4 py-2 font-mono-tech text-xs uppercase tracking-wider bg-[#f5f3ee] text-[#080808] ease-out-expo' : 'px-4 py-2 font-mono-tech text-xs uppercase tracking-wider text-[#92928f] hover:text-[#f5f3ee] ease-out-expo';
  document.getElementById('auth-side-title').innerHTML = isLogin ? 'STEP INTO<br/>THE STAGE.' : (isReg ? 'JOIN THE<br/>FRONT ROW.' : 'RESET YOUR<br/>PASS.');

  if (isForgot) {
    const loginEmail = document.getElementById('login-email')?.value.trim();
    const fe = document.getElementById('forgot-email');
    if (fe && loginEmail && !fe.value) fe.value = loginEmail;
    document.getElementById('forgot-step-1')?.classList.remove('hidden');
    document.getElementById('forgot-step-2')?.classList.add('hidden');
    document.getElementById('forgot-register-cta')?.classList.add('hidden');
    const ffb = document.getElementById('forgot-feedback');
    if (ffb) ffb.textContent = '';
    const rfb = document.getElementById('forgot-reset-feedback');
    if (rfb) rfb.textContent = '';
  }
}

async function submitForgotRequest() {
  const email = document.getElementById('forgot-email').value.trim();
  const fb = document.getElementById('forgot-feedback');
  const regCta = document.getElementById('forgot-register-cta');
  regCta.classList.add('hidden');
  fb.className = 'font-mono-tech text-xs text-[#92928f]';
  fb.textContent = 'Memeriksa email di database...';

  try {
    const res = await fetch(`${API_BASE}/api/forgot-password/request`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email })
    });
    const data = await res.json();
    if (!data.ok) {
      fb.className = 'font-mono-tech text-xs text-[#ea4c9b]';
      fb.textContent = data.message || 'Gagal memproses permintaan.';
      if (data.notRegistered) {
        regCta.classList.remove('hidden');
      }
      return;
    }

    document.getElementById('forgot-step-1').classList.add('hidden');
    document.getElementById('forgot-step-2').classList.remove('hidden');
    document.getElementById('forgot-otp').value = '';
    document.getElementById('forgot-newpass').value = '';
    document.getElementById('forgot-confirmpass').value = '';
    document.getElementById('forgot-otp-banner').innerHTML = data.emailSent
      ? `Kode OTP 6 digit telah dikirim ke <strong>${email}</strong>. Cek Inbox atau folder Spam kamu (berlaku 10 menit).`
      : `Akun <strong>${data.nama || email}</strong> ditemukan! Kode OTP Reset (Mode Lokal): <strong class="text-sm tracking-widest text-[#f5f3ee] bg-[#080808] px-2 py-0.5 ml-1">${data.demoOtp}</strong>`;
  } catch (e) {
    fb.className = 'font-mono-tech text-xs text-[#ea4c9b]';
    fb.textContent = 'Gagal terhubung ke server.';
  }
}

async function submitForgotReset() {
  const email = document.getElementById('forgot-email').value.trim();
  const otp = document.getElementById('forgot-otp').value.trim();
  const newPassword = document.getElementById('forgot-newpass').value;
  const confirmPassword = document.getElementById('forgot-confirmpass').value;
  const fb = document.getElementById('forgot-reset-feedback');

  if (newPassword.length < 6) {
    fb.className = 'font-mono-tech text-xs text-[#ea4c9b]';
    fb.textContent = 'Password baru minimal 6 karakter.';
    return;
  }
  if (newPassword !== confirmPassword) {
    fb.className = 'font-mono-tech text-xs text-[#ea4c9b]';
    fb.textContent = 'Konfirmasi password baru tidak cocok.';
    return;
  }

  fb.className = 'font-mono-tech text-xs text-[#92928f]';
  fb.textContent = 'Menyimpan password baru...';

  try {
    const res = await fetch(`${API_BASE}/api/forgot-password/reset`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, otp, newPassword })
    });
    const data = await res.json();
    if (!data.ok) {
      fb.className = 'font-mono-tech text-xs text-[#ea4c9b]';
      fb.textContent = data.message || 'Gagal reset password.';
      return;
    }
    switchAuthTab('login');
    document.getElementById('login-email').value = email;
    document.getElementById('login-pass').value = '';
    const lfb = document.getElementById('auth-feedback');
    lfb.className = 'font-mono-tech text-xs text-[#59bf83]';
    lfb.textContent = data.message;
  } catch (e) {
    fb.className = 'font-mono-tech text-xs text-[#ea4c9b]';
    fb.textContent = 'Gagal terhubung ke server.';
  }
}

function goRegisterFromForgot() {
  const email = document.getElementById('forgot-email').value.trim();
  switchAuthTab('register');
  const regEmail = document.getElementById('reg-email');
  if (regEmail && email) regEmail.value = email;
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
  const res = await fetch(`${API_BASE}/api/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password })
  });
  const data = await res.json();
  if (!data.ok) { fb.className = 'font-mono-tech text-xs text-[#ea4c9b]'; fb.textContent = data.message || 'Login gagal.'; return; }
  currentUser = data.user;
  localStorage.setItem('gigshub_user', JSON.stringify(currentUser));
  document.getElementById('login-pass').value = '';
  fb.textContent = '';
  closeAuthModal();
  syncUserUI();
  loadConcerts();
  loadPublicPromos();
}

function resetRegisterForm() {
  document.getElementById('reg-nama').value = '';
  document.getElementById('reg-email').value = '';
  document.getElementById('reg-pass').value = '';
  document.getElementById('reg-kode').value = '';
  document.getElementById('reg-feedback').textContent = '';
  setRegRole('PEMBELI');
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
  const res = await fetch(`${API_BASE}/api/register`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  const data = await res.json();
  if (!data.ok) { fb.className = 'font-mono-tech text-xs text-[#ea4c9b]'; fb.textContent = data.message; return; }
  resetRegisterForm();
  switchAuthTab('login');
  document.getElementById('login-email').value = payload.email;
  document.getElementById('login-pass').value = '';
  const lfb = document.getElementById('auth-feedback');
  lfb.className = 'font-mono-tech text-xs text-[#59bf83]';
  lfb.textContent = data.message;
}

// ==================== 7. CHECKOUT, MY TICKETS & QR CODE GENERATOR ====================
function renderQrInto(containerId, text) {
  const box = document.getElementById(containerId);
  if (!box) return;
  box.innerHTML = '';
  if (typeof QRCode !== 'undefined' && text) {
    new QRCode(box, { text, width: 170, height: 170, colorDark: '#080808', colorLight: '#ffffff', correctLevel: QRCode.CorrectLevel.H });
  } else {
    box.innerHTML = `<div class="font-mono-tech text-xs p-4">${text}</div>`;
  }
}

let midtransReady = false;
let pendingOrderId = '';
let pendingSnapToken = '';
let pendingPollTimer = null;

async function initMidtransConfig() {
  try {
    const res = await fetch(`${API_BASE}/api/config`);
    const cfg = await res.json();
    if (!cfg.midtransEnabled || !cfg.midtransClientKey) return;

    if (!document.getElementById('midtrans-snap-script')) {
      const s = document.createElement('script');
      s.id = 'midtrans-snap-script';
      s.src = cfg.midtransSnapUrl;
      s.setAttribute('data-client-key', cfg.midtransClientKey);
      s.onload = () => { midtransReady = true; };
      document.head.appendChild(s);
    } else {
      midtransReady = true;
    }
  } catch (e) {
    console.warn('Gagal memuat config Midtrans:', e);
  }
}

function stopPendingPoll() {
  if (pendingPollTimer) {
    clearInterval(pendingPollTimer);
    pendingPollTimer = null;
  }
}

function startPendingPoll() {
  stopPendingPoll();
  pendingPollTimer = setInterval(() => {
    if (pendingOrderId) verifyPendingPayment(false);
  }, 4000);
}

function showEticketResult(data, qtyLabel) {
  stopPendingPoll();
  document.getElementById('et-ref').textContent = data.referensi || data.idPesanan;
  document.getElementById('et-konser').textContent = qtyLabel ? `${data.konser} (${qtyLabel})` : data.konser;
  document.getElementById('et-fasilitas').textContent = data.fasilitas;
  document.getElementById('et-code').textContent = data.kodeEticket;
  renderQrInto('et-qr-box', data.kodeEticket);
  document.getElementById('d-step-checkout').classList.add('hidden');
  document.getElementById('d-step-pending').classList.add('hidden');
  document.getElementById('d-step-eticket').classList.remove('hidden');
  loadConcerts();
  loadPublicPromos();
}

function openCheckoutDrawer(concertId) {
  if (currentUser && currentUser.role === 'ADMIN') return; // Admin tidak boleh beli tiket
  stopPendingPoll();
  pendingOrderId = '';
  pendingSnapToken = '';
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
  document.getElementById('d-step-pending').classList.add('hidden');
  document.getElementById('d-step-eticket').classList.add('hidden');
  renderTicketOptions(); renderCheckoutPromoChips(); updateTotals();
  openDrawer('checkout-drawer');
}

function renderCheckoutPromoChips() {
  const box = document.getElementById('d-promo-chips');
  if (!box || !activeConcert) return;
  const matching = publicPromos.filter(p => !p.idKonser || p.idKonser === activeConcert.id);
  if (!matching.length) {
    box.innerHTML = '';
    return;
  }
  box.innerHTML = matching.map(p => {
    const label = p.jenis === 'EARLY_BIRD' ? `${Math.round(p.nilai * 100)}%` : formatRp(p.nilai);
    return `<button type="button" onclick="quickApplyPromo('${p.kode}')" class="px-2 py-1 border border-[#59bf83]/60 bg-[#59bf83]/10 text-[#59bf83] hover:bg-[#59bf83] hover:text-[#080808] font-mono-tech text-[10px] uppercase ease-out-expo">${p.kode} (${label})</button>`;
  }).join('');
}

function quickApplyPromo(kode) {
  const input = document.getElementById('d-promo');
  if (input) input.value = kode;
  applyPromo();
}

function openDrawer(id) {
  const d = document.getElementById(id);
  d.classList.remove('hidden');
  lockScroll();
  requestAnimationFrame(() => d.classList.add('drawer-open'));
}
function closeDrawer(id) {
  if (id === 'checkout-drawer') stopPendingPoll();
  const d = document.getElementById(id);
  d.classList.remove('drawer-open');
  setTimeout(() => { d.classList.add('hidden'); unlockScroll(); }, 350);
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
function pickTicket(id) {
  activeTicket = activeConcert.tickets.find(t => t.id === id);
  const maxQ = Math.max(1, activeTicket.sisaKuota || 1);
  if (qty > maxQ) qty = maxQ;
  const qtyEl = document.getElementById('d-qty');
  if (qtyEl) { qtyEl.max = maxQ; qtyEl.value = qty; }
  activeDiscount = 0; activePromoKode = '';
  renderTicketOptions(); updateTotals();
}
function changeQty(d) {
  const maxQ = Math.max(1, activeTicket.sisaKuota || 1);
  qty = Math.max(1, Math.min(maxQ, qty + d));
  const qtyEl = document.getElementById('d-qty');
  if (qtyEl) qtyEl.value = qty;
  activeDiscount = 0; updateTotals();
}
function onQtyInput(val) {
  const parsed = parseInt(val, 10);
  if (isNaN(parsed)) return;
  const maxQ = Math.max(1, activeTicket.sisaKuota || 1);
  qty = Math.max(1, Math.min(maxQ, parsed));
  if (parsed > maxQ) document.getElementById('d-qty').value = maxQ;
  activeDiscount = 0;
  updateTotals();
}
function onQtyBlur(input) {
  const maxQ = Math.max(1, activeTicket.sisaKuota || 1);
  const parsed = parseInt(input.value, 10);
  qty = isNaN(parsed) || parsed < 1 ? 1 : Math.min(maxQ, parsed);
  input.value = qty;
  updateTotals();
}

async function applyPromo() {
  const kode = document.getElementById('d-promo').value.trim().toUpperCase();
  const msg = document.getElementById('d-promo-msg');
  const res = await fetch(`${API_BASE}/api/promo/validate`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ kode, idKonser: activeConcert.id, qty, subtotal: activeTicket.harga * qty })
  });
  const data = await res.json();
  if (data.valid) { activePromoKode = data.kode; activeDiscount = data.diskon; msg.className = 'font-mono-tech text-[11px] mt-1 text-[#59bf83]'; msg.textContent = data.deskripsi; }
  else { activePromoKode = ''; activeDiscount = 0; msg.className = 'font-mono-tech text-[11px] mt-1 text-[#ea4c9b]'; msg.textContent = data.message; }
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
  const payBtn = document.getElementById('d-pay-btn');
  if (!currentUser || currentUser.role !== 'PEMBELI') {
    errEl.textContent = 'Silakan Sign In / Register sebagai Pembeli terlebih dahulu.';
    openAuthModal('login');
    return;
  }
  errEl.className = 'font-mono-tech text-xs text-[#a6a6a3]';
  errEl.textContent = 'Menghubungkan ke Midtrans...';
  if (payBtn) payBtn.disabled = true;

  try {
    const res = await fetch(`${API_BASE}/api/checkout`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: currentUser.id, ticketId: activeTicket.id, qty, kodePromo: activePromoKode })
    });
    const data = await res.json();
    if (!data.ok) {
      errEl.className = 'font-mono-tech text-xs text-[#ea4c9b]';
      errEl.textContent = data.message || 'Gagal membuat transaksi.';
      return;
    }

    // Jika gratis (promo 100%) langsung tampilkan E-Ticket
    if (data.status === 'LUNAS' && data.kodeEticket) {
      showEticketResult(data, `${qty}x ${activeTicket.kategori}`);
      return;
    }

    // Alur Midtrans Snap (PENDING -> Popup -> Verify -> LUNAS)
    pendingOrderId = data.idPesanan;
    pendingSnapToken = data.snapToken;
    document.getElementById('pend-order-id').textContent = data.idPesanan;
    document.getElementById('pend-konser').textContent = `${data.konser} (${qty}x ${activeTicket.kategori})`;
    document.getElementById('pend-total').textContent = formatRp(data.totalAkhir);
    document.getElementById('pend-status-msg').textContent = 'Popup Midtrans dibuka. Selesaikan pembayaran lalu E-Ticket QR akan terbit otomatis.';
    document.getElementById('d-step-checkout').classList.add('hidden');
    document.getElementById('d-step-pending').classList.remove('hidden');
    loadConcerts();
    startPendingPoll();
    reopenMidtransSnap();
  } catch (e) {
    errEl.className = 'font-mono-tech text-xs text-[#ea4c9b]';
    errEl.textContent = 'Koneksi ke server gagal.';
  } finally {
    if (payBtn) payBtn.disabled = false;
  }
}

function reopenMidtransSnap(customToken, customOrderId) {
  const token = customToken || pendingSnapToken;
  const orderId = customOrderId || pendingOrderId;
  if (!token) return;
  if (typeof window.snap === 'undefined') {
    alert('Script Midtrans Snap belum termuat. Cek koneksi internet lalu refresh halaman.');
    return;
  }
  window.snap.pay(token, {
    onSuccess: function () {
      if (orderId) verifyOrderStatusById(orderId, !customToken);
    },
    onPending: function () {
      const msg = document.getElementById('pend-status-msg');
      if (msg && !customToken) msg.textContent = 'Instruksi pembayaran dibuat! Selesaikan pembayaran dalam 10 menit, status akan otomatis menjadi LUNAS.';
    },
    onError: function () {
      const msg = document.getElementById('pend-status-msg');
      if (msg && !customToken) msg.textContent = 'Terjadi kendala saat pembayaran di Midtrans. Coba buka popup lagi atau cek status.';
    },
    onClose: function () {
      if (orderId) verifyOrderStatusById(orderId, !customToken);
    }
  });
}

async function verifyPendingPayment(manualClick) {
  if (!pendingOrderId) return;
  await verifyOrderStatusById(pendingOrderId, true, manualClick);
}

async function verifyOrderStatusById(orderId, inCheckoutDrawer, manualClick) {
  const msg = document.getElementById('pend-status-msg');
  if (inCheckoutDrawer && manualClick && msg) {
    msg.textContent = 'Mengecek status pembayaran ke Midtrans...';
  }
  try {
    const res = await fetch(`${API_BASE}/api/payment/verify?orderId=${encodeURIComponent(orderId)}`);
    const data = await res.json();
    if (!data.ok) {
      if (inCheckoutDrawer && manualClick && msg) msg.textContent = data.message || 'Gagal cek status.';
      return;
    }
    if (data.status === 'LUNAS' && data.kodeEticket) {
      if (inCheckoutDrawer) {
        showEticketResult(data, activeTicket ? `${qty}x ${activeTicket.kategori}` : '');
      } else {
        await openOrdersDrawer();
        loadConcerts();
      }
      return;
    }
    if (data.status === 'DIBATALKAN') {
      stopPendingPoll();
      if (inCheckoutDrawer && msg) msg.textContent = data.message;
      loadConcerts();
      if (!inCheckoutDrawer) await openOrdersDrawer();
      return;
    }
    if (inCheckoutDrawer && manualClick && msg) {
      msg.textContent = data.message || 'Status masih PENDING. Selesaikan pembayaran terlebih dahulu.';
    } else if (!inCheckoutDrawer && manualClick) {
      alert(data.message || 'Status masih PENDING.');
    }
  } catch (e) {
    if (inCheckoutDrawer && manualClick && msg) msg.textContent = 'Gagal menghubungi server untuk verifikasi.';
  }
}

async function openOrdersDrawer() {
  if (!currentUser) return;
  openDrawer('orders-drawer');
  const box = document.getElementById('orders-list');
  box.innerHTML = `<div class="font-mono-tech text-xs text-[#92928f]">Memuat tiket kamu...</div>`;
  const res = await fetch(`${API_BASE}/api/orders?userId=${encodeURIComponent(currentUser.id)}`);
  userOrders = await res.json();
  if (!userOrders.length) { box.innerHTML = `<div class="font-mono-tech text-xs text-[#92928f]">Belum ada pesanan tiket.</div>`; return; }

  box.innerHTML = userOrders.map((o, idx) => {
    const isLunas = o.status === 'LUNAS';
    const isPending = o.status === 'PENDING';
    const statusColor = isLunas ? 'text-[#59bf83]' : (isPending ? 'text-[#ffb547]' : 'text-[#ea4c9b]');
    return `
    <div class="w-full text-left border border-[#232323] ${isLunas ? 'hover:border-[#59bf83]' : ''} bg-[#080808] p-4 space-y-2.5 ease-out-expo">
      <div class="flex justify-between font-mono-tech text-xs">
        <span class="text-[#5487f5]">${o.idPesanan}</span>
        <span class="${statusColor}">${o.status} ${o.sudahCheckin ? '· CHECKED IN' : ''}</span>
      </div>
      <div class="font-display text-xl">${o.konser} (${o.jumlah}x)</div>
      <div class="font-mono-tech text-[11px] text-[#a6a6a3]">${o.fasilitas} · ${formatRp(o.totalAkhir)}</div>
      ${o.kodeEticket ? `
        <button onclick="openQrTicketModal(${idx})" class="w-full flex items-center justify-between p-2.5 bg-[#121212] border border-[#232323] hover:border-[#59bf83] font-mono-tech text-xs text-[#59bf83]">
          <span>E-TICKET: ${o.kodeEticket}</span><span class="text-[10px] text-[#f5f3ee] underline">BUKA QR &rarr;</span>
        </button>` : ''}
      ${isPending ? `
        <div class="grid grid-cols-2 gap-2 pt-1">
          ${o.snapToken ? `<button onclick="reopenMidtransSnap('${o.snapToken}', '${o.idPesanan}')" class="py-2 bg-[#5487f5] text-[#080808] font-mono-tech text-[11px] uppercase font-bold hover:bg-[#f5f3ee]">Lanjut Bayar</button>` : ''}
          <button onclick="verifyOrderStatusById('${o.idPesanan}', false, true)" class="py-2 border border-[#ffb547] text-[#ffb547] font-mono-tech text-[11px] uppercase hover:bg-[#ffb547] hover:text-[#080808]">Cek Status</button>
        </div>` : ''}
    </div>`;
  }).join('');
}

function openQrTicketModal(idx) {
  const o = userOrders[idx];
  if (!o || !o.kodeEticket) return;
  document.getElementById('qt-status').textContent = o.sudahCheckin ? 'SUDAH CHECK-IN' : 'LIVE QR PASS · LUNAS';
  document.getElementById('qt-order-id').textContent = `${o.idPesanan} // ${o.tiketId}`;
  document.getElementById('qt-konser').textContent = `${o.konser} (${o.jumlah}x)`;
  document.getElementById('qt-fasilitas').textContent = `${o.fasilitas} · ${formatRp(o.totalAkhir)}`;
  document.getElementById('qt-code').textContent = o.kodeEticket;
  renderQrInto('qt-qr-box', o.kodeEticket);
  document.getElementById('qr-ticket-modal').classList.remove('hidden');
  lockScroll();
}
function closeQrTicketModal() {
  document.getElementById('qr-ticket-modal').classList.add('hidden');
  unlockScroll();
}

// ==================== 8. ADMIN COMMAND CENTER (MAP PICKER, CRUD, QR SCANNER) ====================
let adminMap = null, adminMarker = null, qrScanner = null;

function switchAdminTab(tab) {
  ['concerts', 'tickets', 'promos', 'checkin'].forEach(t => {
    const panel = document.getElementById('admin-tab-' + t);
    if (panel) {
      panel.classList.toggle('hidden', t !== tab);
      panel.classList.toggle('grid', t === tab);
    }
  });
  document.querySelectorAll('.admin-tab-btn').forEach(b => {
    const active = b.dataset.tab === tab;
    b.className = active
      ? 'admin-tab-btn font-mono-tech text-xs uppercase px-4 py-2.5 border border-[#f5f3ee] bg-[#f5f3ee] text-[#080808]'
      : 'admin-tab-btn font-mono-tech text-xs uppercase px-4 py-2.5 border border-[#232323] text-[#a6a6a3] hover:border-[#f5f3ee]';
  });
  if (tab === 'concerts' && adminMap) setTimeout(() => adminMap.invalidateSize(), 150);
  if (tab !== 'checkin') stopQrScanner();
  if (tab === 'tickets') renderAdminTickets();
  if (tab === 'promos') loadAdminPromos();
}

function initAdminPickerMap() {
  if (typeof L === 'undefined' || adminMap) {
    if (adminMap) setTimeout(() => adminMap.invalidateSize(), 200);
    return;
  }
  adminMap = L.map('admin-picker-map').setView([-6.9175, 107.6191], 10);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution: '&copy; OSM', maxZoom: 19 }).addTo(adminMap);
  adminMarker = L.marker([-6.9175, 107.6191]).addTo(adminMap);

  adminMap.on('click', (e) => {
    const lat = e.latlng.lat.toFixed(5);
    const lon = e.latlng.lng.toFixed(5);
    setAdminCoords(lat, lon);
    reverseGeocodeAdminPin(lat, lon);
  });
  setTimeout(() => adminMap.invalidateSize(), 300);
}

async function reverseGeocodeAdminPin(lat, lon) {
  const statusEl = document.getElementById('ac-geo-status');
  if (statusEl) statusEl.textContent = 'Mengambil alamat dari peta...';
  try {
    const res = await fetch(`https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat}&lon=${lon}&accept-language=id`);
    const data = await res.json();
    if (data && data.address) {
      const addr = data.address;
      const city = addr.city || addr.town || addr.county || addr.municipality || addr.state_district || addr.state || '';
      const cleanCity = city.replace(/^(Kota|Kabupaten)\s+/i, '').trim();
      const parts = [addr.amenity || addr.building || addr.leisure || addr.tourism, addr.road, addr.suburb || addr.village].filter(Boolean);
      const venueText = parts.length ? parts.join(', ') : (data.display_name || '').split(',').slice(0, 3).join(', ');
      if (cleanCity) document.getElementById('ac-kota').value = cleanCity;
      if (venueText) document.getElementById('ac-venue').value = venueText;
      if (statusEl) statusEl.textContent = 'Alamat sinkron dengan peta ✓';
    } else if (statusEl) {
      statusEl.textContent = '';
    }
  } catch (e) {
    if (statusEl) statusEl.textContent = '';
  }
}

async function geocodeVenueAddress() {
  const venue = document.getElementById('ac-venue').value.trim();
  const kota = document.getElementById('ac-kota').value.trim();
  const statusEl = document.getElementById('ac-geo-status');
  const q = [venue, kota, 'Indonesia'].filter(Boolean).join(', ');
  if (!venue && !kota) return;
  if (statusEl) statusEl.textContent = 'Mencari titik lokasi di peta...';
  try {
    const res = await fetch(`https://nominatim.openstreetmap.org/search?format=json&limit=1&q=${encodeURIComponent(q)}`);
    const results = await res.json();
    if (results && results.length > 0) {
      const lat = parseFloat(results[0].lat).toFixed(5);
      const lon = parseFloat(results[0].lon).toFixed(5);
      setAdminCoords(lat, lon);
      if (adminMap) adminMap.setView([lat, lon], 15);
      if (statusEl) statusEl.textContent = 'Pin peta ditemukan ✓';
    } else if (statusEl) {
      statusEl.textContent = 'Lokasi tidak ditemukan, klik peta manual.';
    }
  } catch (e) {
    if (statusEl) statusEl.textContent = 'Gagal mencari lokasi.';
  }
}

function setAdminCoords(lat, lon) {
  document.getElementById('ac-lat').value = lat;
  document.getElementById('ac-lon').value = lon;
  document.getElementById('ac-coords-preview').textContent = `${lat}, ${lon}`;
  if (adminMarker && adminMap) {
    adminMarker.setLatLng([lat, lon]);
    adminMap.panTo([lat, lon]);
  }
}

function renderAdminAll() {
  // 1. Concert list
  const listEl = document.getElementById('admin-concert-list');
  if (listEl) {
    listEl.innerHTML = concerts.map(c => `
      <div class="border border-[#232323] bg-[#101010] p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <div class="font-mono-tech text-[11px] text-[#5487f5]">${c.id} · ${c.tanggal} · ${c.kota}</div>
          <div class="font-display text-xl mt-0.5">${c.nama}</div>
          <div class="font-mono-tech text-[11px] text-[#a6a6a3]">${c.artis} — ${c.venue}</div>
        </div>
        <div class="flex gap-2 shrink-0">
          <button onclick="editAdminConcert('${c.id}')" class="px-3 py-1.5 border border-[#5487f5] text-[#5487f5] font-mono-tech text-[11px] uppercase hover:bg-[#5487f5] hover:text-[#080808]">Edit</button>
          <button onclick="deleteAdminConcert('${c.id}')" class="px-3 py-1.5 border border-[#ea4c9b] text-[#ea4c9b] font-mono-tech text-[11px] uppercase hover:bg-[#ea4c9b] hover:text-[#080808]">Hapus</button>
        </div>
      </div>`).join('');
  }

  // 2. Populate Concert dropdowns for Ticket & Promo tabs
  const ticketSel = document.getElementById('at-konser');
  const promoSel = document.getElementById('ap-konser');
  if (ticketSel) {
    const prev = ticketSel.value;
    ticketSel.innerHTML = concerts.map(c => `<option value="${c.id}">[${c.id}] ${c.nama}</option>`).join('');
    if (prev) ticketSel.value = prev;
  }
  if (promoSel) {
    promoSel.innerHTML = `<option value="">Semua Konser</option>` + concerts.map(c => `<option value="${c.id}">[${c.id}] ${c.nama}</option>`).join('');
  }
  renderAdminTickets();
}

function editAdminConcert(id) {
  const c = concerts.find(x => x.id === id);
  if (!c) return;
  document.getElementById('ac-id').value = c.id;
  document.getElementById('ac-nama').value = c.nama;
  document.getElementById('ac-artis').value = c.artis;
  document.getElementById('ac-tgl').value = c.tanggal;
  document.getElementById('ac-kota').value = c.kota;
  document.getElementById('ac-venue').value = c.venue;
  setAdminCoords(c.latitude, c.longitude);
  document.getElementById('ac-form-title').textContent = `EDIT KONSER (${c.id})`;
  document.getElementById('ac-cancel-edit').classList.remove('hidden');
}
function resetConcertForm() {
  document.getElementById('ac-id').value = '';
  document.getElementById('ac-nama').value = '';
  document.getElementById('ac-artis').value = '';
  document.getElementById('ac-kota').value = '';
  document.getElementById('ac-venue').value = '';
  document.getElementById('ac-form-title').textContent = 'TAMBAH KONSER BARU';
  document.getElementById('ac-cancel-edit').classList.add('hidden');
}

async function submitAdminConcert() {
  const id = document.getElementById('ac-id').value.trim();
  const msg = document.getElementById('adm-concert-msg');
  const res = await fetch(`${API_BASE}/api/admin/concerts`, {
    method: id ? 'PUT' : 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      id, nama: document.getElementById('ac-nama').value.trim(),
      artis: document.getElementById('ac-artis').value.trim(),
      tanggal: document.getElementById('ac-tgl').value,
      kota: document.getElementById('ac-kota').value.trim(),
      venue: document.getElementById('ac-venue').value.trim(),
      latitude: document.getElementById('ac-lat').value,
      longitude: document.getElementById('ac-lon').value
    })
  });
  const data = await res.json();
  msg.className = 'font-mono-tech text-xs ' + (data.ok ? 'text-[#59bf83]' : 'text-[#ea4c9b]');
  msg.textContent = data.message;
  if (data.ok) { resetConcertForm(); loadConcerts(); }
}

async function deleteAdminConcert(id) {
  if (!confirm(`Hapus konser ${id}?`)) return;
  const res = await fetch(`${API_BASE}/api/admin/concerts?id=${encodeURIComponent(id)}`, { method: 'DELETE' });
  const data = await res.json();
  alert(data.message);
  if (data.ok) loadConcerts();
}

// --- ADMIN TICKETS ---
function toggleTicketCategoryFields() {
  const isVip = document.getElementById('at-kategori').value === 'VIP';
  document.getElementById('at-vip-fields').classList.toggle('hidden', !isVip);
  document.getElementById('at-fest-field').classList.toggle('hidden', isVip);
}
function renderAdminTickets() {
  const idKonser = document.getElementById('at-konser')?.value;
  const c = concerts.find(x => x.id === idKonser);
  const box = document.getElementById('admin-ticket-list');
  if (!box) return;
  if (!c || !c.tickets.length) { box.innerHTML = `<div class="font-mono-tech text-xs text-[#92928f]">Belum ada tiket untuk konser ini.</div>`; return; }
  box.innerHTML = c.tickets.map(t => `
    <div class="border border-[#232323] bg-[#101010] p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
      <div>
        <div class="font-mono-tech text-[11px] text-[#ea4c9b]">${t.id} · ${t.kategori}</div>
        <div class="font-display text-xl">${formatRp(t.harga)} <span class="font-mono-tech text-xs ${t.sisaKuota > 0 ? 'text-[#59bf83]' : 'text-[#ea4c9b]'}">(Sisa ${t.sisaKuota}/${t.kuotaMaksimal})</span></div>
        <div class="font-mono-tech text-[11px] text-[#a6a6a3]">${t.fasilitas}</div>
      </div>
      <div class="flex gap-2 shrink-0">
        <button onclick="editAdminTicket('${t.id}')" class="px-3 py-1.5 border border-[#5487f5] text-[#5487f5] font-mono-tech text-[11px] uppercase hover:bg-[#5487f5] hover:text-[#080808]">Edit / Restock</button>
        <button onclick="deleteAdminTicket('${t.id}')" class="px-3 py-1.5 border border-[#ea4c9b] text-[#ea4c9b] font-mono-tech text-[11px] uppercase hover:bg-[#ea4c9b] hover:text-[#080808]">Hapus</button>
      </div>
    </div>`).join('');
}
function editAdminTicket(idTiket) {
  const idKonser = document.getElementById('at-konser')?.value;
  const c = concerts.find(x => x.id === idKonser);
  const t = c ? c.tickets.find(x => x.id === idTiket) : null;
  if (!t) return;
  document.getElementById('at-id').value = t.id;
  document.getElementById('at-kategori').value = t.kategori;
  toggleTicketCategoryFields();
  document.getElementById('at-harga').value = t.harga;
  document.getElementById('at-kuota').value = t.kuotaMaksimal;
  if (t.kategori === 'VIP') {
    const m = (t.fasilitas || '').match(/Kursi VIP:\s*([^|]+)/i);
    document.getElementById('at-kursi').value = m ? m[1].trim() : 'Blok VIP';
    document.getElementById('at-backstage').checked = (t.fasilitas || '').toLowerCase().includes('backstage');
  } else {
    const m = (t.fasilitas || '').match(/Gate Masuk:\s*(.+)/i);
    document.getElementById('at-gate').value = m ? m[1].trim() : 'Gate 1';
  }
  document.getElementById('at-form-title').textContent = `EDIT / RESTOCK (${t.id})`;
  document.getElementById('at-cancel-edit').classList.remove('hidden');
  const msg = document.getElementById('adm-ticket-msg');
  if (msg) {
    msg.className = 'font-mono-tech text-xs text-[#5487f5]';
    msg.textContent = `Sisa saat ini ${t.sisaKuota}/${t.kuotaMaksimal}. Naikkan Kuota Maksimal untuk menambah stok otomatis.`;
  }
}
function resetTicketForm() {
  document.getElementById('at-id').value = '';
  document.getElementById('at-form-title').textContent = 'TAMBAH TIKET KONSER';
  document.getElementById('at-cancel-edit').classList.add('hidden');
}
async function submitAdminTicket() {
  const idTiket = document.getElementById('at-id').value.trim();
  const msg = document.getElementById('adm-ticket-msg');
  const res = await fetch(`${API_BASE}/api/admin/tickets`, {
    method: idTiket ? 'PUT' : 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      idTiket, idKonser: document.getElementById('at-konser').value,
      kategori: document.getElementById('at-kategori').value,
      harga: document.getElementById('at-harga').value,
      kuota: document.getElementById('at-kuota').value,
      gate: document.getElementById('at-gate').value.trim() || 'Gate 1',
      kursi: document.getElementById('at-kursi').value.trim() || 'Blok VIP',
      backstage: String(document.getElementById('at-backstage').checked)
    })
  });
  const data = await res.json();
  msg.className = 'font-mono-tech text-xs ' + (data.ok ? 'text-[#59bf83]' : 'text-[#ea4c9b]');
  msg.textContent = data.message;
  if (data.ok) { resetTicketForm(); loadConcerts(); }
}
async function deleteAdminTicket(id) {
  if (!confirm(`Hapus tiket ${id}?`)) return;
  const res = await fetch(`${API_BASE}/api/admin/tickets?id=${encodeURIComponent(id)}`, { method: 'DELETE' });
  const data = await res.json();
  alert(data.message);
  if (data.ok) loadConcerts();
}

// --- ADMIN PROMOS ---
async function loadAdminPromos() {
  const res = await fetch(`${API_BASE}/api/admin/promos`);
  promos = await res.json();
  const box = document.getElementById('admin-promo-list');
  if (!box) return;
  box.innerHTML = promos.map(p => `
    <div class="border border-[#232323] bg-[#101010] p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
      <div>
        <div class="font-mono-tech text-xs text-[#ffb547]">${p.kode} · ${p.jenis} (${p.idKonser || 'SEMUA KONSER'})</div>
        <div class="text-sm text-[#f5f3ee] mt-0.5">${p.deskripsi}</div>
        <div class="font-mono-tech text-[11px] ${p.terpakai >= p.maxTiket ? 'text-[#ea4c9b]' : 'text-[#92928f]'}">Terpakai: ${p.terpakai}/${p.maxTiket} · ${p.mulai} s.d. ${p.selesai}</div>
      </div>
      <div class="flex gap-2 shrink-0">
        <button onclick="editAdminPromo('${p.kode}')" class="px-3 py-1.5 border border-[#ffb547] text-[#ffb547] font-mono-tech text-[11px] uppercase hover:bg-[#ffb547] hover:text-[#080808]">Edit / Kuota</button>
        <button onclick="deleteAdminPromo('${p.kode}')" class="px-3 py-1.5 border border-[#ea4c9b] text-[#ea4c9b] font-mono-tech text-[11px] uppercase hover:bg-[#ea4c9b] hover:text-[#080808]">Hapus</button>
      </div>
    </div>`).join('');
}
function editAdminPromo(kode) {
  const p = promos.find(x => x.kode === kode);
  if (!p) return;
  document.getElementById('ap-is-edit').value = p.kode;
  const kodeEl = document.getElementById('ap-kode');
  kodeEl.value = p.kode;
  kodeEl.readOnly = true;
  document.getElementById('ap-jenis').value = p.jenis;
  document.getElementById('ap-desc').value = p.deskripsi;
  document.getElementById('ap-konser').value = p.idKonser || '';
  document.getElementById('ap-nilai').value = p.nilai;
  document.getElementById('ap-max').value = p.maxTiket;
  document.getElementById('ap-mulai').value = p.mulai;
  document.getElementById('ap-selesai').value = p.selesai;
  document.getElementById('ap-form-title').textContent = `EDIT PROMO (${p.kode})`;
  document.getElementById('ap-cancel-edit').classList.remove('hidden');
  const msg = document.getElementById('adm-promo-msg');
  if (msg) {
    msg.className = 'font-mono-tech text-xs text-[#ffb547]';
    msg.textContent = `Terpakai ${p.terpakai}/${p.maxTiket}. Naikkan Max Kuota atau perpanjang tanggal selesai.`;
  }
}
function resetPromoForm() {
  document.getElementById('ap-is-edit').value = '';
  const kodeEl = document.getElementById('ap-kode');
  kodeEl.value = '';
  kodeEl.readOnly = false;
  document.getElementById('ap-desc').value = '';
  document.getElementById('ap-form-title').textContent = 'BUAT PROMO BARU';
  document.getElementById('ap-cancel-edit').classList.add('hidden');
}
async function submitAdminPromo() {
  const msg = document.getElementById('adm-promo-msg');
  const isEdit = Boolean(document.getElementById('ap-is-edit')?.value);
  const res = await fetch(`${API_BASE}/api/admin/promos`, {
    method: isEdit ? 'PUT' : 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      kode: document.getElementById('ap-kode').value.trim(),
      jenis: document.getElementById('ap-jenis').value,
      deskripsi: document.getElementById('ap-desc').value.trim(),
      idKonser: document.getElementById('ap-konser').value,
      nilai: document.getElementById('ap-nilai').value,
      maxTiket: document.getElementById('ap-max').value,
      mulai: document.getElementById('ap-mulai').value,
      selesai: document.getElementById('ap-selesai').value
    })
  });
  const data = await res.json();
  msg.className = 'font-mono-tech text-xs ' + (data.ok ? 'text-[#59bf83]' : 'text-[#ea4c9b]');
  msg.textContent = data.message;
  if (data.ok) { resetPromoForm(); loadAdminPromos(); loadPublicPromos(); }
}
async function deleteAdminPromo(kode) {
  if (!confirm(`Hapus promo ${kode}?`)) return;
  const res = await fetch(`${API_BASE}/api/admin/promos?kode=${encodeURIComponent(kode)}`, { method: 'DELETE' });
  const data = await res.json();
  alert(data.message);
  if (data.ok) loadAdminPromos();
}

// --- ADMIN CAMERA QR SCANNER & CHECK-IN ---
function startQrScanner() {
  if (typeof Html5Qrcode === 'undefined') return alert('Library QR Scanner belum termuat.');
  if (qrScanner) return;
  document.getElementById('qr-reader').innerHTML = '';
  qrScanner = new Html5Qrcode('qr-reader');
  qrScanner.start(
    { facingMode: 'environment' },
    { fps: 10, qrbox: { width: 200, height: 200 } },
    (decodedText) => {
      document.getElementById('adm-eticket').value = decodedText.trim();
      submitCheckIn();
      stopQrScanner();
    }
  ).then(() => {
    document.getElementById('btn-start-scan').classList.add('hidden');
    document.getElementById('btn-stop-scan').classList.remove('hidden');
  }).catch((err) => {
    qrScanner = null;
    document.getElementById('adm-checkin-msg').textContent = 'Kamera tidak tersedia / izin ditolak: ' + err;
  });
}
function stopQrScanner() {
  if (!qrScanner) return;
  qrScanner.stop().then(() => { qrScanner.clear(); qrScanner = null; }).catch(() => { qrScanner = null; });
  document.getElementById('btn-start-scan')?.classList.remove('hidden');
  document.getElementById('btn-stop-scan')?.classList.add('hidden');
}
function scanQrFile(input) {
  const file = input.files && input.files[0];
  if (!file || typeof Html5Qrcode === 'undefined') return;
  const scanner = new Html5Qrcode('qr-reader');
  scanner.scanFile(file, true).then((decodedText) => {
    document.getElementById('adm-eticket').value = decodedText.trim();
    submitCheckIn();
  }).catch(() => {
    document.getElementById('adm-checkin-msg').className = 'p-4 border border-[#ea4c9b] bg-[#080808] font-mono-tech text-xs text-[#ea4c9b]';
    document.getElementById('adm-checkin-msg').textContent = 'QR Code tidak terbaca dari gambar tersebut.';
  });
}
async function submitCheckIn() {
  const kodeEticket = document.getElementById('adm-eticket').value.trim();
  const msg = document.getElementById('adm-checkin-msg');
  if (!kodeEticket) return;
  const res = await fetch(`${API_BASE}/api/admin/checkin`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ kodeEticket })
  });
  const data = await res.json();
  msg.className = 'p-4 border bg-[#080808] font-mono-tech text-xs ' + (data.ok ? 'border-[#59bf83] text-[#59bf83]' : 'border-[#ea4c9b] text-[#ea4c9b]');
  msg.textContent = `[${kodeEticket}] ${data.message}`;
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
  const d = Math.floor(diff / 86400000), h = Math.floor((diff % 86400000) / 3600000), m = Math.floor((diff % 3600000) / 60000), s = Math.floor((diff % 60000) / 1000);
  const elD = document.getElementById('cd-days');
  if (elD) {
    elD.textContent = String(d).padStart(2, '0');
    document.getElementById('cd-hours').textContent = String(h).padStart(2, '0');
    document.getElementById('cd-mins').textContent = String(m).padStart(2, '0');
    document.getElementById('cd-secs').textContent = String(s).padStart(2, '0');
  }
  const clock = document.getElementById('et-clock');
  if (clock) clock.textContent = new Date().toTimeString().substring(0, 8);
}, 1000);

let publicPromos = [];
let showAllPromos = false;

async function loadPublicPromos() {
  const el = document.getElementById('public-promo-list');
  if (!el) return;
  try {
    const res = await fetch(`${API_BASE}/api/promos`);
    publicPromos = await res.json();
    renderPublicPromos();
    if (activeConcert) renderCheckoutPromoChips();
  } catch (e) {
    el.innerHTML = `<div class="col-span-full font-mono-tech text-xs text-[#5a5a57]">Gagal memuat daftar promo aktif.</div>`;
  }
}

function renderPublicPromos() {
  const el = document.getElementById('public-promo-list');
  const toggleBox = document.getElementById('public-promo-toggle');
  if (!el) return;

  if (!publicPromos.length) {
    el.innerHTML = `<div class="col-span-full border border-[#c9c9c4] bg-white/60 p-6 font-mono-tech text-xs text-[#5a5a57]">Belum ada kode promo aktif saat ini. Pantau terus untuk drop berikutnya!</div>`;
    if (toggleBox) toggleBox.classList.add('hidden');
    return;
  }

  const visible = showAllPromos ? publicPromos : publicPromos.slice(0, 3);
  el.innerHTML = visible.map((p, idx) => {
    const accent = TRACK_COLORS[idx % TRACK_COLORS.length];
    const badge = p.jenis === 'EARLY_BIRD'
      ? `${Math.round(p.nilai * 100)}% OFF`
      : `${formatRp(p.nilai)} OFF`;
    return `
      <div class="border border-[#080808] bg-white p-5 flex flex-col justify-between gap-4 relative" style="border-left: 6px solid ${accent}">
        <div class="space-y-2">
          <div class="flex items-center justify-between gap-2 font-mono-tech text-[11px]">
            <span class="px-2 py-0.5 bg-[#080808] text-[#f5f3ee] font-bold">${badge}</span>
            <span class="text-[#5a5a57]">SISA ${p.sisaKuota} KUOTA</span>
          </div>
          <div class="font-display text-2xl tracking-tight">${p.kode}</div>
          <p class="text-xs text-[#4a4a47] leading-relaxed">${p.deskripsi || 'Diskon spesial tiket konser GigsHub.'}</p>
          <div class="font-mono-tech text-[10px] text-[#5a5a57] uppercase pt-1">
            ${p.targetKonser} · S/D ${p.selesai || '-'}
          </div>
        </div>
        <button onclick="copyPromoCode('${p.kode}', this)" class="w-full py-2.5 bg-[#080808] text-[#f5f3ee] font-mono-tech text-xs uppercase tracking-widest hover:bg-[#59bf83] hover:text-[#080808] ease-out-expo">
          Copy Code &rarr;
        </button>
      </div>`;
  }).join('');

  if (toggleBox) {
    if (publicPromos.length > 3) {
      const remaining = publicPromos.length - 3;
      toggleBox.classList.remove('hidden');
      toggleBox.innerHTML = `<button onclick="toggleShowAllPromos()" class="px-6 py-3 border border-[#080808] bg-transparent text-[#080808] hover:bg-[#080808] hover:text-[#f5f3ee] font-mono-tech text-xs uppercase tracking-widest ease-out-expo">
        ${showAllPromos ? 'Show Less &uarr;' : `Show All Promos (+${remaining}) &darr;`}
      </button>`;
    } else {
      toggleBox.classList.add('hidden');
    }
  }
}

function toggleShowAllPromos() {
  showAllPromos = !showAllPromos;
  renderPublicPromos();
}

function copyPromoCode(code, btn) {
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(code).catch(() => {});
  }
  const orig = btn.innerHTML;
  btn.textContent = 'COPIED ✓';
  btn.className = 'w-full py-2.5 bg-[#59bf83] text-[#080808] font-mono-tech text-xs uppercase tracking-widest font-bold ease-out-expo';
  setTimeout(() => {
    btn.innerHTML = orig;
    btn.className = 'w-full py-2.5 bg-[#080808] text-[#f5f3ee] font-mono-tech text-xs uppercase tracking-widest hover:bg-[#59bf83] hover:text-[#080808] ease-out-expo';
  }, 1800);
}

// Boot
initMidtransConfig();
syncUserUI();
initMap();
loadConcerts();
loadPublicPromos();
