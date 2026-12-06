package com.botanix.vision;

import com.botanix.ar.ARTrackingResult;
import com.botanix.ar.MarkerAssetGenerator;
import com.botanix.ar.MarkerCodeRegistry;
import com.botanix.models.Plant;
import com.botanix.services.PlantService;
import com.botanix.utils.ImageUtils;
import com.botanix.utils.OpenCVLoader;
import org.opencv.calib3d.Calib3d;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.DMatch;
import org.opencv.core.KeyPoint;
import org.opencv.core.Mat;
import org.opencv.core.MatOfDMatch;
import org.opencv.core.MatOfKeyPoint;
import org.opencv.core.MatOfPoint;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.features2d.BFMatcher;
import org.opencv.features2d.ORB;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * OpenCV botanical marker detector combining:
 * 1) Multi-pass perspective-corrected 6x6 fiducial quad decoding with centroid-angle ordering
 * 2) Cached ORB feature matching + RANSAC homography against actual bundled marker cards.
 */
public class MarkerDetector {

    private static final int WARP_SIZE = 120;
    private static final int CELL_SIZE = WARP_SIZE / 6;

    private final PlantService plantService;
    private double confidenceThreshold = 0.70;
    private final Map<String, TemplateFeature> orbTemplates = new LinkedHashMap<>();

    private ORB sharedOrb;
    private BFMatcher sharedMatcher;

    private static class TemplateFeature {
        final String markerCode;
        final MatOfKeyPoint keypoints;
        final Mat descriptors;
        final Size size;

        TemplateFeature(String markerCode, MatOfKeyPoint keypoints, Mat descriptors, Size size) {
            this.markerCode = markerCode;
            this.keypoints = keypoints;
            this.descriptors = descriptors;
            this.size = size;
        }
    }

    public MarkerDetector(PlantService plantService) {
        this.plantService = plantService;
        if (OpenCVLoader.load()) {
            initializeOrbTemplates();
        }
    }

    public void setConfidenceThreshold(double confidenceThreshold) {
        this.confidenceThreshold = Math.max(0.55, Math.min(0.95, confidenceThreshold));
    }

    public double getConfidenceThreshold() {
        return confidenceThreshold;
    }

    private synchronized void initializeOrbTemplates() {
        if (sharedOrb != null) {
            return;
        }
        sharedOrb = ORB.create(450);
        sharedMatcher = BFMatcher.create(Core.NORM_HAMMING, false);

        for (Plant plant : plantService.getAllPlants()) {
            String code = plant.getMarkerCode();
            if (MarkerCodeRegistry.getPattern(code) == null) {
                continue;
            }
            Mat tplGray = loadMarkerTemplateGray(plant);
            if (tplGray != null && !tplGray.empty()) {
                try {
                    MatOfKeyPoint kp = new MatOfKeyPoint();
                    Mat desc = new Mat();
                    Mat emptyMask = new Mat();
                    sharedOrb.detectAndCompute(tplGray, emptyMask, kp, desc);
                    emptyMask.release();
                    if (!desc.empty()) {
                        orbTemplates.put(code, new TemplateFeature(code, kp, desc, tplGray.size()));
                    } else {
                        kp.release();
                        desc.release();
                    }
                } finally {
                    tplGray.release();
                }
            }
        }
    }

    /**
     * Loads the actual bundled printable marker PNG from classpath (/markers/CODE_CommonName.png),
     * or renders it cleanly if not found on classpath.
     */
    public Mat loadMarkerCardBgr(Plant plant) {
        if (plant == null) {
            return null;
        }
        String fileName = "/markers/" + plant.getMarkerCode() + "_" + plant.getCommonName() + ".png";
        try (InputStream in = getClass().getResourceAsStream(fileName)) {
            if (in != null) {
                BufferedImage bi = ImageIO.read(in);
                if (bi != null) {
                    return ImageUtils.bufferedImageToMat(bi);
                }
            }
        } catch (Exception ignored) {
        }
        if (MarkerCodeRegistry.getPattern(plant.getMarkerCode()) != null) {
            BufferedImage rendered = MarkerAssetGenerator.renderPrintableMarkerCard(
                    plant.getMarkerCode(), plant.getCommonName(), plant.getScientificName());
            return ImageUtils.bufferedImageToMat(rendered);
        }
        return null;
    }

