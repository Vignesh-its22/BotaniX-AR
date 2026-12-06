import { MARKER_GRIDS } from './data.js';

function rotate90CW(grid) {
    const n = grid.length;
    const out = Array.from({ length: n }, () => new Array(n));
    for (let r = 0; r < n; r++) {
        for (let c = 0; c < n; c++) {
            out[c][n - 1 - r] = grid[r][c];
        }
    }
    return out;
}

function hamming(a, b) {
    let d = 0;
    for (let r = 0; r < 4; r++) {
        for (let c = 0; c < 4; c++) {
            if (a[r][c] !== b[r][c]) d++;
        }
    }
    return d;
}

/**
 * Pure-JS 6x6 fiducial quad detector for BotaniX AR markers.
 * Operates on a 320x240 downsampled luminance buffer for 30+ FPS live webcam tracking.
 */
export class BrowserMarkerDetector {
    constructor(getPlantsFn) {
        this.getPlants = getPlantsFn;
        this.confidenceThreshold = 0.70;
        this.workCanvas = document.createElement('canvas');
        this.workCanvas.width = 320;
        this.workCanvas.height = 240;
        this.workCtx = this.workCanvas.getContext('2d', { willReadFrequently: true });
    }

    setConfidenceThreshold(val) {
        this.confidenceThreshold = Math.max(0.55, Math.min(0.95, val));
    }

    detectAll(sourceCanvasOrVideo, srcWidth = 640, srcHeight = 480) {
        const w = 320;
        const h = 240;
        this.workCtx.drawImage(sourceCanvasOrVideo, 0, 0, w, h);
        const imgData = this.workCtx.getImageData(0, 0, w, h).data;

        const gray = new Uint8Array(w * h);
        for (let i = 0, p = 0; i < gray.length; i++, p += 4) {
            gray[i] = (imgData[p] * 77 + imgData[p + 1] * 150 + imgData[p + 2] * 29) >> 8;
        }

        // Integral image for O(1) adaptive threshold
        const integral = new Int32Array((w + 1) * (h + 1));
        for (let y = 1; y <= h; y++) {
            let rowSum = 0;
            for (let x = 1; x <= w; x++) {
                rowSum += gray[(y - 1) * w + (x - 1)];
                integral[y * (w + 1) + x] = integral[(y - 1) * (w + 1) + x] + rowSum;
            }
        }

        const bin = new Uint8Array(w * h);
        const r = 11;
        for (let y = 0; y < h; y++) {
            const y0 = Math.max(0, y - r);
            const y1 = Math.min(h - 1, y + r);
            for (let x = 0; x < w; x++) {
                const x0 = Math.max(0, x - r);
                const x1 = Math.min(w - 1, x + r);
                const area = (x1 - x0 + 1) * (y1 - y0 + 1);
                const sum = integral[(y1 + 1) * (w + 1) + (x1 + 1)]
                    - integral[y0 * (w + 1) + (x1 + 1)]
                    - integral[(y1 + 1) * (w + 1) + x0]
                    + integral[y0 * (w + 1) + x0];
                bin[y * w + x] = gray[y * w + x] < (sum / area - 8) ? 1 : 0;
            }
        }

        // Connected components on dark foreground
        const visited = new Uint8Array(w * h);
        const queue = new Int32Array(w * h);
        const detections = [];
        const scaleX = srcWidth / w;
        const scaleY = srcHeight / h;

        for (let idx = 0; idx < w * h; idx++) {
            if (bin[idx] !== 1 || visited[idx]) continue;

            let qHead = 0, qTail = 0;
            queue[qTail++] = idx;
            visited[idx] = 1;

            let minX = w, minY = h, maxX = 0, maxY = 0, count = 0;
            let tlPt = null, trPt = null, brPt = null, blPt = null;
            let minSum = 1e9, maxSum = -1e9, minDiff = 1e9, maxDiff = -1e9;

            while (qHead < qTail) {
                const cur = queue[qHead++];
                const cx = cur % w;
                const cy = (cur / w) | 0;
                count++;
                if (cx < minX) minX = cx;
                if (cx > maxX) maxX = cx;
                if (cy < minY) minY = cy;
                if (cy > maxY) maxY = cy;

                const sum = cx + cy;
                const diff = cx - cy;
                if (sum < minSum) { minSum = sum; tlPt = { x: cx, y: cy }; }
                if (sum > maxSum) { maxSum = sum; brPt = { x: cx, y: cy }; }
                if (diff > maxDiff) { maxDiff = diff; trPt = { x: cx, y: cy }; }
                if (diff < minDiff) { minDiff = diff; blPt = { x: cx, y: cy }; }

                if (cx > 0 && bin[cur - 1] === 1 && !visited[cur - 1]) { visited[cur - 1] = 1; queue[qTail++] = cur - 1; }
                if (cx + 1 < w && bin[cur + 1] === 1 && !visited[cur + 1]) { visited[cur + 1] = 1; queue[qTail++] = cur + 1; }
                if (cy > 0 && bin[cur - w] === 1 && !visited[cur - w]) { visited[cur - w] = 1; queue[qTail++] = cur - w; }
                if (cy + 1 < h && bin[cur + w] === 1 && !visited[cur + w]) { visited[cur + w] = 1; queue[qTail++] = cur + w; }
            }

            const bw = maxX - minX + 1;
            const bh = maxY - minY + 1;
            if (bw < 22 || bh < 22 || bw > 240 || bh > 220 || count < 180) continue;
            if (Math.max(bw, bh) / Math.min(bw, bh) > 2.2) continue;

            const quad = [tlPt, trPt, brPt, blPt];
            const decoded = this.decodeQuad(gray, w, h, quad);
            if (decoded && decoded.confidence >= this.confidenceThreshold) {
                const scaledCorners = decoded.corners.map(p => ({ x: p.x * scaleX, y: p.y * scaleY }));
                const centerX = scaledCorners.reduce((s, p) => s + p.x, 0) / 4;
                const centerY = scaledCorners.reduce((s, p) => s + p.y, 0) / 4;
                let spanSum = 0;
                for (let k = 0; k < 4; k++) {
                    const a = scaledCorners[k], b = scaledCorners[(k + 1) % 4];
                    spanSum += Math.hypot(b.x - a.x, b.y - a.y);
                }
                const rollDeg = Math.atan2(scaledCorners[1].y - scaledCorners[0].y,
                    scaledCorners[1].x - scaledCorners[0].x) * (180 / Math.PI);

                const duplicate = detections.find(d => d.markerCode === decoded.markerCode);
                if (!duplicate) {
                    detections.push({
                        detected: true,
                        markerCode: decoded.markerCode,
                        plant: decoded.plant,
                        confidence: decoded.confidence,
                        corners: scaledCorners,
                        centerX,
                        centerY,
                        spanPx: spanSum / 4,
                        rollDegrees: rollDeg,
                        method: 'Browser 6x6 Fiducial Quad'
                    });
                }
            }
        }

        detections.sort((a, b) => b.confidence - a.confidence);
        return detections;
    }

