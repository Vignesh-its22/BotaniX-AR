import * as THREE from 'three';

const MAT_CACHE = new Map();

function mat(hex, shininess = 32) {
    const key = `${hex}|${shininess}`;
    if (!MAT_CACHE.has(key)) {
        MAT_CACHE.set(key, new THREE.MeshPhongMaterial({
            color: new THREE.Color(hex),
            shininess,
            specular: new THREE.Color(0x262626),
            side: THREE.DoubleSide
        }));
    }
    return MAT_CACHE.get(key);
}

const HIGHLIGHT_MAT = new THREE.MeshPhongMaterial({
    color: new THREE.Color('#0091EA'),
    specular: new THREE.Color('#40C4FF'),
    shininess: 48,
    side: THREE.DoubleSide
});

function tagGroup(group, partType) {
    group.userData.partType = partType;
    group.traverse(obj => {
        if (obj.isMesh) {
            obj.userData.partType = partType;
            obj.userData.origMaterial = obj.material;
        }
    });
}

function makePetal(len, width, material, cup = 0.25) {
    const geom = new THREE.SphereGeometry(width * 0.5, 14, 10);
    geom.scale(1.0, len / Math.max(0.1, width), cup);
    const m = new THREE.Mesh(geom, material);
    m.position.y = len * 0.5;
    return m;
}

function makeLeaf(len, width, leafMat, stemMat) {
    const g = new THREE.Group();
    const pet = new THREE.Mesh(new THREE.CylinderGeometry(0.06, 0.06, len * 0.26, 8), stemMat);
    pet.rotation.z = -Math.PI / 2;
    pet.position.x = len * 0.13;
    const bladeGeom = new THREE.SphereGeometry(width * 0.52, 14, 10);
    bladeGeom.scale((len * 0.44) / Math.max(0.1, width * 0.52), 0.18, 1.0);
    const blade = new THREE.Mesh(bladeGeom, leafMat);
    blade.position.x = len * 0.62;
    g.add(pet, blade);
    return g;
}

function addRoots(group, rootMat, taproot = true) {
    const collar = new THREE.Mesh(new THREE.SphereGeometry(0.26, 12, 10), rootMat);
    collar.scale.y = 0.7;
    collar.position.y = -2.2;
    group.add(collar);

    if (taproot) {
        const tap = new THREE.Mesh(new THREE.CylinderGeometry(0.22, 0.08, 2.2, 12), rootMat);
        tap.position.y = -3.3;
        group.add(tap);
    }
    const count = taproot ? 7 : 8;
    for (let i = 0; i < count; i++) {
        const yaw = (i / count) * Math.PI * 2;
        const strand = new THREE.Mesh(new THREE.CylinderGeometry(0.09, 0.05, 1.9, 10), rootMat);
        strand.position.set(Math.cos(yaw) * 0.42, -3.0 - (i % 3) * 0.22, Math.sin(yaw) * 0.42);
        strand.rotation.y = -yaw;
        strand.rotation.z = taproot ? 0.85 : 0.55;
        group.add(strand);
    }
}