    private Mat loadMarkerTemplateGray(Plant plant) {
        Mat bgr = loadMarkerCardBgr(plant);
        if (bgr == null || bgr.empty()) {
            return null;
        }
        Mat resized = new Mat();
        Mat gray = new Mat();
        try {
            Imgproc.resize(bgr, resized, new Size(260, 310));
            Imgproc.cvtColor(resized, gray, Imgproc.COLOR_BGR2GRAY);
            return gray;
        } finally {
            bgr.release();
            resized.release();
        }
    }

    public ARTrackingResult detect(Mat bgrFrame) {
        return detect(bgrFrame, true);
    }

    public ARTrackingResult detect(Mat bgrFrame, boolean allowOrbFallback) {
        List<ARTrackingResult> all = detectAll(bgrFrame, allowOrbFallback);
        return all.isEmpty() ? ARTrackingResult.notDetected() : all.get(0);
    }

    /**
     * Detects all visible unique BotaniX AR markers in a single camera frame so multiple 3D
     * flowers can anchor simultaneously at independent marker positions.
     */
    public List<ARTrackingResult> detectAll(Mat bgrFrame) {
        return detectAll(bgrFrame, true);
    }

    public List<ARTrackingResult> detectAll(Mat bgrFrame, boolean allowOrbFallback) {
        List<ARTrackingResult> results = new ArrayList<>();
        if (!OpenCVLoader.load() || bgrFrame == null || bgrFrame.empty()) {
            return results;
        }
        if (sharedOrb == null) {
            initializeOrbTemplates();
        }

        Mat gray = new Mat();
        Mat blurred = new Mat();
        Mat thresh = new Mat();

        try {
            if (bgrFrame.channels() >= 3) {
                Imgproc.cvtColor(bgrFrame, gray, Imgproc.COLOR_BGR2GRAY);
            } else {
                bgrFrame.copyTo(gray);
            }

            Imgproc.GaussianBlur(gray, blurred, new Size(5, 5), 0);

            // Pass 1: Large-block adaptive threshold preserves solid thick black marker borders
            Imgproc.adaptiveThreshold(blurred, thresh, 255,
                    Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C, Imgproc.THRESH_BINARY_INV, 35, 7);
            mergeUniqueDetections(results, scanFiducialContoursAll(gray, thresh));

            // Pass 2: Otsu global threshold handles clean or backlit marker displays
            Imgproc.threshold(blurred, thresh, 0, 255, Imgproc.THRESH_BINARY_INV | Imgproc.THRESH_OTSU);
            mergeUniqueDetections(results, scanFiducialContoursAll(gray, thresh));

            // Pass 3: Throttled ORB feature matching + RANSAC homography when fiducial passes find none
            if (results.isEmpty() && allowOrbFallback) {
                ARTrackingResult orbMatch = detectWithOrbHomography(gray);
                if (orbMatch != null && orbMatch.getConfidence() >= confidenceThreshold) {
                    results.add(orbMatch);
                }
            }

            results.sort(Comparator.comparingDouble(ARTrackingResult::getConfidence).reversed());
            return results;
        } finally {
            gray.release();
            blurred.release();
            thresh.release();
        }
    }