    decodeQuad(gray, w, h, corners) {
        const [p0, p1, p2, p3] = corners;
        const sampleAt = (u, v) => {
            const x = (1 - u) * (1 - v) * p0.x + u * (1 - v) * p1.x + u * v * p2.x + (1 - u) * v * p3.x;
            const y = (1 - u) * (1 - v) * p0.y + u * (1 - v) * p1.y + u * v * p2.y + (1 - u) * v * p3.y;
            const ix = Math.max(0, Math.min(w - 1, Math.round(x)));
            const iy = Math.max(0, Math.min(h - 1, Math.round(y)));
            return gray[iy * w + ix];
        };

        // Compute adaptive threshold inside quad from outer & inner cells
        let minVal = 255, maxVal = 0;
        const cellMeans = Array.from({ length: 6 }, () => new Float32Array(6));
        for (let r = 0; r < 6; r++) {
            for (let c = 0; c < 6; c++) {
                let sum = 0;
                for (let sy = 0; sy < 3; sy++) {
                    for (let sx = 0; sx < 3; sx++) {
                        const u = (c + 0.25 + sx * 0.25) / 6;
                        const v = (r + 0.25 + sy * 0.25) / 6;
                        sum += sampleAt(u, v);
                    }
                }
                const mean = sum / 9;
                cellMeans[r][c] = mean;
                if (mean < minVal) minVal = mean;
                if (mean > maxVal) maxVal = mean;
            }
        }
        if (maxVal - minVal < 35) return null;
        const thresh = (minVal + maxVal) * 0.5;

        let blackBorder = 0;
        for (let r = 0; r < 6; r++) {
            for (let c = 0; c < 6; c++) {
                if (r === 0 || r === 5 || c === 0 || c === 5) {
                    if (cellMeans[r][c] < thresh) blackBorder++;
                }
            }
        }
        if (blackBorder < 16) return null;

        const sampled = Array.from({ length: 4 }, (_, r) =>
            Array.from({ length: 4 }, (_, c) => (cellMeans[r + 1][c + 1] >= thresh ? 1 : 0))
        );

        let bestCode = null, bestDist = 99, secondBest = 99, bestRot = 0;
        for (const [code, pattern] of Object.entries(MARKER_GRIDS)) {
            let cand = pattern;
            let minForCode = 99, rotForCode = 0;
            for (let rot = 0; rot < 4; rot++) {
                const d = hamming(sampled, cand);
                if (d < minForCode) {
                    minForCode = d;
                    rotForCode = rot;
                }
                cand = rotate90CW(cand);
            }
            if (minForCode < bestDist) {
                secondBest = bestDist;
                bestDist = minForCode;
                bestCode = code;
                bestRot = rotForCode;
            } else if (minForCode < secondBest) {
                secondBest = minForCode;
            }
        }

        if (!bestCode || bestDist > 2 || (secondBest - bestDist) < 2) return null;
        const plant = this.getPlants().find(p => p.markerCode.toUpperCase() === bestCode.toUpperCase());
        if (!plant) return null;

        const oriented = [0, 1, 2, 3].map(i => corners[(i + bestRot) % 4]);
        return {
            markerCode: bestCode,
            plant,
            confidence: (16 - bestDist) / 16,
            corners: oriented
        };
    }

    drawReticles(ctx, detections, highlightBox = true) {
        if (!detections || !detections.length) return;
        ctx.save();
        for (const det of detections) {
            const c = det.corners;
            ctx.strokeStyle = '#66FF82';
            ctx.lineWidth = 3;
            ctx.beginPath();
            ctx.moveTo(c[0].x, c[0].y);
            for (let i = 1; i < 4; i++) ctx.lineTo(c[i].x, c[i].y);
            ctx.closePath();
            ctx.stroke();

            if (highlightBox) {
                const label = `${det.markerCode} | ${det.plant.commonName} (${Math.round(det.confidence * 100)}%)`;
                ctx.font = 'bold 13px Segoe UI, sans-serif';
                const lx = Math.max(8, Math.min(400, c[0].x));
                const ly = Math.max(24, c[0].y - 10);
                const tw = ctx.measureText(label).width + 14;
                ctx.fillStyle = '#1B5E20';
                ctx.fillRect(lx - 4, ly - 16, tw, 22);
                ctx.fillStyle = '#FFFFFF';
                ctx.fillText(label, lx + 3, ly);
            }
        }
        ctx.restore();
    }
}