export function buildPlant3D(modelRef) {
    const root = new THREE.Group();
    const gRoot = new THREE.Group();
    const gStem = new THREE.Group();
    const gLeaf = new THREE.Group();
    const gFlower = new THREE.Group();
    const gFruit = new THREE.Group();
    const gSeed = new THREE.Group();

    const ref = (modelRef || 'MODEL_HIBISCUS').toUpperCase();

    if (ref === 'MODEL_SUNFLOWER') {
        const rMat = mat('#795548'), sMat = mat('#2E7D32'), lMat = mat('#43A047'),
              pMat = mat('#FFB300', 36), dMat = mat('#4E342E'), fMat = mat('#5D4037'), sdMat = mat('#8D6E63');
        addRoots(gRoot, rMat, true);
        const stem = new THREE.Mesh(new THREE.CylinderGeometry(0.24, 0.28, 5.2, 14), sMat);
        stem.position.y = 0.4;
        gStem.add(stem);
        for (let i = 0; i < 6; i++) {
            const lf = makeLeaf(1.4, 0.78, lMat, sMat);
            lf.position.y = -1.3 + i * 0.68;
            lf.rotation.y = i * 2.05;
            lf.rotation.z = 0.25;
            gLeaf.add(lf);
        }
        const head = new THREE.Group();
        head.position.y = 3.1;
        head.rotation.x = 0.42;
        const disc = new THREE.Mesh(new THREE.CylinderGeometry(0.92, 0.92, 0.36, 20), dMat);
        disc.rotation.x = Math.PI / 2;
        head.add(disc);
        for (let i = 0; i < 20; i++) {
            const p = makePetal(1.05, 0.34, pMat, 0.22);
            const pivot = new THREE.Group();
            pivot.rotation.z = (i / 20) * Math.PI * 2;
            p.position.y += 0.65;
            pivot.add(p);
            head.add(pivot);
        }
        gFlower.add(head);
        for (let i = 0; i < 6; i++) {
            const a = (i / 6) * Math.PI * 2;
            const hull = new THREE.Mesh(new THREE.SphereGeometry(0.14, 10, 8), fMat);
            hull.position.set(Math.cos(a) * 0.55, 3.1 + Math.sin(a) * 0.45, 0.24);
            gFruit.add(hull);
            const s = new THREE.Mesh(new THREE.SphereGeometry(0.10, 10, 8), sdMat);
            s.position.set(Math.cos(a + 0.3) * 0.32, 3.1 + Math.sin(a + 0.3) * 0.28, 0.30);
            gSeed.add(s);
        }
    } else if (ref === 'MODEL_ROSE') {
        const rMat = mat('#795548'), sMat = mat('#27632A'), tMat = mat('#795548'),
              lMat = mat('#3D9B45'), pMat = mat('#D81B60', 36), ipMat = mat('#AD1457', 36),
              hMat = mat('#E53935'), sdMat = mat('#C87D14');
        addRoots(gRoot, rMat, false);
        const stem = new THREE.Mesh(new THREE.CylinderGeometry(0.20, 0.23, 5.2, 14), sMat);
        stem.position.y = 0.4;
        gStem.add(stem);
        for (let i = 0; i < 6; i++) {
            const th = new THREE.Mesh(new THREE.ConeGeometry(0.06, 0.26, 8), tMat);
            const ang = i * 1.65;
            th.position.set(Math.cos(ang) * 0.24, -1.4 + i * 0.6, Math.sin(ang) * 0.24);
            th.rotation.z = -Math.PI / 3;
            th.rotation.y = -ang;
            gStem.add(th);
        }
        for (let i = 0; i < 5; i++) {
            const lf = makeLeaf(1.15, 0.62, lMat, sMat);
            lf.position.y = -1.2 + i * 0.72;
            lf.rotation.y = i * 2.2;
            lf.rotation.z = 0.22;
            gLeaf.add(lf);
        }
        const calyx = new THREE.Mesh(new THREE.SphereGeometry(0.36, 12, 10), sMat);
        calyx.position.y = 2.8;
        gFlower.add(calyx);
        for (let ring = 0; ring < 3; ring++) {
            const count = 5 + ring * 3;
            for (let i = 0; i < count; i++) {
                const ang = (i / count) * Math.PI * 2 + ring * 0.4;
                const pt = new THREE.Mesh(new THREE.SphereGeometry(0.32 + ring * 0.1, 12, 10), ring === 0 ? ipMat : pMat);
                pt.scale.set(0.95, 1.25, 0.28);
                const rad = 0.22 + ring * 0.24;
                pt.position.set(Math.sin(ang) * rad, 3.15 + ring * 0.05, Math.cos(ang) * rad);
                pt.rotation.y = ang;
                pt.rotation.x = 0.35 + ring * 0.25;
                gFlower.add(pt);
            }
        }
        const hip = new THREE.Mesh(new THREE.SphereGeometry(0.34, 12, 10), hMat);
        hip.scale.y = 1.3;
        hip.position.set(0.85, 1.5, 0);
        gFruit.add(hip);
        for (let i = 0; i < 3; i++) {
            const s = new THREE.Mesh(new THREE.SphereGeometry(0.10, 8, 8), sdMat);
            s.position.set(0.75 + i * 0.11, 1.5, 0.36);
            gSeed.add(s);
        }
    } else if (ref === 'MODEL_TULSI') {
        const rMat = mat('#795548'), sMat = mat('#6A1B9A'), lMat = mat('#388E3C'),
              fMat = mat('#8E24AA'), nMat = mat('#5D4037'), sdMat = mat('#795548');
        addRoots(gRoot, rMat, false);
        const stem = new THREE.Mesh(new THREE.BoxGeometry(0.32, 5.1, 0.32), sMat);
        stem.position.y = 0.35;
        gStem.add(stem);
        for (let t = 0; t < 4; t++) {
            for (let side = 0; side < 2; side++) {
                const lf = makeLeaf(1.1, 0.62, lMat, sMat);
                lf.position.y = -1.2 + t * 0.72;
                lf.rotation.y = (t % 2 === 0 ? 0 : Math.PI / 2) + side * Math.PI;
                lf.rotation.z = 0.24;
                gLeaf.add(lf);
            }
        }
        for (let w = 0; w < 5; w++) {
            for (let k = 0; k < 6; k++) {
                const a = (k / 6) * Math.PI * 2 + w * 0.25;
                const fl = new THREE.Mesh(new THREE.SphereGeometry(0.16, 10, 8), fMat);
                fl.position.set(Math.cos(a) * 0.28, 2.3 + w * 0.42, Math.sin(a) * 0.28);
                gFlower.add(fl);
            }
        }
        for (let i = 0; i < 4; i++) {
            const c = new THREE.Mesh(new THREE.SphereGeometry(0.15, 8, 8), nMat);
            c.position.set((i % 2 === 0 ? 1 : -1) * 0.32, 1.7 + i * 0.2, 0);
            gFruit.add(c);
            const s = new THREE.Mesh(new THREE.SphereGeometry(0.10, 8, 8), sdMat);
            s.position.set(0.38 + i * 0.08, 1.7, 0.24);
            gSeed.add(s);
        }
    } else if (ref === 'MODEL_MANGO' || ref === 'MODEL_NEEM') {
        const isMango = ref === 'MODEL_MANGO';
        const rMat = mat('#6D4C41'), sMat = mat(isMango ? '#5D4037' : '#4E342E'),
              lMat = mat(isMango ? '#2E7D32' : '#388E3C'),
              fMat = mat(isMango ? '#FFB300' : '#FBC02D'),
              frMat = mat(isMango ? '#F57C00' : '#689F38'),
              sdMat = mat(isMango ? '#8D6E63' : '#795548');
        addRoots(gRoot, rMat, true);
        const trunk = new THREE.Mesh(new THREE.CylinderGeometry(0.34, 0.40, 4.6, 14), sMat);
        trunk.position.y = 0.05;
        gStem.add(trunk);
        for (let i = 0; i < 4; i++) {
            const ang = (i / 4) * Math.PI * 2 + 0.4;
            const br = new THREE.Mesh(new THREE.CylinderGeometry(0.15, 0.20, 1.9, 10), sMat);
            br.position.set(Math.cos(ang) * 0.62, 1.95, Math.sin(ang) * 0.62);
            br.rotation.y = -ang;
            br.rotation.z = -0.85;
            gStem.add(br);
        }
        for (let i = 0; i < 12; i++) {
            const ang = (i / 12) * Math.PI * 2;
            const lf = makeLeaf(1.25, isMango ? 0.48 : 0.36, lMat, sMat);
            lf.position.set(Math.cos(ang) * 0.55, 2.2 + (i % 3) * 0.42, Math.sin(ang) * 0.55);
            lf.rotation.y = -ang;
            lf.rotation.z = -0.22;
            gLeaf.add(lf);
        }
        for (let i = 0; i < 10; i++) {
            const fl = new THREE.Mesh(new THREE.SphereGeometry(0.14, 10, 8), fMat);
            fl.position.set(-0.45 + (i % 4) * 0.30, 3.35 + Math.floor(i / 4) * 0.28, (i % 2 === 0 ? 1 : -1) * 0.25);
            gFlower.add(fl);
        }
        for (let i = 0; i < 3; i++) {
            const ang = (i / 3) * Math.PI * 2;
            const fr = new THREE.Mesh(new THREE.SphereGeometry(isMango ? 0.44 : 0.24, 12, 10), frMat);
            fr.scale.y = 1.38;
            fr.position.set(Math.cos(ang) * 1.05, 1.25, Math.sin(ang) * 1.05);
            gFruit.add(fr);
        }
        const sd = new THREE.Mesh(new THREE.SphereGeometry(0.24, 10, 10), sdMat);
        sd.scale.set(1.0, 1.35, 0.6);
        sd.position.set(1.05, 1.25, 0.48);
        gSeed.add(sd);
    } else {
        // Default & Hibiscus: explicit vivid Hibiscus colors
        const rMat = mat('#795548'), sMat = mat('#27632A'), lMat = mat('#3D9B45'),
              pMat = mat('#E91E63', 38), cMat = mat('#FFC107', 42),
              capMat = mat('#6D4C41'), sdMat = mat('#5D4037');
        addRoots(gRoot, rMat, true);
        const stem = new THREE.Mesh(new THREE.CylinderGeometry(0.22, 0.25, 5.2, 14), sMat);
        stem.position.y = 0.4;
        gStem.add(stem);
        for (let i = 0; i < 7; i++) {
            const lf = makeLeaf(1.3, 0.76, lMat, sMat);
            lf.position.y = -1.4 + i * 0.60;
            lf.rotation.y = i * 1.9 + 0.3;
            lf.rotation.z = 0.26;
            lf.rotation.x = 0.28;
            gLeaf.add(lf);
        }
        const bloom = new THREE.Group();
        bloom.position.set(0, 3.1, 0.15);
        bloom.rotation.x = 0.56;
        const calyx = new THREE.Mesh(new THREE.SphereGeometry(0.36, 12, 10), sMat);
        calyx.position.z = -0.22;
        bloom.add(calyx);
        for (let i = 0; i < 5; i++) {
            const pivot = new THREE.Group();
            pivot.rotation.z = (i / 5) * Math.PI * 2;
            const petal = makePetal(1.32, 0.92, pMat, 0.22);
            petal.rotation.x = -0.42;
            pivot.add(petal);
            bloom.add(pivot);
        }
        const centre = new THREE.Mesh(new THREE.SphereGeometry(0.36, 14, 12), cMat);
        centre.scale.z = 0.45;
        centre.position.z = 0.14;
        const col = new THREE.Mesh(new THREE.CylinderGeometry(0.09, 0.11, 1.15, 10), pMat);
        col.rotation.x = Math.PI / 2;
        col.position.z = 0.68;
        bloom.add(centre, col);
        for (let i = 0; i < 10; i++) {
            const a = (i / 10) * Math.PI * 2;
            const anth = new THREE.Mesh(new THREE.SphereGeometry(0.11, 8, 8), cMat);
            anth.position.set(Math.cos(a) * 0.22, Math.sin(a) * 0.22, 0.96 + (i % 3) * 0.12);
            bloom.add(anth);
        }
        gFlower.add(bloom);
        const cap = new THREE.Mesh(new THREE.SphereGeometry(0.35, 12, 10), capMat);
        cap.scale.y = 1.25;
        cap.position.set(-0.82, 1.5, 0);
        gFruit.add(cap);
        for (let i = 0; i < 4; i++) {
            const s = new THREE.Mesh(new THREE.SphereGeometry(0.11, 8, 8), sdMat);
            s.position.set(-0.92 + (i - 1.5) * 0.12, 1.48 + (i % 2) * 0.11, 0.36);
            gSeed.add(s);
        }
    }

    tagGroup(gRoot, 'ROOT');
    tagGroup(gStem, 'STEM');
    tagGroup(gLeaf, 'LEAF');
    tagGroup(gFlower, 'FLOWER');
    tagGroup(gFruit, 'FRUIT');
    tagGroup(gSeed, 'SEED');

    root.add(gRoot, gStem, gLeaf, gFlower, gFruit, gSeed);
    return root;
}