    private void mergeUniqueDetections(List<ARTrackingResult> target, List<ARTrackingResult> incoming) {
        for (ARTrackingResult cand : incoming) {
            if (cand == null || !cand.isDetected() || cand.getConfidence() < confidenceThreshold) {
                continue;
            }
            boolean duplicate = false;
            for (int i = 0; i < target.size(); i++) {
                ARTrackingResult existing = target.get(i);
                double dist = Math.hypot(existing.getCenterX() - cand.getCenterX(),
                        existing.getCenterY() - cand.getCenterY());
                boolean sameCode = existing.getMarkerCode() != null
                        && existing.getMarkerCode().equalsIgnoreCase(cand.getMarkerCode());
                if (sameCode || dist < 28.0) {
                    duplicate = true;
                    if (cand.getConfidence() > existing.getConfidence()) {
                        target.set(i, cand);
                    }
                    break;
                }
            }
            if (!duplicate) {
                target.add(cand);
            }
        }
    }

    private List<ARTrackingResult> scanFiducialContoursAll(Mat gray, Mat binaryInv) {
        Mat hierarchy = new Mat();
        List<MatOfPoint> contours = new ArrayList<>();
        List<ARTrackingResult> found = new ArrayList<>();
        try {
            Imgproc.findContours(binaryInv, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE);
            double frameArea = gray.rows() * (double) gray.cols();
            double minArea = Math.max(900.0, frameArea * 0.006);
            double maxArea = frameArea * 0.90;

            contours.sort(Comparator.comparingDouble((MatOfPoint c) -> Imgproc.contourArea(c)).reversed());

            for (MatOfPoint contour : contours) {
                double area = Imgproc.contourArea(contour);
                if (area < minArea) {
                    break;
                }
                if (area > maxArea) {
                    continue;
                }
                MatOfPoint2f contour2f = new MatOfPoint2f(contour.toArray());
                MatOfPoint2f approx = new MatOfPoint2f();
                Point[] pts;
                try {
                    double peri = Imgproc.arcLength(contour2f, true);
                    Imgproc.approxPolyDP(contour2f, approx, 0.03 * peri, true);
                    pts = approx.toArray();
                } finally {
                    contour2f.release();
                    approx.release();
                }

                if (pts.length == 4 && isValidConvexQuad(pts, 24.0)) {
                    Point[] ordered = orderCornersClockwise(pts);
                    ARTrackingResult candidate = decodeWarpedQuad(gray, ordered);
                    if (candidate != null && candidate.getConfidence() >= confidenceThreshold) {
                        mergeUniqueDetections(found, List.of(candidate));
                    }
                }
            }
            return found;
        } finally {
            hierarchy.release();
            for (MatOfPoint c : contours) {
                c.release();
            }
        }
    }

    private boolean isValidConvexQuad(Point[] pts, double minSide) {
        if (pts == null || pts.length != 4) {
            return false;
        }
        MatOfPoint quadInt = new MatOfPoint(pts);
        boolean convex;
        try {
            convex = Imgproc.isContourConvex(quadInt);
        } finally {
            quadInt.release();
        }
        if (!convex) {
            return false;
        }

        double minLen = Double.MAX_VALUE;
        double maxLen = 0.0;
        for (int i = 0; i < 4; i++) {
            Point a = pts[i];
            Point b = pts[(i + 1) % 4];
            double len = Math.hypot(a.x - b.x, a.y - b.y);
            minLen = Math.min(minLen, len);
            maxLen = Math.max(maxLen, len);
        }
        // Reject skinny rectangles/lines to eliminate background false positives
        return minLen >= minSide && (maxLen / minLen) <= 2.3;
    }

