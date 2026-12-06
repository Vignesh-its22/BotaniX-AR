import * as THREE from 'three';
import {
    DEFAULT_PLANTS, PART_DETAILS, LEARNING_LESSONS, QUIZ_QUESTIONS, FLOWER_CATALOG
} from './data.js';
import {
    buildPlant3D, highlightPlantPart, buildFlower3D, renderFlowerThumbnail
} from './models3d.js';
import { BrowserMarkerDetector } from './marker-detector.js';

const STORAGE_KEY = 'botanix_ar_web_state_v1';

const VIEW_HEADERS = {
    dashboard: ['Dashboard', 'Overview of botanical specimens, 3D models, and learning progress'],
    ar: ['AR Plant Explorer', 'WebRTC webcam marker detection & interactive 3D botanical overlay'],
    'flower-ar': ['AR Flower Placement Studio', 'Overlay and interactively manipulate 10 3D flowers over live webcam & tracked markers'],
    library: ['Plant Library', 'Searchable botanical catalogue linked to 3D models and markers'],
    anatomy: ['Plant Anatomy Explorer', 'Inspect Root, Stem, Leaf, Flower, Fruit, and Seed structures in 3D'],
    learning: ['Learning Centre', 'Guided botanical lessons with diagrams and 3D plant models'],
    quiz: ['Quiz & Assessment', 'Test your botanical knowledge with instant explanations and local score history'],
    reports: ['Reports & Analytics', 'Category breakdown, quiz performance chart, and recent activity log'],
    admin: ['Admin Panel', 'Manage plant records, botanical categories, and marker codes'],
    settings: ['Settings', 'Configure learner profile, AR sensitivity, and 3D defaults']
};

function loadState() {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        if (raw) {
            const parsed = JSON.parse(raw);
            return {
                plants: Array.isArray(parsed.plants) && parsed.plants.length ? parsed.plants : structuredClone(DEFAULT_PLANTS),
                completedLessons: Array.isArray(parsed.completedLessons) ? parsed.completedLessons : [],
                quizHistory: Array.isArray(parsed.quizHistory) ? parsed.quizHistory : [],
                activities: Array.isArray(parsed.activities) ? parsed.activities : [],
                settings: parsed.settings || { learnerName: 'Botany Student', threshold: 0.70, autoRotate3d: true }
            };
        }
    } catch (_) { /* ignore */ }
    return {
        plants: structuredClone(DEFAULT_PLANTS),
        completedLessons: [],
        quizHistory: [],
        activities: ['Initialized BotaniX AR Web Workspace'],
        settings: { learnerName: 'Botany Student', threshold: 0.70, autoRotate3d: true }
    };
}

const state = loadState();
function saveState() {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(state)); } catch (_) { /* ignore */ }
}
function logActivity(msg) {
    const ts = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    state.activities.unshift(`${ts} — ${msg}`);
    if (state.activities.length > 25) state.activities.length = 25;
    saveState();
}

const detector = new BrowserMarkerDetector(() => state.plants);
detector.setConfidenceThreshold(state.settings.threshold);

let activeCleanup = null;
let currentView = 'dashboard';
let selectedPlantForNav = null;
const thumbCache = new Map();