export function highlightPlantPart(plantGroup, partType) {
    if (!plantGroup) return;
    plantGroup.children.forEach(partGrp => {
        const isSel = partType && partGrp.userData.partType === partType;
        partGrp.scale.setScalar(isSel ? 1.12 : 1.0);
        partGrp.traverse(obj => {
            if (obj.isMesh) {
                obj.material = isSel ? HIGHLIGHT_MAT : (obj.userData.origMaterial || obj.material);
            }
        });
    });
}

export function buildFlower3D(flowerId) {
    const id = (flowerId || 'hibiscus').toLowerCase();
    const g = new THREE.Group();
    const stemMat = mat('#2E7D32');
    const leafMat = mat('#3D9B45');

    // Stem + calyx + leaves shared foundation
    const stem = new THREE.Mesh(new THREE.CylinderGeometry(0.10, 0.13, 2.2, 12), mat(id === 'hibiscus' ? '#27632A' : '#2E7D32'));
    stem.position.y = -0.35;
    g.add(stem);

    for (let side = -1; side <= 1; side += 2) {
        const lf = makeLeaf(0.95, 0.52, leafMat, stemMat);
        lf.position.y = -0.75;
        lf.rotation.z = side * 0.65;
        lf.rotation.y = side === 1 ? 0.25 : Math.PI - 0.25;
        g.add(lf);
    }

    const head = new THREE.Group();
    head.position.y = 0.82;
    head.rotation.x = 0.52;

    if (id === 'hibiscus') {
        const pMat = mat('#E91E63', 38), cMat = mat('#FFC107', 42);
        for (let i = 0; i < 5; i++) {
            const pv = new THREE.Group();
            pv.rotation.z = (i / 5) * Math.PI * 2;
            const pt = makePetal(1.05, 0.78, pMat, 0.22);
            pt.rotation.x = -0.4;
            pv.add(pt);
            head.add(pv);
        }
        const disc = new THREE.Mesh(new THREE.SphereGeometry(0.28, 12, 10), cMat);
        disc.scale.z = 0.45;
        const col = new THREE.Mesh(new THREE.CylinderGeometry(0.07, 0.08, 0.9, 8), pMat);
        col.rotation.x = Math.PI / 2;
        col.position.z = 0.48;
        head.add(disc, col);
        for (let i = 0; i < 8; i++) {
            const a = (i / 8) * Math.PI * 2;
            const an = new THREE.Mesh(new THREE.SphereGeometry(0.09, 8, 8), cMat);
            an.position.set(Math.cos(a) * 0.18, Math.sin(a) * 0.18, 0.80);
            head.add(an);
        }
    } else if (id === 'rose') {
        const outer = mat('#D81B60'), inner = mat('#AD1457'), cMat = mat('#FFB300');
        for (let ring = 0; ring < 3; ring++) {
            const n = 5 + ring * 2;
            for (let i = 0; i < n; i++) {
                const a = (i / n) * Math.PI * 2 + ring * 0.4;
                const pt = new THREE.Mesh(new THREE.SphereGeometry(0.24 + ring * 0.08, 10, 10), ring === 0 ? inner : outer);
                pt.scale.set(0.95, 1.2, 0.30);
                const r = 0.14 + ring * 0.18;
                pt.position.set(Math.sin(a) * r, Math.cos(a) * r, -ring * 0.06);
                pt.rotation.z = -a;
                head.add(pt);
            }
        }
        head.add(new THREE.Mesh(new THREE.SphereGeometry(0.16, 10, 10), cMat));
    } else if (id === 'sunflower') {
        const pMat = mat('#FFB300'), dMat = mat('#4E342E');
        const disc = new THREE.Mesh(new THREE.CylinderGeometry(0.55, 0.55, 0.22, 16), dMat);
        disc.rotation.x = Math.PI / 2;
        head.add(disc);
        for (let i = 0; i < 18; i++) {
            const pv = new THREE.Group();
            pv.rotation.z = (i / 18) * Math.PI * 2;
            const pt = makePetal(0.75, 0.25, pMat, 0.2);
            pt.position.y += 0.40;
            pv.add(pt);
            head.add(pv);
        }
    } else if (id === 'lotus') {
        const outer = mat('#EC407A'), inner = mat('#F48FB1'), pod = mat('#FDD835');
        for (let i = 0; i < 8; i++) {
            const pv = new THREE.Group();
            pv.rotation.z = (i / 8) * Math.PI * 2;
            const pt = makePetal(0.95, 0.48, outer, 0.3);
            pt.rotation.x = -0.65;
            pv.add(pt);
            head.add(pv);
        }
        for (let i = 0; i < 6; i++) {
            const pv = new THREE.Group();
            pv.rotation.z = (i / 6) * Math.PI * 2 + 0.3;
            const pt = makePetal(0.78, 0.42, inner, 0.3);
            pt.rotation.x = -0.35;
            pv.add(pt);
            head.add(pv);
        }
        const receptacle = new THREE.Mesh(new THREE.CylinderGeometry(0.34, 0.22, 0.35, 14), pod);
        receptacle.rotation.x = Math.PI / 2;
        receptacle.position.z = 0.20;
        head.add(receptacle);
    } else if (id === 'tulip') {
        head.rotation.x = 0.25;
        const p1 = mat('#E53935'), p2 = mat('#FF7043'), cMat = mat('#FFB300');
        for (let i = 0; i < 6; i++) {
            const pv = new THREE.Group();
            pv.rotation.z = (i / 6) * Math.PI * 2;
            const pt = makePetal(1.05, 0.62, i % 2 === 0 ? p1 : p2, 0.32);
            pt.rotation.x = -0.30;
            pv.add(pt);
            head.add(pv);
        }
        head.add(new THREE.Mesh(new THREE.SphereGeometry(0.18, 10, 10), cMat));
    } else if (id === 'jasmine') {
        const pMat = mat('#F5F5F5'), cMat = mat('#FFC107');
        [[0, 0, 0], [-0.45, -0.35, -0.1], [0.45, -0.30, -0.1]].forEach(([ox, oy, oz]) => {
            const fl = new THREE.Group();
            fl.position.set(ox, oy, oz);
            for (let i = 0; i < 6; i++) {
                const pv = new THREE.Group();
                pv.rotation.z = (i / 6) * Math.PI * 2;
                pv.add(makePetal(0.55, 0.22, pMat, 0.18));
                fl.add(pv);
            }
            fl.add(new THREE.Mesh(new THREE.SphereGeometry(0.14, 8, 8), cMat));
            head.add(fl);
        });
    } else if (id === 'orchid') {
        const wMat = mat('#9C27B0'), sMat = mat('#BA68C8'), lipMat = mat('#E91E63'), gMat = mat('#FFD54F');
        const dorsal = makePetal(0.85, 0.42, sMat, 0.2);
        head.add(dorsal);
        for (let side = -1; side <= 1; side += 2) {
            const wPv = new THREE.Group();
            wPv.rotation.z = side * 1.32;
            wPv.add(makePetal(0.92, 0.72, wMat, 0.22));
            head.add(wPv);
            const sPv = new THREE.Group();
            sPv.rotation.z = side * 2.55;
            sPv.add(makePetal(0.80, 0.36, sMat, 0.2));
            head.add(sPv);
        }
        const lip = makePetal(0.60, 0.56, lipMat, 0.35);
        lip.rotation.z = Math.PI;
        lip.position.y = -0.35;
        lip.position.z = 0.18;
        const col = new THREE.Mesh(new THREE.SphereGeometry(0.18, 10, 10), gMat);
        col.position.z = 0.20;
        head.add(lip, col);
    } else if (id === 'marigold') {
        const oMat = mat('#FF6D00'), gMat = mat('#FFA000'), cMat = mat('#E65100');
        for (let tier = 0; tier < 3; tier++) {
            const n = 10 - tier * 2;
            for (let i = 0; i < n; i++) {
                const pv = new THREE.Group();
                pv.rotation.z = (i / n) * Math.PI * 2 + tier * 0.25;
                const pt = makePetal(0.65 - tier * 0.12, 0.42 - tier * 0.06, tier % 2 === 0 ? oMat : gMat, 0.28);
                pt.rotation.x = -0.65 + tier * 0.22;
                pt.position.z = tier * 0.12;
                pv.add(pt);
                head.add(pv);
            }
        }
        const core = new THREE.Mesh(new THREE.SphereGeometry(0.24, 10, 10), cMat);
        core.position.z = 0.26;
        head.add(core);
    } else if (id === 'lily') {
        const p1 = mat('#F48FB1'), p2 = mat('#EC407A'), stMat = mat('#7CB342'), anMat = mat('#6D4C41');
        for (let i = 0; i < 6; i++) {
            const pv = new THREE.Group();
            pv.rotation.z = (i / 6) * Math.PI * 2;
            const pt = makePetal(1.12, 0.44, i % 2 === 0 ? p1 : p2, 0.25);
            pt.rotation.x = -0.52;
            pv.add(pt);
            head.add(pv);
        }
        for (let i = 0; i < 5; i++) {
            const a = (i / 5) * Math.PI * 2;
            const fil = new THREE.Mesh(new THREE.CylinderGeometry(0.03, 0.03, 0.68, 6), stMat);
            fil.rotation.x = Math.PI / 2;
            fil.position.set(Math.cos(a) * 0.18, Math.sin(a) * 0.18, 0.34);
            const an = new THREE.Mesh(new THREE.SphereGeometry(0.08, 8, 8), anMat);
            an.position.set(Math.cos(a) * 0.24, Math.sin(a) * 0.24, 0.68);
            head.add(fil, an);
        }
    } else {
        // Daisy
        const pMat = mat('#F5F5F5'), dMat = mat('#FFD600');
        for (let i = 0; i < 18; i++) {
            const pv = new THREE.Group();
            pv.rotation.z = (i / 18) * Math.PI * 2;
            const pt = makePetal(0.88, 0.24, pMat, 0.16);
            pt.position.y += 0.22;
            pv.add(pt);
            head.add(pv);
        }
        const dome = new THREE.Mesh(new THREE.SphereGeometry(0.40, 14, 12), dMat);
        dome.scale.z = 0.45;
        dome.position.z = 0.12;
        head.add(dome);
    }

    g.add(head);
    return g;
}

export function renderFlowerThumbnail(flowerId) {
    const renderer = new THREE.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true });
    renderer.setSize(120, 120);
    renderer.setClearColor(new THREE.Color('#E8F5E9'), 1.0);

    const scene = new THREE.Scene();
    scene.add(new THREE.AmbientLight(0xffffff, 0.65));
    const dir = new THREE.DirectionalLight(0xfffdf6, 1.1);
    dir.position.set(4, 6, 8);
    scene.add(dir);

    const model = buildFlower3D(flowerId);
    model.rotation.y = 0.35;
    scene.add(model);

    const cam = new THREE.PerspectiveCamera(35, 1, 0.1, 50);
    cam.position.set(0, 0.15, 5.2);
    renderer.render(scene, cam);
    const dataUrl = renderer.domElement.toDataURL('image/png');
    renderer.dispose();
    return dataUrl;
}