    private ARTrackingResult decodeWarpedQuad(Mat gray, Point[] orderedCorners) {
        MatOfPoint2f src = new MatOfPoint2f(orderedCorners);
        MatOfPoint2f dst = new MatOfPoint2f(
                new Point(0, 0),
                new Point(WARP_SIZE, 0),
                new Point(WARP_SIZE, WARP_SIZE),
                new Point(0, WARP_SIZE)
        );
        Mat transform = Imgproc.getPerspectiveTransform(src, dst);
        Mat warped = new Mat();
        Mat binary = new Mat();

        try {
            Imgproc.warpPerspective(gray, warped, transform, new Size(WARP_SIZE, WARP_SIZE));
            Imgproc.threshold(warped, binary, 0, 255, Imgproc.THRESH_BINARY | Imgproc.THRESH_OTSU);

            // Verify outer black ring of the 6x6 fiducial matrix (20 perimeter cells)
            int blackBorderCount = 0;
            for (int r = 0; r < 6; r++) {
                for (int c = 0; c < 6; c++) {
                    if (r == 0 || r == 5 || c == 0 || c == 5) {
                        if (sampleCellMean(binary, r, c) < 120.0) {
                            blackBorderCount++;
                        }
                    }
                }
            }
            if (blackBorderCount < 17) {
                return null;
            }

            int[][] sampled = new int[4][4];
            for (int r = 0; r < 4; r++) {
                for (int c = 0; c < 4; c++) {
                    sampled[r][c] = sampleCellMean(binary, r + 1, c + 1) >= 128.0 ? 1 : 0;
                }
            }

            String bestCode = null;
            int bestDist = Integer.MAX_VALUE;
            int secondBestDist = Integer.MAX_VALUE;
            int bestRotationSteps = 0;

            for (Map.Entry<String, int[][]> entry : MarkerCodeRegistry.getAllPatterns().entrySet()) {
                int[][] candidateGrid = entry.getValue();
                int minForPattern = Integer.MAX_VALUE;
                int rotForPattern = 0;
                for (int rot = 0; rot < 4; rot++) {
                    int dist = MarkerCodeRegistry.hammingDistance(sampled, candidateGrid);
                    if (dist < minForPattern) {
                        minForPattern = dist;
                        rotForPattern = rot;
                    }
                    candidateGrid = MarkerCodeRegistry.rotate90CW(candidateGrid);
                }

                if (minForPattern < bestDist) {
                    secondBestDist = bestDist;
                    bestDist = minForPattern;
                    bestCode = entry.getKey();
                    bestRotationSteps = rotForPattern;
                } else if (minForPattern < secondBestDist) {
                    secondBestDist = minForPattern;
                }
            }

            // Require <= 2 bit errors AND unambiguous margin (>= 2 bits better than next candidate)
            if (bestCode == null || bestDist > 2 || (secondBestDist - bestDist) < 2) {
                return null;
            }

            double confidence = (16.0 - bestDist) / 16.0;
            Optional<Plant> plantOpt = plantService.findByMarkerCode(bestCode);
            if (plantOpt.isEmpty()) {
                return null;
            }

            Point[] orientedCorners = rotateCorners(orderedCorners, bestRotationSteps);
            return ARTrackingResult.detected(bestCode, plantOpt.get(), confidence,
                    orientedCorners, "Fiducial Quad + Perspective Homography");
        } finally {
            src.release();
            dst.release();
            transform.release();
            warped.release();
            binary.release();
        }
    }