// ---- Reusable Three.js 3D Plant Viewport Helper ----
function mountPlant3DViewport(container, initialModelRef = 'MODEL_HIBISCUS', autoRotateInit = true) {
    container.innerHTML = '';
    container.className = 'viewport-3d-box';

    const renderer = new THREE.WebGLRenderer({ antialias: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.setClearColor(new THREE.Color('#E8F5E9'), 1.0);
    container.appendChild(renderer.domElement);

    const scene = new THREE.Scene();
    scene.add(new THREE.AmbientLight(0xffffff, 0.52));
    const keyLight = new THREE.DirectionalLight(0xfffdf6, 1.05);
    keyLight.position.set(5, 8, 7);
    const fillLight = new THREE.DirectionalLight(0xd8f0dc, 0.35);
    fillLight.position.set(-5, -2, 4);
    scene.add(keyLight, fillLight);

    const camera = new THREE.PerspectiveCamera(35, 1.2, 0.1, 100);
    camera.position.set(0, 0.2, 13.0);

    let plantGroup = buildPlant3D(initialModelRef);
    scene.add(plantGroup);

    let rotY = 0.35, rotX = -0.15, zoom = 13.0, autoRotate = autoRotateInit;
    let dragging = false, lastX = 0, lastY = 0;

    const toolbar = document.createElement('div');
    toolbar.className = 'viewport-toolbar';
    toolbar.innerHTML = `
        <button class="viewport-tool-btn" data-act="rotL">↺</button>
        <button class="viewport-tool-btn" data-act="rotR">↻</button>
        <button class="viewport-tool-btn" data-act="zoomIn">+</button>
        <button class="viewport-tool-btn" data-act="zoomOut">−</button>
        <button class="viewport-tool-btn" data-act="reset">Reset</button>
        <button class="viewport-tool-btn ${autoRotate ? 'active' : ''}" data-act="spin">Spin</button>
    `;
    container.appendChild(toolbar);

    toolbar.addEventListener('click', e => {
        const act = e.target?.dataset?.act;
        if (act === 'rotL') rotY -= 0.4;
        if (act === 'rotR') rotY += 0.4;
        if (act === 'zoomIn') zoom = Math.max(6.5, zoom - 1.4);
        if (act === 'zoomOut') zoom = Math.min(22.0, zoom + 1.4);
        if (act === 'reset') { rotY = 0.35; rotX = -0.15; zoom = 13.0; highlightPlantPart(plantGroup, null); }
        if (act === 'spin') {
            autoRotate = !autoRotate;
            e.target.classList.toggle('active', autoRotate);
        }
    });

    renderer.domElement.addEventListener('pointerdown', e => {
        dragging = true; lastX = e.clientX; lastY = e.clientY;
    });
    window.addEventListener('pointerup', () => { dragging = false; });
    renderer.domElement.addEventListener('pointermove', e => {
        if (!dragging) return;
        rotY += (e.clientX - lastX) * 0.01;
        rotX = Math.max(-1.1, Math.min(1.1, rotX + (e.clientY - lastY) * 0.008));
        lastX = e.clientX; lastY = e.clientY;
    });
    renderer.domElement.addEventListener('wheel', e => {
        e.preventDefault();
        zoom = Math.max(6.5, Math.min(22.0, zoom + (e.deltaY > 0 ? 1.0 : -1.0)));
    }, { passive: false });

    let rafId = 0;
    const resize = () => {
        const w = Math.max(200, container.clientWidth);
        const h = Math.max(200, container.clientHeight);
        renderer.setSize(w, h, false);
        camera.aspect = w / h;
        camera.updateProjectionMatrix();
    };
    const ro = new ResizeObserver(resize);
    ro.observe(container);
    resize();

    const animate = () => {
        rafId = requestAnimationFrame(animate);
        if (autoRotate && !dragging) rotY += 0.007;
        plantGroup.rotation.set(rotX, rotY, 0);
        camera.position.z = zoom;
        renderer.render(scene, camera);
    };
    animate();

    return {
        loadModel(ref) {
            scene.remove(plantGroup);
            plantGroup = buildPlant3D(ref);
            scene.add(plantGroup);
        },
        highlightPart(partType) {
            highlightPlantPart(plantGroup, partType);
        },
        reset() {
            rotY = 0.35; rotX = -0.15; zoom = 13.0;
            highlightPlantPart(plantGroup, null);
        },
        dispose() {
            cancelAnimationFrame(rafId);
            ro.disconnect();
            renderer.dispose();
        }
    };
}

// ---- 2D Botanical Canvas Diagram Helper ----
function draw2DDiagram(canvas, partType) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width, h = canvas.height;
    ctx.fillStyle = '#F4FAF5';
    ctx.fillRect(0, 0, w, h);
    ctx.strokeStyle = '#C8E6C9';
    ctx.lineWidth = 2;
    ctx.strokeRect(1, 1, w - 2, h - 2);
    ctx.fillStyle = '#1B5E20';
    ctx.font = 'bold 13px Segoe UI, sans-serif';

    if (!partType) {
        ctx.fillText('Select Root, Stem, Leaf, Flower, Fruit, or Seed to view labeled diagram', 18, 32);
        return;
    }
    const cx = w * 0.42, cy = h * 0.52;
    if (partType === 'ROOT') {
        ctx.strokeStyle = '#6D4C41'; ctx.lineWidth = 10;
        ctx.beginPath(); ctx.moveTo(cx, 25); ctx.lineTo(cx, h - 25); ctx.stroke();
        ctx.lineWidth = 3;
        ctx.beginPath(); ctx.moveTo(cx, 60); ctx.lineTo(cx - 50, 105); ctx.moveTo(cx, 85); ctx.lineTo(cx + 55, 125); ctx.stroke();
        ctx.fillStyle = '#1B5E20'; ctx.fillText('• Primary Taproot & Root Hairs', cx + 18, 52);
        ctx.fillText('• Lateral Absorptive Roots', cx + 18, 120);
    } else if (partType === 'STEM') {
        ctx.fillStyle = '#43A047'; ctx.fillRect(cx - 14, 24, 28, h - 48);
        ctx.fillStyle = '#1B5E20'; ctx.fillRect(cx - 18, 70, 36, 5); ctx.fillRect(cx - 18, 125, 36, 5);
        ctx.fillText('• Node & Axillary Bud', cx + 24, 74);
        ctx.fillText('• Xylem & Phloem Vascular Axis', cx + 24, 112);
    } else if (partType === 'LEAF') {
        ctx.fillStyle = '#2E7D32';
        ctx.beginPath(); ctx.ellipse(cx, cy, 62, 34, 0, 0, Math.PI * 2); ctx.fill();
        ctx.strokeStyle = '#A5D6A7'; ctx.lineWidth = 2.5;
        ctx.beginPath(); ctx.moveTo(cx - 82, cy); ctx.lineTo(cx + 58, cy); ctx.stroke();
        ctx.fillStyle = '#1B5E20'; ctx.fillText('• Petiole, Midrib & Lamina (Stomata)', cx + 10, cy - 40);
    } else if (partType === 'FLOWER') {
        ctx.fillStyle = '#EC407A';
        for (let i = 0; i < 6; i++) {
            const a = (i / 6) * Math.PI * 2;
            ctx.beginPath(); ctx.arc(cx + Math.cos(a) * 26, cy + Math.sin(a) * 26, 15, 0, Math.PI * 2); ctx.fill();
        }
        ctx.fillStyle = '#FDD835'; ctx.beginPath(); ctx.arc(cx, cy, 14, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#1B5E20'; ctx.fillText('• Corolla (Petals) & Stamen/Pistil', cx + 45, cy - 12);
    } else if (partType === 'FRUIT') {
        ctx.fillStyle = '#FB8C00'; ctx.beginPath(); ctx.ellipse(cx, cy, 48, 36, 0, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#FFE082'; ctx.beginPath(); ctx.ellipse(cx, cy, 38, 26, 0, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#8D6E63'; ctx.beginPath(); ctx.ellipse(cx, cy, 16, 11, 0, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#1B5E20'; ctx.fillText('• Exocarp, Mesocarp & Endocarp', cx + 54, cy);
    } else if (partType === 'SEED') {
        ctx.fillStyle = '#795548'; ctx.beginPath(); ctx.ellipse(cx, cy, 46, 32, 0, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#FFF8E1'; ctx.beginPath(); ctx.ellipse(cx, cy, 38, 24, 0, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#43A047'; ctx.beginPath(); ctx.arc(cx - 18, cy - 6, 7, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#1B5E20'; ctx.fillText('• Testa, Cotyledon & Embryo', cx + 50, cy);
    }
}

// ---- WebRTC Webcam Helper ----
async function listCameras(selectEl) {
    if (!navigator.mediaDevices?.enumerateDevices) return;
    try {
        const devs = await navigator.mediaDevices.enumerateDevices();
        const cams = devs.filter(d => d.kind === 'videoinput');
        selectEl.innerHTML = '';
        if (!cams.length) {
            selectEl.innerHTML = '<option value="">Default Webcam (or Demo Mode)</option>';
        } else {
            cams.forEach((c, idx) => {
                const opt = document.createElement('option');
                opt.value = c.deviceId;
                opt.textContent = c.label || `Camera ${idx}`;
                selectEl.appendChild(opt);
            });
        }
    } catch (_) {
        selectEl.innerHTML = '<option value="">Default Webcam</option>';
    }
}

// ---- Navigation ----
export function navigateTo(viewKey, plant = null) {
    if (activeCleanup) {
        activeCleanup();
        activeCleanup = null;
    }
    currentView = viewKey;
    selectedPlantForNav = plant;

    document.querySelectorAll('.nav-btn').forEach(b => b.classList.toggle('active', b.dataset.view === viewKey));
    const [title, sub] = VIEW_HEADERS[viewKey] || ['BotaniX AR', ''];
    document.getElementById('pageTitle').textContent = title;
    document.getElementById('pageSubtitle').textContent = sub;

    const host = document.getElementById('contentHost');
    host.innerHTML = '';

    switch (viewKey) {
        case 'dashboard': activeCleanup = renderDashboard(host); break;
        case 'ar': activeCleanup = renderARPlantExplorer(host); break;
        case 'flower-ar': activeCleanup = renderARFlowerStudio(host); break;
        case 'library': activeCleanup = renderPlantLibrary(host); break;
        case 'anatomy': activeCleanup = renderPlantAnatomy(host); break;
        case 'learning': activeCleanup = renderLearningCentre(host); break;
        case 'quiz': activeCleanup = renderQuiz(host); break;
        case 'reports': activeCleanup = renderReports(host); break;
        case 'admin': activeCleanup = renderAdmin(host); break;
        case 'settings': activeCleanup = renderSettings(host); break;
        default: activeCleanup = renderDashboard(host);
    }
}

// ---- Module 1: Dashboard ----
function renderDashboard(host) {
    const bestQuiz = state.quizHistory.length
        ? Math.max(...state.quizHistory.map(q => q.pct)) + '%'
        : '—';

    host.innerHTML = `
        <div class="grid-4">
            <div class="stat-card"><div class="stat-value">${state.plants.length}</div><div class="stat-label">Botanical Species</div></div>
            <div class="stat-card"><div class="stat-value">${FLOWER_CATALOG.length}</div><div class="stat-label">3D AR Flower Models</div></div>
            <div class="stat-card"><div class="stat-value">${state.completedLessons.length} / ${LEARNING_LESSONS.length}</div><div class="stat-label">Lessons Completed</div></div>
            <div class="stat-card"><div class="stat-value">${bestQuiz}</div><div class="stat-label">Best Quiz Score</div></div>
        </div>
        <div class="grid-2">
            <div class="card">
                <div class="section-heading">Quick Launch Modules</div>
                <div class="row-wrap" style="margin-top:8px;">
                    <button class="primary-btn" id="qlFlowerAr">🌸 Launch AR Flower Studio</button>
                    <button class="primary-btn" id="qlArExplorer">📷 Open AR Plant Explorer</button>
                    <button class="secondary-btn" id="qlAnatomy">🔬 Explore 3D Plant Anatomy</button>
                    <button class="secondary-btn" id="qlLearning">📘 Open Learning Centre</button>
                    <button class="secondary-btn" id="qlMarkers">🖨️ Printable Marker Cards</button>
                </div>
                <p style="margin-top:12px; font-size:13px; color:#546E5A;">
                    Welcome, <b>${state.settings.learnerName}</b>. Print or display any BotaniX AR marker card on a phone/paper and scan it via WebRTC webcam, or use Demo Placement Mode directly in your browser.
                </p>
            </div>
            <div class="card">
                <div class="section-heading">Recent Activity</div>
                <ul style="padding-left:18px; font-size:13px; color:#2E4232; line-height:1.65;">
                    ${state.activities.slice(0, 6).map(a => `<li>${a}</li>`).join('')}
                </ul>
            </div>
        </div>
    `;
    host.querySelector('#qlFlowerAr').onclick = () => navigateTo('flower-ar');
    host.querySelector('#qlArExplorer').onclick = () => navigateTo('ar');
    host.querySelector('#qlAnatomy').onclick = () => navigateTo('anatomy');
    host.querySelector('#qlLearning').onclick = () => navigateTo('learning');
    host.querySelector('#qlMarkers').onclick = () => document.getElementById('markersModal').classList.remove('hidden');
    return null;
}

// ---- Module 2: AR Plant Explorer ----
function renderARPlantExplorer(host) {
    host.innerHTML = `
        <div class="card row-wrap">
            <b>Camera:</b>
            <select id="arCamSelect" style="min-width:190px;"></select>
            <button class="secondary-btn" id="arScanBtn">↻ Scan</button>
            <button class="primary-btn" id="arStartBtn">▶ Start Camera</button>
            <button class="secondary-btn" id="arPauseBtn" disabled>⏸ Pause</button>
            <button class="danger-btn" id="arStopBtn" disabled>⏹ Stop</button>
            <button class="secondary-btn" id="arPrintBtn">🖨️ Printable Markers</button>
        </div>
        <div class="grid-2">
            <div class="card" style="display:flex; flex-direction:column; gap:10px;">
                <div class="row-wrap" style="justify-content:space-between;">
                    <div class="section-heading" style="margin:0;">Live AR Marker Scanner</div>
                    <span class="status-pill" id="arBadge">READY</span>
                </div>
                <div class="ar-camera-stage">
                    <canvas class="cam-canvas" id="arCamCanvas" width="640" height="480"></canvas>
                    <div class="ar-standby-msg" id="arStandby">
                        <h3>📷 Camera Inactive</h3>
                        <p>Click 'Start Camera' for live webcam scanning, or use Demo Mode below to verify marker detection on any marker card.</p>
                    </div>
                </div>
                <div class="warning-pill" id="arBanner">No marker detected. Hold a printed BotaniX AR marker card steadily inside the frame.</div>
                <div class="row-wrap" style="background:#F4FAF5; padding:10px; border-radius:10px; border:1px solid #D7E8D9;">
                    <select id="arDemoPlant">${state.plants.map(p => `<option value="${p.id}">${p.commonName} (${p.markerCode})</option>`).join('')}</select>
                    <button class="primary-btn" id="arDemoBtn">🔍 Test Marker</button>
                    <label class="secondary-btn" style="display:inline-block;">📂 Image File<input type="file" id="arFileInput" accept="image/*" hidden></label>
                </div>
            </div>
            <div class="card" style="display:flex; flex-direction:column; gap:10px;">
                <div class="row-wrap" style="justify-content:space-between;">
                    <div>
                        <div class="section-heading" id="arPlantTitle" style="margin:0;">Hibiscus (Ornamental Shrubs)</div>
                        <div style="font-style:italic; font-size:12px; color:#546E5A;" id="arPlantSci">Hibiscus rosa-sinensis</div>
                    </div>
                    <span class="status-pill" id="arMarkerPill">Marker: MK-HIB-03</span>
                </div>
                <div id="ar3dHost" style="height:310px;"></div>
                <div class="row-wrap" id="arPartBtns">
                    <button class="part-btn active" data-part="">All</button>
                    <button class="part-btn" data-part="ROOT">Root</button>
                    <button class="part-btn" data-part="STEM">Stem</button>
                    <button class="part-btn" data-part="LEAF">Leaf</button>
                    <button class="part-btn" data-part="FLOWER">Flower</button>
                    <button class="part-btn" data-part="FRUIT">Fruit</button>
                    <button class="part-btn" data-part="SEED">Seed</button>
                </div>
                <div id="arPlantDesc" style="font-size:12.5px; color:#2E4232;"></div>
            </div>
        </div>
    `;

    const camSel = host.querySelector('#arCamSelect');
    const canvas = host.querySelector('#arCamCanvas');
    const ctx = canvas.getContext('2d');
    const standby = host.querySelector('#arStandby');
    const badge = host.querySelector('#arBadge');
    const banner = host.querySelector('#arBanner');
    const vp = mountPlant3DViewport(host.querySelector('#ar3dHost'), 'MODEL_HIBISCUS', state.settings.autoRotate3d);

    let stream = null, video = null, paused = false, raf = 0, activePlant = state.plants[2];

    const showPlant = (plant, method, conf = 1.0) => {
        activePlant = plant;
        host.querySelector('#arPlantTitle').textContent = `${plant.commonName} (${plant.category})`;
        host.querySelector('#arPlantSci').textContent = `${plant.scientificName} • ${method}`;
        host.querySelector('#arMarkerPill').textContent = `Marker: ${plant.markerCode} (${Math.round(conf * 100)}%)`;
        host.querySelector('#arPlantDesc').textContent = `${plant.description} Habitat: ${plant.habitat}`;
        vp.loadModel(plant.modelRef);
    };
    showPlant(selectedPlantForNav || state.plants[2], 'Ready');

    const stopCam = () => {
        cancelAnimationFrame(raf);
        if (stream) { stream.getTracks().forEach(t => t.stop()); stream = null; }
        if (video) { video.srcObject = null; video = null; }
        host.querySelector('#arStartBtn').disabled = false;
        host.querySelector('#arPauseBtn').disabled = true;
        host.querySelector('#arStopBtn').disabled = true;
        badge.textContent = 'STOPPED';
    };

    host.querySelector('#arScanBtn').onclick = () => listCameras(camSel);
    listCameras(camSel);

    host.querySelector('#arStartBtn').onclick = async () => {
        stopCam();
        try {
            const devId = camSel.value;
            stream = await navigator.mediaDevices.getUserMedia({
                video: devId ? { deviceId: { exact: devId }, width: 640, height: 480 } : { width: 640, height: 480 }
            });
            video = document.createElement('video');
            video.srcObject = stream;
            video.playsInline = true;
            await video.play();
            standby.style.display = 'none';
            host.querySelector('#arStartBtn').disabled = true;
            host.querySelector('#arPauseBtn').disabled = false;
            host.querySelector('#arStopBtn').disabled = false;
            badge.textContent = 'LIVE WEBCAM';
            paused = false;

            const loop = () => {
                if (!stream) return;
                raf = requestAnimationFrame(loop);
                if (paused || video.readyState < 2) return;
                ctx.drawImage(video, 0, 0, 640, 480);
                const dets = detector.detectAll(canvas, 640, 480);
                if (dets.length) {
                    detector.drawReticles(ctx, dets);
                    const d = dets[0];
                    banner.className = 'status-pill';
                    banner.textContent = `Detected ${d.markerCode} -> ${d.plant.commonName} (${Math.round(d.confidence * 100)}%)`;
                    if (activePlant.id !== d.plant.id) showPlant(d.plant, d.method, d.confidence);
                } else {
                    banner.className = 'warning-pill';
                    banner.textContent = 'No marker detected. Hold a BotaniX AR marker card flat inside the frame.';
                }
            };
            loop();
        } catch (err) {
            badge.textContent = 'DEMO MODE';
            badge.className = 'warning-pill';
            banner.textContent = `Camera unavailable (${err.message}). Use Test Marker below for Demo Mode.`;
        }
    };

    host.querySelector('#arPauseBtn').onclick = () => {
        paused = !paused;
        host.querySelector('#arPauseBtn').textContent = paused ? '▶ Resume' : '⏸ Pause';
    };
    host.querySelector('#arStopBtn').onclick = () => { stopCam(); standby.style.display = ''; };
    host.querySelector('#arPrintBtn').onclick = () => document.getElementById('markersModal').classList.remove('hidden');

    host.querySelector('#arDemoBtn').onclick = () => {
        stopCam();
        const plant = state.plants.find(p => p.id === Number(host.querySelector('#arDemoPlant').value)) || state.plants[0];
        const img = new Image();
        img.onload = () => {
            standby.style.display = 'none';
            ctx.fillStyle = '#E8F0EA';
            ctx.fillRect(0, 0, 640, 480);
            ctx.drawImage(img, 185, 78, 270, 322);
            const dets = detector.detectAll(canvas, 640, 480);
            detector.drawReticles(ctx, dets);
            badge.textContent = 'DEMO MODE';
            badge.className = 'warning-pill';
            if (dets.length) {
                banner.className = 'status-pill';
                banner.textContent = `DEMO: Detected ${dets[0].markerCode} -> ${dets[0].plant.commonName} (${Math.round(dets[0].confidence * 100)}%)`;
                showPlant(dets[0].plant, 'Demo Marker Test', dets[0].confidence);
            }
        };
        img.src = plant.markerImg;
    };

    host.querySelector('#arFileInput').onchange = e => {
        const f = e.target.files?.[0];
        if (!f) return;
        stopCam();
        const img = new Image();
        img.onload = () => {
            standby.style.display = 'none';
            ctx.fillStyle = '#E8F0EA'; ctx.fillRect(0, 0, 640, 480);
            ctx.drawImage(img, 0, 0, 640, 480);
            const dets = detector.detectAll(canvas, 640, 480);
            detector.drawReticles(ctx, dets);
            if (dets.length) {
                banner.className = 'status-pill';
                banner.textContent = `Image Match: ${dets[0].markerCode} -> ${dets[0].plant.commonName}`;
                showPlant(dets[0].plant, 'Image Upload', dets[0].confidence);
            } else {
                banner.className = 'warning-pill';
                banner.textContent = 'No BotaniX marker found in uploaded image.';
            }
        };
        img.src = URL.createObjectURL(f);
    };

    host.querySelector('#arPartBtns').onclick = e => {
        const btn = e.target.closest('button');
        if (!btn) return;
        host.querySelectorAll('#arPartBtns .part-btn').forEach(b => b.classList.remove('active'));
        btn.classList.add('active');
        vp.highlightPart(btn.dataset.part || null);
    };

    return () => { stopCam(); vp.dispose(); };
}

// ---- Module 3: Real-Time AR Flower Studio (10 Flowers + Transparent WebGL over Camera) ----
function renderARFlowerStudio(host) {
    host.innerHTML = `
        <div class="flower-studio-layout">
            <!-- Left: Flower Library -->
            <div class="card" style="display:flex; flex-direction:column; gap:10px;">
                <div class="section-heading" style="margin:0;">🌸 3D Flower Library (10 Species)</div>
                <div id="flPreviewBox" style="height:130px; background:#E8F5E9; border:1px solid #A5D6A7; border-radius:10px; overflow:hidden;"></div>
                <div style="background:#F4FAF5; padding:8px 10px; border-radius:8px; border:1px solid #D7E8D9;">
                    <div id="flSelName" style="font-weight:700; font-size:13px; color:#1B5E20;">Hibiscus</div>
                    <div id="flSelDesc" style="font-size:11px; color:#4A6350;"></div>
                </div>
                <input type="text" id="flSearch" placeholder="Filter flowers (Hibiscus, Rose, Lotus...)">
                <div class="flower-list-scroll" id="flCards"></div>
            </div>

            <!-- Right: Live Camera + Transparent 3D Overlay + Controls -->
            <div style="display:flex; flex-direction:column; gap:10px;">
                <div class="card row-wrap">
                    <b>Camera:</b>
                    <select id="flCamSelect" style="width:170px;"></select>
                    <button class="secondary-btn" id="flScanBtn">↻ Scan</button>
                    <button class="primary-btn" id="flStartBtn">▶ Start Camera</button>
                    <button class="secondary-btn" id="flPauseBtn" disabled>⏸ Pause</button>
                    <button class="danger-btn" id="flStopBtn" disabled>⏹ Stop</button>
                    <button class="secondary-btn" id="flTrackToggle">🎯 Tracking: ON</button>
                    <button class="secondary-btn" id="flPrintBtn">🖨 Markers</button>
                </div>

                <div class="card" style="display:flex; flex-direction:column; gap:8px;">
                    <div class="row-wrap" style="justify-content:space-between;">
                        <div class="row-wrap">
                            <span class="section-heading" style="margin:0;">Real-Time Flower AR Viewport</span>
                            <button class="secondary-btn" id="flDemoTrackBtn">🎯 Demo Marker Track</button>
                        </div>
                        <span class="status-pill" id="flStatusBadge">READY</span>
                    </div>
                    <div class="ar-camera-stage" id="flStage">
                        <canvas class="cam-canvas" id="flCamCanvas" width="640" height="480"></canvas>
                        <div class="ar-standby-msg" id="flStandby">
                            <h3>Live AR Flower Camera Viewport</h3>
                            <p>Start webcam to anchor flowers to detected markers, or click '+ Add to Camera' / 'Demo Marker Track' for Demo Placement Mode.</p>
                        </div>
                        <canvas class="overlay-3d" id="fl3dOverlay"></canvas>
                    </div>
                    <div class="status-pill" id="flPlacementMsg" style="width:100%;">Select a flower on the left and click '+ Add to Camera'.</div>
                </div>

                <div class="card" style="display:flex; flex-direction:column; gap:8px;">
                    <div class="row-wrap" style="justify-content:space-between;">
                        <div class="row-wrap">
                            <b>Selected AR Flower:</b>
                            <select id="flPlacedSel" style="min-width:205px;"><option value="">None placed yet</option></select>
                        </div>
                        <div class="row-wrap">
                            <button class="primary-btn" id="flAddBtn">➕ Add Flower</button>
                            <button class="danger-btn" id="flRemoveBtn">🗑 Remove Selected</button>
                            <button class="danger-btn" id="flClearBtn">🧹 Clear All</button>
                        </div>
                    </div>
                    <div class="row-wrap">
                        <button class="secondary-btn" id="flRotL">↺ Rotate Left</button>
                        <button class="secondary-btn" id="flRotR">↻ Rotate Right</button>
                        <button class="secondary-btn" id="flSizeUp">🔍+ Increase Size</button>
                        <button class="secondary-btn" id="flSizeDn">🔍− Decrease Size</button>
                        <button class="secondary-btn" id="flMoveUp">⬆ Move Up</button>
                        <button class="secondary-btn" id="flMoveDn">⬇ Move Down</button>
                        <button class="secondary-btn" id="flReset">⌖ Reset Position</button>
                    </div>
                </div>
            </div>
        </div>
    `;

    // 1. Mini 3D Selection Preview
    const prevBox = host.querySelector('#flPreviewBox');
    const prevRenderer = new THREE.WebGLRenderer({ antialias: true });
    prevRenderer.setClearColor(new THREE.Color('#E8F5E9'), 1.0);
    prevBox.appendChild(prevRenderer.domElement);
    const prevScene = new THREE.Scene();
    prevScene.add(new THREE.AmbientLight(0xffffff, 0.65));
    const pDir = new THREE.DirectionalLight(0xfffdf6, 1.05); pDir.position.set(4, 6, 8); prevScene.add(pDir);
    const prevCam = new THREE.PerspectiveCamera(35, 2.3, 0.1, 50);
    prevCam.position.set(0, 0.15, 5.2);
    let prevModel = buildFlower3D('hibiscus');
    prevScene.add(prevModel);

    let selectedCatalogFlower = FLOWER_CATALOG[0];
    const selectCatalogFlower = fm => {
        selectedCatalogFlower = fm;
        host.querySelector('#flSelName').textContent = `${fm.name} (${fm.sci})`;
        host.querySelector('#flSelDesc').textContent = (fm.marker ? `Marker ${fm.marker} • ` : '') + fm.desc;
        prevScene.remove(prevModel);
        prevModel = buildFlower3D(fm.id);
        prevScene.add(prevModel);
        host.querySelectorAll('.flower-card').forEach(c => c.classList.toggle('selected', c.dataset.id === fm.id));
    };

    const renderFlowerCards = (q = '') => {
        const list = host.querySelector('#flCards');
        list.innerHTML = '';
        const norm = q.trim().toLowerCase();
        for (const fm of FLOWER_CATALOG) {
            if (norm && !fm.name.toLowerCase().includes(norm) && !fm.sci.toLowerCase().includes(norm)) continue;
            if (!thumbCache.has(fm.id)) thumbCache.set(fm.id, renderFlowerThumbnail(fm.id));
            const card = document.createElement('div');
            card.className = `flower-card ${fm.id === selectedCatalogFlower.id ? 'selected' : ''}`;
            card.dataset.id = fm.id;
            card.innerHTML = `
                <img src="${thumbCache.get(fm.id)}" alt="${fm.name}" class="flower-thumb">
                <div style="flex:1; min-width:0;">
                    <div class="flower-card-title">${fm.name}</div>
                    <div class="flower-card-sci">${fm.sci}</div>
                    <div class="row-wrap" style="gap:5px;">
                        <button class="secondary-btn" data-act="sel" style="padding:4px 9px; font-size:11px;">Select</button>
                        <button class="primary-btn" data-act="add" style="padding:4px 9px; font-size:11px;">+ Add to Camera</button>
                    </div>
                </div>
            `;
            card.onclick = ev => {
                selectCatalogFlower(fm);
                if (ev.target?.dataset?.act === 'add') addFlowerToAR(fm);
            };
            list.appendChild(card);
        }
    };
    renderFlowerCards();
    selectCatalogFlower(FLOWER_CATALOG[0]);
    host.querySelector('#flSearch').oninput = e => renderFlowerCards(e.target.value);

    // 2. Transparent WebGL 3D Overlay Renderer
    const stage = host.querySelector('#flStage');
    const camCanvas = host.querySelector('#flCamCanvas');
    const camCtx = camCanvas.getContext('2d');
    const overlayCanvas = host.querySelector('#fl3dOverlay');
    const standby = host.querySelector('#flStandby');
    const badge = host.querySelector('#flStatusBadge');
    const msgLbl = host.querySelector('#flPlacementMsg');
    const placedSel = host.querySelector('#flPlacedSel');

    const arRenderer = new THREE.WebGLRenderer({ canvas: overlayCanvas, alpha: true, antialias: true });
    arRenderer.setClearColor(0x000000, 0);
    const arScene = new THREE.Scene();
    arScene.add(new THREE.AmbientLight(0xffffff, 0.62));
    const arKey = new THREE.DirectionalLight(0xfffdf6, 1.1); arKey.position.set(5, 8, 9);
    const arFill = new THREE.DirectionalLight(0xd9f2dc, 0.35); arFill.position.set(-5, -2, 5);
    arScene.add(arKey, arFill);
    const arCam = new THREE.PerspectiveCamera(35, 4 / 3, 0.1, 100);
    arCam.position.set(0, 0, 11.5);

    const selRing = new THREE.Mesh(
        new THREE.RingGeometry(0.45, 0.58, 28),
        new THREE.MeshBasicMaterial({ color: 0xffc107, side: THREE.DoubleSide })
    );
    selRing.rotation.x = Math.PI / 2.4;
    selRing.visible = false;
    arScene.add(selRing);

    const placedFlowers = [];
    let seq = 1, activePlaced = null, markerTracking = true;

    const refreshPlacedDropdown = () => {
        placedSel.innerHTML = '';
        if (!placedFlowers.length) {
            placedSel.innerHTML = '<option value="">None placed yet</option>';
            selRing.visible = false;
            return;
        }
        for (const pf of placedFlowers) {
            const opt = document.createElement('option');
            opt.value = pf.id;
            const tag = pf.tracked && pf.markerCode ? `[${pf.markerCode}]` : '[Demo]';
            opt.textContent = `${pf.model.name} #${pf.id} ${tag}`;
            placedSel.appendChild(opt);
        }
        if (activePlaced) placedSel.value = String(activePlaced.id);
    };

    const syncARTransforms = () => {
        const halfH = arCam.position.z * Math.tan((35 * Math.PI / 180) / 2);
        const halfW = halfH * arCam.aspect;
        for (const pf of placedFlowers) {
            const nx = pf.tracked ? pf.tx : pf.nx;
            const ny = pf.tracked ? pf.ty : pf.ny;
            const wx = (nx - 0.5) * 2 * halfW;
            const wy = (0.5 - ny) * 2 * halfH;
            const sc = pf.scale * (pf.tracked ? pf.markerScale : 1.0);
            pf.mesh.position.set(wx, wy, 0);
            pf.mesh.scale.setScalar(sc);
            pf.mesh.rotation.set(0, pf.yaw, pf.tracked ? -pf.roll : 0);
        }
        if (activePlaced && placedFlowers.includes(activePlaced)) {
            selRing.position.set(activePlaced.mesh.position.x, activePlaced.mesh.position.y - 1.35 * activePlaced.mesh.scale.y, 0.1);
            selRing.scale.setScalar(activePlaced.mesh.scale.x);
            selRing.visible = true;
        } else {
            selRing.visible = false;
        }
    };

    const addFlowerToAR = fm => {
        const idx = placedFlowers.length;
        const nx = Math.max(0.16, Math.min(0.84, 0.5 + ((idx % 3) - 1) * 0.16));
        const ny = Math.max(0.22, Math.min(0.84, 0.56 + (Math.floor(idx / 3) % 2) * 0.1));
        const mesh = buildFlower3D(fm.id);
        const pf = {
            id: seq++, model: fm, mesh, nx, ny, tx: nx, ty: ny,
            yaw: 0.3, roll: 0, scale: 1.0, markerScale: 1.0, tracked: false, markerCode: null
        };
        mesh.userData.placedRef = pf;
        arScene.add(mesh);
        placedFlowers.push(pf);
        activePlaced = pf;
        standby.style.display = 'none';
        refreshPlacedDropdown();
        syncARTransforms();
        msgLbl.textContent = `Added ${fm.name} (#${pf.id}) to AR scene. Total flowers: ${placedFlowers.length}.`;
    };

    const updateTracking = dets => {
        if (!markerTracking || !dets || !dets.length || !placedFlowers.length) {
            placedFlowers.forEach(pf => { pf.tracked = false; pf.markerCode = null; pf.roll = 0; pf.markerScale = 1.0; });
            syncARTransforms();
            return;
        }
        const assigned = new Map();
        const used = new Set();
        for (const pf of placedFlowers) {
            if (!pf.model.marker) continue;
            const match = dets.find(d => d.markerCode.toUpperCase() === pf.model.marker.toUpperCase());
            if (match) { assigned.set(pf, match); used.add(match); }
        }
        const pool = dets.filter(d => !used.has(d));
        const fallbackPool = pool.length ? pool : dets;
        let pIdx = 0;
        for (const pf of placedFlowers) {
            if (!assigned.has(pf)) assigned.set(pf, fallbackPool[pIdx++ % fallbackPool.length]);
        }
        const counts = {};
        for (const pf of placedFlowers) {
            const det = assigned.get(pf);
            const slot = counts[det.markerCode] || 0;
            counts[det.markerCode] = slot + 1;
            const fanX = slot === 0 ? 0 : ((slot % 2 === 1 ? 1 : -1) * Math.ceil(slot / 2) * 0.12);
            const targetX = Math.max(0.08, Math.min(0.92, det.centerX / 640 + fanX));
            const targetY = Math.max(0.10, Math.min(0.92, det.centerY / 480 + (pf.ny - 0.56)));
            const a = pf.tracked ? 0.45 : 1.0;
            pf.tx += (targetX - pf.tx) * a;
            pf.ty += (targetY - pf.ty) * a;
            pf.roll += (Math.max(-0.75, Math.min(0.75, det.rollDegrees * Math.PI / 180)) - pf.roll) * a;
            pf.markerScale += (Math.max(0.7, Math.min(1.6, det.spanPx / 165)) - pf.markerScale) * a;
            pf.tracked = true;
            pf.markerCode = det.markerCode;
        }
        syncARTransforms();
    };

    // Click / drag inside AR overlay (Raycaster picking + Demo Placement Mode move)
    const raycaster = new THREE.Raycaster();
    const pointer = new THREE.Vector2();
    let draggingFlower = false;

    overlayCanvas.addEventListener('pointerdown', e => {
        const rect = overlayCanvas.getBoundingClientRect();
        pointer.x = ((e.clientX - rect.left) / rect.width) * 2 - 1;
        pointer.y = -((e.clientY - rect.top) / rect.height) * 2 + 1;
        raycaster.setFromCamera(pointer, arCam);
        const hits = raycaster.intersectObjects(placedFlowers.map(p => p.mesh), true);
        if (hits.length) {
            let cur = hits[0].object;
            while (cur && !cur.userData.placedRef) cur = cur.parent;
            if (cur?.userData?.placedRef) {
                activePlaced = cur.userData.placedRef;
                draggingFlower = true;
                refreshPlacedDropdown();
                syncARTransforms();
            }
        } else if (activePlaced && !activePlaced.tracked) {
            activePlaced.nx = Math.max(0.08, Math.min(0.92, (e.clientX - rect.left) / rect.width));
            activePlaced.ny = Math.max(0.12, Math.min(0.92, (e.clientY - rect.top) / rect.height));
            syncARTransforms();
            msgLbl.textContent = `Demo Placement (Screen-Fixed): Moved ${activePlaced.model.name} to clicked position.`;
        }
    });
    overlayCanvas.addEventListener('pointermove', e => {
        if (!draggingFlower || !activePlaced || activePlaced.tracked) return;
        const rect = overlayCanvas.getBoundingClientRect();
        activePlaced.nx = Math.max(0.08, Math.min(0.92, (e.clientX - rect.left) / rect.width));
        activePlaced.ny = Math.max(0.12, Math.min(0.92, (e.clientY - rect.top) / rect.height));
        syncARTransforms();
    });
    window.addEventListener('pointerup', () => { draggingFlower = false; });

    placedSel.onchange = () => {
        const found = placedFlowers.find(p => String(p.id) === placedSel.value);
        if (found) { activePlaced = found; syncARTransforms(); }
    };

    // 10 Interactive Controls
    host.querySelector('#flAddBtn').onclick = () => addFlowerToAR(selectedCatalogFlower);
    host.querySelector('#flRemoveBtn').onclick = () => {
        if (!activePlaced) return;
        const idx = placedFlowers.indexOf(activePlaced);
        arScene.remove(activePlaced.mesh);
        placedFlowers.splice(idx, 1);
        activePlaced = placedFlowers[Math.max(0, Math.min(idx, placedFlowers.length - 1))] || null;
        refreshPlacedDropdown(); syncARTransforms();
    };
    host.querySelector('#flClearBtn').onclick = () => {
        placedFlowers.forEach(p => arScene.remove(p.mesh));
        placedFlowers.length = 0; activePlaced = null;
        refreshPlacedDropdown(); syncARTransforms();
        msgLbl.textContent = 'Cleared all flowers from AR viewport.';
    };
    host.querySelector('#flRotL').onclick = () => { if (activePlaced) { activePlaced.yaw -= 0.4; syncARTransforms(); } };
    host.querySelector('#flRotR').onclick = () => { if (activePlaced) { activePlaced.yaw += 0.4; syncARTransforms(); } };
    host.querySelector('#flSizeUp').onclick = () => { if (activePlaced) { activePlaced.scale = Math.min(2.4, activePlaced.scale * 1.15); syncARTransforms(); } };
    host.querySelector('#flSizeDn').onclick = () => { if (activePlaced) { activePlaced.scale = Math.max(0.45, activePlaced.scale * 0.87); syncARTransforms(); } };
    host.querySelector('#flMoveUp').onclick = () => { if (activePlaced) { activePlaced.ny = Math.max(0.12, activePlaced.ny - 0.05); syncARTransforms(); } };
    host.querySelector('#flMoveDn').onclick = () => { if (activePlaced) { activePlaced.ny = Math.min(0.92, activePlaced.ny + 0.05); syncARTransforms(); } };
    host.querySelector('#flReset').onclick = () => {
        placedFlowers.forEach((pf, i) => {
            pf.nx = Math.max(0.16, Math.min(0.84, 0.5 + ((i % 3) - 1) * 0.16));
            pf.ny = 0.56; pf.yaw = 0.3; pf.scale = 1.0;
        });
        syncARTransforms();
    };

    // Webcam & Demo Multi-Marker Track
    const camSel = host.querySelector('#flCamSelect');
    listCameras(camSel);
    host.querySelector('#flScanBtn').onclick = () => listCameras(camSel);
    host.querySelector('#flPrintBtn').onclick = () => document.getElementById('markersModal').classList.remove('hidden');

    host.querySelector('#flTrackToggle').onclick = e => {
        markerTracking = !markerTracking;
        e.target.textContent = markerTracking ? '🎯 Tracking: ON' : '📍 Demo Mode: ON';
        if (!markerTracking) {
            updateTracking([]);
            badge.textContent = 'DEMO PLACEMENT'; badge.className = 'warning-pill';
            msgLbl.textContent = 'Demo Placement Mode (Screen-Fixed): Click or drag any flower inside the viewport.';
        }
    };

    let stream = null, video = null, paused = false;
    const stopCam = () => {
        if (stream) { stream.getTracks().forEach(t => t.stop()); stream = null; }
        if (video) { video.srcObject = null; video = null; }
        host.querySelector('#flStartBtn').disabled = false;
        host.querySelector('#flPauseBtn').disabled = true;
        host.querySelector('#flStopBtn').disabled = true;
        badge.textContent = 'STOPPED';
    };

    host.querySelector('#flStartBtn').onclick = async () => {
        stopCam();
        try {
            const devId = camSel.value;
            stream = await navigator.mediaDevices.getUserMedia({
                video: devId ? { deviceId: { exact: devId }, width: 640, height: 480 } : { width: 640, height: 480 }
            });
            video = document.createElement('video');
            video.srcObject = stream; video.playsInline = true;
            await video.play();
            standby.style.display = 'none';
            host.querySelector('#flStartBtn').disabled = true;
            host.querySelector('#flPauseBtn').disabled = false;
            host.querySelector('#flStopBtn').disabled = false;
            badge.textContent = 'LIVE WEBCAM'; badge.className = 'status-pill';
            paused = false;
        } catch (err) {
            badge.textContent = 'DEMO MODE'; badge.className = 'warning-pill';
            msgLbl.textContent = `Camera unavailable (${err.message}). Use Demo Placement Mode or Demo Marker Track.`;
        }
    };
    host.querySelector('#flPauseBtn').onclick = () => {
        paused = !paused;
        host.querySelector('#flPauseBtn').textContent = paused ? '▶ Resume' : '⏸ Pause';
    };
    host.querySelector('#flStopBtn').onclick = () => { stopCam(); updateTracking([]); refreshPlacedDropdown(); };

    host.querySelector('#flDemoTrackBtn').onclick = () => {
        stopCam();
        if (!placedFlowers.length) {
            addFlowerToAR(FLOWER_CATALOG[0]); // Hibiscus
            addFlowerToAR(FLOWER_CATALOG[2]); // Sunflower
        }
        const img1 = new Image(), img2 = new Image();
        let loaded = 0;
        const onBoth = () => {
            if (++loaded < 2) return;
            standby.style.display = 'none';
            camCtx.fillStyle = '#DCE8DE'; camCtx.fillRect(0, 0, 640, 480);
            camCtx.drawImage(img1, 55, 115, 210, 250);
            camCtx.drawImage(img2, 375, 115, 210, 250);
            const dets = detector.detectAll(camCanvas, 640, 480);
            detector.drawReticles(camCtx, dets, false);
            markerTracking = true;
            host.querySelector('#flTrackToggle').textContent = '🎯 Tracking: ON';
            updateTracking(dets);
            refreshPlacedDropdown();
            badge.textContent = `TRACKED: ${dets.map(d => d.markerCode).join(', ')}`;
            badge.className = 'status-pill';
            msgLbl.textContent = `Demo Multi-Marker Tracking: ${dets.length} marker(s) detected and anchored in 3D.`;
        };
        img1.onload = onBoth; img2.onload = onBoth;
        img1.src = './markers/MK-HIB-03_Hibiscus.png';
        img2.src = './markers/MK-SUN-01_Sunflower.png';
    };

    // Main Render Loop (both Preview & Transparent AR Overlay)
    let rafId = 0;
    const resizeAR = () => {
        const pw = Math.max(120, prevBox.clientWidth), ph = Math.max(100, prevBox.clientHeight);
        prevRenderer.setSize(pw, ph, false);
        prevCam.aspect = pw / ph; prevCam.updateProjectionMatrix();

        const sw = Math.max(200, stage.clientWidth), sh = Math.max(180, stage.clientHeight);
        arRenderer.setSize(sw, sh, false);
        arCam.aspect = sw / sh; arCam.updateProjectionMatrix();
        syncARTransforms();
    };
    const ro = new ResizeObserver(resizeAR);
    ro.observe(stage); ro.observe(prevBox);
    resizeAR();

    const loop = () => {
        rafId = requestAnimationFrame(loop);
        prevModel.rotation.y += 0.012;
        prevRenderer.render(prevScene, prevCam);

        if (stream && video && !paused && video.readyState >= 2) {
            camCtx.drawImage(video, 0, 0, 640, 480);
            const dets = markerTracking ? detector.detectAll(camCanvas, 640, 480) : [];
            if (dets.length) {
                detector.drawReticles(camCtx, dets, false);
                badge.textContent = `TRACKED: ${dets.map(d => d.markerCode).join(', ')}`;
                badge.className = 'status-pill';
            } else {
                badge.textContent = 'DEMO PLACEMENT';
                badge.className = 'warning-pill';
            }
            updateTracking(dets);
        }
        arRenderer.render(arScene, arCam);
    };
    loop();

    return () => {
        cancelAnimationFrame(rafId);
        ro.disconnect();
        stopCam();
        prevRenderer.dispose();
        arRenderer.dispose();
    };
}

// ---- Module 4: Plant Library ----
function renderPlantLibrary(host) {
    host.innerHTML = `
        <div class="card row-wrap">
            <input type="text" id="libSearch" placeholder="Search plant name, scientific name, or marker..." style="flex:1; min-width:220px;">
            <select id="libCat"><option value="">All Categories</option></select>
        </div>
        <div class="card" style="overflow-x:auto;">
            <table class="data-table">
                <thead><tr><th>Common Name</th><th>Scientific Name</th><th>Category</th><th>Marker</th><th>Action</th></tr></thead>
                <tbody id="libBody"></tbody>
            </table>
        </div>
    `;
    const cats = [...new Set(state.plants.map(p => p.category))];
    const catSel = host.querySelector('#libCat');
    cats.forEach(c => { const o = document.createElement('option'); o.value = c; o.textContent = c; catSel.appendChild(o); });

    const renderRows = () => {
        const q = host.querySelector('#libSearch').value.trim().toLowerCase();
        const c = catSel.value;
        const tbody = host.querySelector('#libBody');
        tbody.innerHTML = '';
        state.plants
            .filter(p => (!c || p.category === c) && (!q || `${p.commonName} ${p.scientificName} ${p.markerCode}`.toLowerCase().includes(q)))
            .forEach(p => {
                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td><b>${p.commonName}</b></td>
                    <td><i>${p.scientificName}</i></td>
                    <td>${p.category}</td>
                    <td><span class="status-pill">${p.markerCode}</span></td>
                    <td>
                        <button class="secondary-btn" data-act="anat">🔬 Anatomy</button>
                        <button class="primary-btn" data-act="ar">📷 AR View</button>
                    </td>
                `;
                tr.querySelector('[data-act="anat"]').onclick = () => navigateTo('anatomy', p);
                tr.querySelector('[data-act="ar"]').onclick = () => navigateTo('ar', p);
                tbody.appendChild(tr);
            });
    };
    host.querySelector('#libSearch').oninput = renderRows;
    catSel.onchange = renderRows;
    renderRows();
    return null;
}

// ---- Module 5: Plant Anatomy Explorer ----
function renderPlantAnatomy(host) {
    const initial = selectedPlantForNav || state.plants.find(p => p.modelRef === 'MODEL_HIBISCUS') || state.plants[0];
    host.innerHTML = `
        <div class="card row-wrap">
            <b>Species:</b>
            <select id="anPlantSel">${state.plants.map(p => `<option value="${p.id}" ${p.id === initial.id ? 'selected' : ''}>${p.commonName} (${p.scientificName})</option>`).join('')}</select>
            <div class="row-wrap" id="anParts" style="margin-left:auto;">
                <button class="part-btn active" data-part="">🌿 Full Plant</button>
                <button class="part-btn" data-part="ROOT">🌱 Root</button>
                <button class="part-btn" data-part="STEM">🌿 Stem</button>
                <button class="part-btn" data-part="LEAF">🍃 Leaf</button>
                <button class="part-btn" data-part="FLOWER">🌸 Flower</button>
                <button class="part-btn" data-part="FRUIT">🥭 Fruit</button>
                <button class="part-btn" data-part="SEED">🌰 Seed</button>
            </div>
        </div>
        <div class="grid-2">
            <div class="card">
                <div class="section-heading">Interactive 3D Botanical Structure</div>
                <div id="an3dHost" style="height:430px;"></div>
            </div>
            <div class="card" style="display:flex; flex-direction:column; gap:10px;">
                <div id="anTitle" style="font-size:19px; font-weight:700; color:#1B5E20;"></div>
                <div id="anFunc" style="font-weight:700; color:#2E7D32; font-size:13px;"></div>
                <canvas id="anDiagram" width="420" height="175" style="width:100%; border-radius:10px;"></canvas>
                <div class="section-heading" style="margin:0;">Detailed Botanical Structure &amp; Physiology</div>
                <textarea id="anDesc" rows="6" readonly></textarea>
            </div>
        </div>
    `;
    const vp = mountPlant3DViewport(host.querySelector('#an3dHost'), initial.modelRef, false);
    const diag = host.querySelector('#anDiagram');

    const getActivePlant = () => state.plants.find(p => p.id === Number(host.querySelector('#anPlantSel').value)) || initial;
    const showPart = part => {
        const p = getActivePlant();
        vp.highlightPart(part || null);
        draw2DDiagram(diag, part || null);
        if (!part) {
            host.querySelector('#anTitle').textContent = `Complete Plant: ${p.commonName} (${p.scientificName})`;
            host.querySelector('#anFunc').textContent = `Category: ${p.category} • Select any part above to highlight it in 3D.`;
            host.querySelector('#anDesc').value = `${p.description}\n\nHabitat: ${p.habitat}\nUses: ${p.uses}`;
        } else {
            const info = PART_DETAILS[part];
            host.querySelector('#anTitle').textContent = `${info.title} — ${p.commonName}`;
            host.querySelector('#anFunc').textContent = `Biological Function: ${info.functionSummary}`;
            host.querySelector('#anDesc').value = info.detailedDescription;
            logActivity(`Explored ${part} anatomy of ${p.commonName}`);
        }
    };

    host.querySelector('#anPlantSel').onchange = () => {
        vp.loadModel(getActivePlant().modelRef);
        host.querySelectorAll('#anParts .part-btn').forEach(b => b.classList.remove('active'));
        host.querySelector('#anParts [data-part=""]').classList.add('active');
        showPart('');
    };
    host.querySelector('#anParts').onclick = e => {
        const btn = e.target.closest('button');
        if (!btn) return;
        host.querySelectorAll('#anParts .part-btn').forEach(b => b.classList.remove('active'));
        btn.classList.add('active');
        showPart(btn.dataset.part);
    };
    showPart('');
    return () => vp.dispose();
}

// ---- Module 6: Learning Centre ----
function renderLearningCentre(host) {
    let idx = 0;
    host.innerHTML = `
        <div class="grid-2" style="grid-template-columns: 280px 1fr;">
            <div class="card" style="display:flex; flex-direction:column; gap:10px;">
                <div class="section-heading" style="margin:0;">Botanical Curriculum</div>
                <div id="lcProgressLbl" style="font-size:12.5px; font-weight:700; color:#2E7D32;"></div>
                <div id="lcList" style="display:flex; flex-direction:column; gap:6px;"></div>
            </div>
            <div class="card" style="display:flex; flex-direction:column; gap:12px;">
                <div class="row-wrap" style="justify-content:space-between;">
                    <div>
                        <div id="lcTitle" style="font-size:19px; font-weight:700; color:#1B5E20;"></div>
                        <div id="lcSummary" style="font-size:12.5px; color:#546E5A;"></div>
                    </div>
                    <span class="warning-pill" id="lcPill">IN PROGRESS</span>
                </div>
                <div class="grid-2">
                    <div style="display:flex; flex-direction:column; gap:8px;">
                        <div class="section-heading" style="margin:0;">Objectives</div>
                        <textarea id="lcObj" rows="3" readonly></textarea>
                        <div class="section-heading" style="margin:0;">Detailed Explanation</div>
                        <textarea id="lcBody" rows="6" readonly></textarea>
                        <div class="section-heading" style="margin:0;">Key Points</div>
                        <textarea id="lcKeys" rows="3" readonly></textarea>
                    </div>
                    <div style="display:flex; flex-direction:column; gap:8px;">
                        <div id="lc3d" style="height:245px;"></div>
                        <canvas id="lcDiag" width="360" height="160" style="width:100%; border-radius:10px;"></canvas>
                    </div>
                </div>
                <div class="row-wrap" style="justify-content:space-between;">
                    <div class="row-wrap">
                        <button class="secondary-btn" id="lcPrev">◀ Previous</button>
                        <button class="secondary-btn" id="lcNext">Next ▶</button>
                    </div>
                    <button class="primary-btn" id="lcDone">✔ Mark Lesson Completed</button>
                </div>
            </div>
        </div>
    `;
    const vp = mountPlant3DViewport(host.querySelector('#lc3d'), LEARNING_LESSONS[0].modelRef, true);
    const showLesson = () => {
        const m = LEARNING_LESSONS[idx];
        const done = state.completedLessons.includes(m.id);
        host.querySelector('#lcProgressLbl').textContent = `${state.completedLessons.length} of ${LEARNING_LESSONS.length} lessons completed`;
        host.querySelector('#lcTitle').textContent = m.title;
        host.querySelector('#lcSummary').textContent = m.summary;
        host.querySelector('#lcObj').value = m.objectives;
        host.querySelector('#lcBody').value = m.body;
        host.querySelector('#lcKeys').value = m.keyPoints;
        const pill = host.querySelector('#lcPill');
        pill.textContent = done ? 'COMPLETED' : 'IN PROGRESS';
        pill.className = done ? 'status-pill' : 'warning-pill';
        host.querySelector('#lcDone').textContent = done ? '✔ Completed (Undo)' : '✔ Mark Lesson Completed';
        vp.loadModel(m.modelRef);
        vp.highlightPart(m.partType);
        draw2DDiagram(host.querySelector('#lcDiag'), m.partType);

        const list = host.querySelector('#lcList');
        list.innerHTML = '';
        LEARNING_LESSONS.forEach((ls, i) => {
            const b = document.createElement('button');
            b.className = `part-btn ${i === idx ? 'active' : ''}`;
            b.style.textAlign = 'left';
            b.textContent = `${state.completedLessons.includes(ls.id) ? '✔' : '○'} ${ls.title}`;
            b.onclick = () => { idx = i; showLesson(); };
            list.appendChild(b);
        });
        host.querySelector('#lcPrev').disabled = idx <= 0;
        host.querySelector('#lcNext').disabled = idx >= LEARNING_LESSONS.length - 1;
    };
    host.querySelector('#lcPrev').onclick = () => { if (idx > 0) { idx--; showLesson(); } };
    host.querySelector('#lcNext').onclick = () => { if (idx + 1 < LEARNING_LESSONS.length) { idx++; showLesson(); } };
    host.querySelector('#lcDone').onclick = () => {
        const id = LEARNING_LESSONS[idx].id;
        if (state.completedLessons.includes(id)) state.completedLessons = state.completedLessons.filter(x => x !== id);
        else { state.completedLessons.push(id); logActivity(`Completed Lesson ${id}`); }
        saveState(); showLesson();
    };
    showLesson();
    return () => vp.dispose();
}

// ---- Module 7: Quiz & Assessment ----
function renderQuiz(host) {
    let qIdx = 0, score = 0;
    const renderQuestion = () => {
        if (qIdx >= QUIZ_QUESTIONS.length) {
            const pct = Math.round((score / QUIZ_QUESTIONS.length) * 100);
            state.quizHistory.unshift({ date: new Date().toLocaleString(), score, total: QUIZ_QUESTIONS.length, pct });
            if (state.quizHistory.length > 15) state.quizHistory.length = 15;
            logActivity(`Completed Quiz: ${score}/${QUIZ_QUESTIONS.length} (${pct}%)`);
            host.innerHTML = `
                <div class="card" style="text-align:center; padding:32px;">
                    <h2 style="color:#1B5E20;">Quiz Completed!</h2>
                    <div class="stat-value" style="margin:14px 0;">${score} / ${QUIZ_QUESTIONS.length} (${pct}%)</div>
                    <button class="primary-btn" id="qzRetry">↻ Retake Quiz</button>
                </div>
            `;
            host.querySelector('#qzRetry').onclick = () => { qIdx = 0; score = 0; renderQuestion(); };
            return;
        }
        const item = QUIZ_QUESTIONS[qIdx];
        host.innerHTML = `
            <div class="card" style="display:flex; flex-direction:column; gap:12px;">
                <div class="row-wrap" style="justify-content:space-between;">
                    <span class="status-pill">Question ${qIdx + 1} of ${QUIZ_QUESTIONS.length}</span>
                    <span class="status-pill">Current Score: ${score}</span>
                </div>
                <h3 style="color:#1B5E20;">${item.q}</h3>
                <div id="qzOpts" style="display:flex; flex-direction:column; gap:8px;">
                    ${item.opts.map((o, i) => `<button class="part-btn" data-i="${i}" style="text-align:left;">${String.fromCharCode(65 + i)}. ${o}</button>`).join('')}
                </div>
                <div id="qzFeedback" style="font-size:13px; font-weight:600;"></div>
                <button class="primary-btn" id="qzNext" style="align-self:flex-end;" disabled>Next Question ▶</button>
            </div>
        `;
        let answered = false;
        host.querySelector('#qzOpts').onclick = e => {
            if (answered) return;
            const btn = e.target.closest('button');
            if (!btn) return;
            answered = true;
            const chosen = Number(btn.dataset.i);
            const fb = host.querySelector('#qzFeedback');
            if (chosen === item.ans) {
                score++;
                btn.style.background = '#C8E6C9';
                fb.style.color = '#1B5E20';
                fb.textContent = '✔ Correct! ' + item.exp;
            } else {
                btn.style.background = '#FFCDD2';
                fb.style.color = '#C62828';
                fb.textContent = '✘ Incorrect. ' + item.exp;
            }
            host.querySelector('#qzNext').disabled = false;
        };
        host.querySelector('#qzNext').onclick = () => { qIdx++; renderQuestion(); };
    };
    renderQuestion();
    return null;
}

// ---- Module 8: Reports ----
function renderReports(host) {
    host.innerHTML = `
        <div class="grid-2">
            <div class="card">
                <div class="section-heading">Species by Category</div>
                <canvas id="repChart" width="450" height="240" style="width:100%;"></canvas>
            </div>
            <div class="card">
                <div class="section-heading">Recent Quiz Attempts</div>
                ${state.quizHistory.length
                    ? `<table class="data-table"><thead><tr><th>Date</th><th>Score</th><th>Percent</th></tr></thead><tbody>${state.quizHistory.map(q => `<tr><td>${q.date}</td><td>${q.score}/${q.total}</td><td><b>${q.pct}%</b></td></tr>`).join('')}</tbody></table>`
                    : '<p style="font-size:13px; color:#546E5A;">No quiz attempts recorded yet.</p>'}
            </div>
        </div>
    `;
    const c = host.querySelector('#repChart');
    const ctx = c.getContext('2d');
    const counts = {};
    state.plants.forEach(p => { counts[p.category] = (counts[p.category] || 0) + 1; });
    const entries = Object.entries(counts);
    ctx.fillStyle = '#F7FBF8'; ctx.fillRect(0, 0, c.width, c.height);
    const maxV = Math.max(1, ...entries.map(e => e[1]));
    entries.forEach(([cat, val], i) => {
        const bw = Math.min(72, (c.width - 60) / entries.length - 16);
        const x = 35 + i * (bw + 18);
        const bh = (val / maxV) * 140;
        ctx.fillStyle = '#2E7D32';
        ctx.fillRect(x, 180 - bh, bw, bh);
        ctx.fillStyle = '#1B5E20';
        ctx.font = 'bold 12px Segoe UI, sans-serif';
        ctx.fillText(String(val), x + bw / 2 - 4, 174 - bh);
        ctx.font = '11px Segoe UI, sans-serif';
        ctx.fillText(cat.slice(0, 12), x, 202);
    });
    return null;
}

// ---- Module 9: Admin Panel ----
function renderAdmin(host) {
    host.innerHTML = `
        <div class="card" style="display:flex; flex-direction:column; gap:10px;">
            <div class="section-heading" style="margin:0;">Add New Botanical Specimen</div>
            <div class="row-wrap">
                <input type="text" id="adName" placeholder="Common Name">
                <input type="text" id="adSci" placeholder="Scientific Name">
                <input type="text" id="adCat" placeholder="Category" value="Ornamental Shrubs">
                <input type="text" id="adMarker" placeholder="Marker Code (e.g. MK-CUS-07)">
                <button class="primary-btn" id="adSave">+ Save Plant</button>
                <button class="danger-btn" id="adReset">Reset Demo Data</button>
            </div>
        </div>
        <div class="card">
            <div class="section-heading">Manage Plant Records</div>
            <table class="data-table"><thead><tr><th>Name</th><th>Scientific</th><th>Category</th><th>Marker</th><th>Delete</th></tr></thead><tbody id="adBody"></tbody></table>
        </div>
    `;
    const drawTable = () => {
        const tb = host.querySelector('#adBody');
        tb.innerHTML = '';
        state.plants.forEach(p => {
            const tr = document.createElement('tr');
            tr.innerHTML = `<td><b>${p.commonName}</b></td><td><i>${p.scientificName}</i></td><td>${p.category}</td><td>${p.markerCode}</td><td><button class="danger-btn">Delete</button></td>`;
            tr.querySelector('button').onclick = () => {
                state.plants = state.plants.filter(x => x.id !== p.id);
                saveState(); drawTable();
            };
            tb.appendChild(tr);
        });
    };
    host.querySelector('#adSave').onclick = () => {
        const commonName = host.querySelector('#adName').value.trim();
        const scientificName = host.querySelector('#adSci').value.trim();
        if (!commonName || !scientificName) return;
        state.plants.push({
            id: Date.now(), commonName, scientificName,
            category: host.querySelector('#adCat').value.trim() || 'Custom Species',
            markerCode: host.querySelector('#adMarker').value.trim() || 'MK-HIB-03',
            modelRef: 'MODEL_HIBISCUS', markerImg: './markers/MK-HIB-03_Hibiscus.png',
            description: 'Custom botanical record created in BotaniX AR Admin Panel.',
            habitat: 'Garden / Greenhouse', uses: 'Educational study'
        });
        logActivity(`Added plant record: ${commonName}`);
        drawTable();
    };
    host.querySelector('#adReset').onclick = () => {
        state.plants = structuredClone(DEFAULT_PLANTS);
        saveState(); drawTable();
    };
    drawTable();
    return null;
}

// ---- Module 10: Settings ----
function renderSettings(host) {
    host.innerHTML = `
        <div class="card" style="max-width:540px; display:flex; flex-direction:column; gap:12px;">
            <div class="section-heading" style="margin:0;">Application Preferences</div>
            <label>Learner Name:<br><input type="text" id="stName" value="${state.settings.learnerName}" style="width:100%; margin-top:4px;"></label>
            <label>AR Marker Detection Confidence Threshold (0.55 - 0.95):<br>
                <input type="text" id="stThresh" value="${state.settings.threshold}" style="width:140px; margin-top:4px;">
            </label>
            <label class="row-wrap"><input type="checkbox" id="stRot" ${state.settings.autoRotate3d ? 'checked' : ''}> Auto-rotate 3D models by default</label>
            <button class="primary-btn" id="stSave" style="align-self:flex-start;">✔ Save Settings</button>
        </div>
    `;
    host.querySelector('#stSave').onclick = () => {
        state.settings.learnerName = host.querySelector('#stName').value.trim() || 'Botany Student';
        state.settings.threshold = Math.max(0.55, Math.min(0.95, parseFloat(host.querySelector('#stThresh').value) || 0.70));
        state.settings.autoRotate3d = host.querySelector('#stRot').checked;
        detector.setConfidenceThreshold(state.settings.threshold);
        logActivity('Updated application settings');
        alert('Settings saved to browser localStorage.');
    };
    return null;
}

// ---- Boot ----
document.getElementById('navList').addEventListener('click', e => {
    const btn = e.target.closest('.nav-btn');
    if (btn?.dataset?.view) navigateTo(btn.dataset.view);
});
document.getElementById('closeMarkersModal').onclick = () => {
    document.getElementById('markersModal').classList.add('hidden');
};
navigateTo('dashboard');