    private ARTrackingResult detectWithOrbHomography(Mat gray) {
        if (orbTemplates.isEmpty() || sharedOrb == null) {
            return null;
        }
        MatOfKeyPoint sceneKp = new MatOfKeyPoint();
        Mat sceneDesc = new Mat();
        Mat emptyMask = new Mat();
        try {
            sharedOrb.detectAndCompute(gray, emptyMask, sceneKp, sceneDesc);
            KeyPoint[] sceneKeyPoints = sceneKp.toArray();
            if (sceneDesc.empty() || sceneKeyPoints.length < 18) {
                return null;
            }

            String bestCode = null;
            double bestScore = 0.0;
            Point[] bestQuad = null;

            for (TemplateFeature tpl : orbTemplates.values()) {
                List<MatOfDMatch> knnMatches = new ArrayList<>();
                sharedMatcher.knnMatch(tpl.descriptors, sceneDesc, knnMatches, 2);

                List<DMatch> goodMatches = new ArrayList<>();
                for (MatOfDMatch matMatch : knnMatches) {
                    DMatch[] pair = matMatch.toArray();
                    if (pair.length >= 2 && pair[0].distance < 0.70 * pair[1].distance) {
                        goodMatches.add(pair[0]);
                    }
                    matMatch.release();
                }

                if (goodMatches.size() < 14) {
                    continue;
                }

                KeyPoint[] tplKeyPoints = tpl.keypoints.toArray();
                List<Point> objPts = new ArrayList<>();
                List<Point> scnPts = new ArrayList<>();
                for (DMatch m : goodMatches) {
                    objPts.add(tplKeyPoints[m.queryIdx].pt);
                    scnPts.add(sceneKeyPoints[m.trainIdx].pt);
                }

                MatOfPoint2f objMat = new MatOfPoint2f();
                objMat.fromList(objPts);
                MatOfPoint2f scnMat = new MatOfPoint2f();
                scnMat.fromList(scnPts);
                Mat mask = new Mat();
                Mat homography = new Mat();

                try {
                    homography = Calib3d.findHomography(objMat, scnMat, Calib3d.RANSAC, 4.0, mask);
                    int inliers = Core.countNonZero(mask);

                    if (!homography.empty() && inliers >= 12) {
                        Mat objCorners = new Mat(4, 1, CvType.CV_32FC2);
                        Mat scnCorners = new Mat();
                        try {
                            objCorners.put(0, 0,
                                    0, 0,
                                    tpl.size.width, 0,
                                    tpl.size.width, tpl.size.height,
                                    0, tpl.size.height);
                            Core.perspectiveTransform(objCorners, scnCorners, homography);

                            Point[] quad = new Point[4];
                            for (int i = 0; i < 4; i++) {
                                double[] pt = scnCorners.get(i, 0);
                                quad[i] = new Point(pt[0], pt[1]);
                            }
                            if (isValidConvexQuad(quad, 30.0)) {
                                double conf = Math.min(0.95, 0.68 + (inliers / 45.0) * 0.27);
                                if (conf > bestScore) {
                                    bestScore = conf;
                                    bestCode = tpl.markerCode;
                                    bestQuad = quad;
                                }
                            }
                        } finally {
                            objCorners.release();
                            scnCorners.release();
                        }
                    }
                } finally {
                    objMat.release();
                    scnMat.release();
                    mask.release();
                    homography.release();
                }
            }

            if (bestCode != null) {
                Optional<Plant> plantOpt = plantService.findByMarkerCode(bestCode);
                if (plantOpt.isPresent()) {
                    return ARTrackingResult.detected(bestCode, plantOpt.get(), bestScore,
                            bestQuad, "ORB Feature Matching + RANSAC Homography");
                }
            }
            return null;
        } finally {
            emptyMask.release();
            sceneKp.release();
            sceneDesc.release();
        }
    }

    private double sampleCellMean(Mat binary, int row, int col) {
        int x = col * CELL_SIZE + 5;
        int y = row * CELL_SIZE + 5;
        int w = Math.max(4, CELL_SIZE - 10);
        int h = Math.max(4, CELL_SIZE - 10);
        Mat sub = binary.submat(new Rect(x, y, w, h));
        try {
            return Core.mean(sub).val[0];
        } finally {
            sub.release();
        }
    }

    /**
     * Sorts 4 quad vertices clockwise around their centroid using atan2,
     * remaining completely stable even when a marker is rotated 45 degrees.
     */
    private Point[] orderCornersClockwise(Point[] pts) {
        double cx = 0;
        double cy = 0;
        for (Point p : pts) {
            cx += p.x;
            cy += p.y;
        }
        final double centerX = cx / 4.0;
        final double centerY = cy / 4.0;

        Point[] sorted = Arrays.copyOf(pts, 4);
        Arrays.sort(sorted, Comparator.comparingDouble(p -> Math.atan2(p.y - centerY, p.x - centerX)));

        // Rotate array so index 0 is the top-left-most vertex (smallest x + y)
        int tlIdx = 0;
        double minSum = Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            double sum = sorted[i].x + sorted[i].y;
            if (sum < minSum) {
                minSum = sum;
                tlIdx = i;
            }
        }
        Point[] result = new Point[4];
        for (int i = 0; i < 4; i++) {
            result[i] = sorted[(tlIdx + i) % 4];
        }
        return result;
    }

    private Point[] rotateCorners(Point[] corners, int steps) {
        Point[] result = new Point[4];
        for (int i = 0; i < 4; i++) {
            result[i] = corners[(i + steps) % 4];
        }
        return result;
    }

    public ARTrackingResult detectFromFile(String filePath) {
        if (!OpenCVLoader.load() || filePath == null) {
            return ARTrackingResult.notDetected();
        }
        Mat img = Imgcodecs.imread(filePath);
        if (img.empty()) {
            img.release();
            return ARTrackingResult.notDetected();
        }
        try {
            return detect(img, true);
        } finally {
            img.release();
        }
    }

    public void drawOverlay(Mat frame, ARTrackingResult result) {
        if (frame == null || frame.empty() || result == null || !result.isDetected() || result.getCorners() == null) {
            return;
        }
        Point[] corners = result.getCorners();
        Scalar green = new Scalar(67, 160, 71);
        Scalar brightGreen = new Scalar(102, 255, 130);

        for (int i = 0; i < 4; i++) {
            Imgproc.line(frame, corners[i], corners[(i + 1) % 4], green, 3);
            Imgproc.circle(frame, corners[i], 6, brightGreen, -1);
        }

        double cx = 0;
        double cy = 0;
        for (Point p : corners) {
            cx += p.x;
            cy += p.y;
        }
        cx /= 4.0;
        cy /= 4.0;

        Imgproc.drawMarker(frame, new Point(cx, cy), brightGreen, Imgproc.MARKER_CROSS, 22, 2);

        String label = String.format("%s | %s (%.0f%%)",
                result.getMarkerCode(),
                result.getMatchedPlant() != null ? result.getMatchedPlant().getCommonName() : "Plant",
                result.getConfidence() * 100.0);

        int labelX = (int) Math.max(10, Math.min(frame.cols() - 280, corners[0].x));
        int labelY = (int) Math.max(30, corners[0].y - 12);

        Imgproc.rectangle(frame, new Point(labelX - 6, labelY - 22),
                new Point(labelX + Math.min(360, label.length() * 10 + 16), labelY + 8),
                new Scalar(27, 94, 32), -1);
        Imgproc.putText(frame, label, new Point(labelX, labelY),
                Imgproc.FONT_HERSHEY_SIMPLEX, 0.56, new Scalar(255, 255, 255), 2);
    }

    /**
     * Draws lightweight corner borders & subtle anchor crosshairs for multiple tracked markers
     * without obscuring the overlaid 3D flowers.
     */
    public void drawReticles(Mat frame, List<ARTrackingResult> results) {
        if (frame == null || frame.empty() || results == null || results.isEmpty()) {
            return;
        }
        Scalar teal = new Scalar(120, 230, 140);
        for (ARTrackingResult res : results) {
            if (res == null || !res.isDetected() || res.getCorners() == null) {
                continue;
            }
            Point[] c = res.getCorners();
            for (int i = 0; i < 4; i++) {
                Imgproc.line(frame, c[i], c[(i + 1) % 4], teal, 2);
            }
            Imgproc.drawMarker(frame, new Point(res.getCenterX(), res.getCenterY()),
                    teal, Imgproc.MARKER_CROSS, 14, 2);
        }
    }
}
