package com.botanix.tests;

import com.botanix.ar.ARTrackingResult;
import com.botanix.ar.MarkerAssetGenerator;
import com.botanix.ar.MarkerCodeRegistry;
import com.botanix.database.ActivityDao;
import com.botanix.database.CategoryDao;
import com.botanix.database.DatabaseInitializer;
import com.botanix.database.DatabaseManager;
import com.botanix.database.PlantDao;
import com.botanix.database.PlantPartDao;
import com.botanix.models.Plant;
import com.botanix.services.PlantService;
import com.botanix.utils.ImageUtils;
import com.botanix.utils.OpenCVLoader;
import com.botanix.vision.MarkerDetector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies marker-to-plant database mapping, fiducial code uniqueness across rotations,
 * and OpenCV marker detection on rendered printable marker cards.
 */
class MarkerMappingAndDetectionTest {

    @TempDir
    Path tempDir;

    private PlantService plantService;
    private MarkerDetector detector;

    @BeforeEach
    void setUp() {
        DatabaseManager db = new DatabaseManager(tempDir.resolve("test-ar.db"));
        new DatabaseInitializer(db).initialize();
        plantService = new PlantService(new PlantDao(db), new CategoryDao(db), new PlantPartDao(db), new ActivityDao(db));
        detector = new MarkerDetector(plantService);
    }

    @Test
    void verifiesMarkerPatternsAreDistinctUnderAllRotations() {
        List<String> codes = List.copyOf(MarkerCodeRegistry.getAllPatterns().keySet());
        assertEquals(6, codes.size());

        for (int i = 0; i < codes.size(); i++) {
            for (int j = i + 1; j < codes.size(); j++) {
                int[][] a = MarkerCodeRegistry.getPattern(codes.get(i));
                int[][] b = MarkerCodeRegistry.getPattern(codes.get(j));
                for (int r = 0; r < 4; r++) {
                    int dist = MarkerCodeRegistry.hammingDistance(a, b);
                    assertTrue(dist >= 4, "Markers " + codes.get(i) + " and " + codes.get(j)
                            + " rotation " + r + " too close: dist=" + dist);
                    b = MarkerCodeRegistry.rotate90CW(b);
                }
            }
        }
    }

    @Test
    void detectsAllSixMarkersAndMapsToMatchingSqlPlant() {
        assertTrue(OpenCVLoader.load(), "OpenCV native library must load for AR tests");

        String[][] expected = {
            {"MK-SUN-01", "Sunflower"},
            {"MK-ROS-02", "Rose"},
            {"MK-HIB-03", "Hibiscus"},
            {"MK-TUL-04", "Tulsi"},
            {"MK-MAN-05", "Mango"},
            {"MK-NEE-06", "Neem"}
        };

        for (String[] pair : expected) {
            String code = pair[0];
            String name = pair[1];

            Plant mapped = plantService.findByMarkerCode(code).orElseThrow();
            assertEquals(name, mapped.getCommonName());

            BufferedImage card = MarkerAssetGenerator.renderPrintableMarkerCard(code, mapped.getCommonName(), mapped.getScientificName());
            Mat cardMat = ImageUtils.bufferedImageToMat(card);
            Mat scene = new Mat(480, 640, CvType.CV_8UC3, new Scalar(220, 228, 221));
            Mat resized = new Mat();
            Imgproc.resize(cardMat, resized, new Size(260, 310));
            resized.copyTo(scene.submat(new Rect(190, 85, 260, 310)));

            // Test upright frame
            ARTrackingResult res = detector.detect(scene);
            assertTrue(res.isDetected(), "Expected OpenCV to detect marker " + code);
            assertEquals(code, res.getMarkerCode());
            assertEquals(name, res.getMatchedPlant().getCommonName());

            // Test rotated 90 degrees clockwise to verify rotation-invariance
            Mat rotated = new Mat();
            Core.rotate(scene, rotated, Core.ROTATE_90_CLOCKWISE);
            ARTrackingResult rotRes = detector.detect(rotated);
            assertTrue(rotRes.isDetected(), "Expected OpenCV to detect rotated marker " + code);
            assertEquals(code, rotRes.getMarkerCode());

            cardMat.release();
            resized.release();
            scene.release();
            rotated.release();
        }
    }

    @Test
    void rejectsBlankAndRandomNoiseFramesWithoutFalseDetections() {
        assertTrue(OpenCVLoader.load(), "OpenCV native library must load for AR tests");

        Mat blank = new Mat(480, 640, CvType.CV_8UC3, new Scalar(245, 245, 245));
        Mat randomRects = new Mat(480, 640, CvType.CV_8UC3, new Scalar(230, 235, 230));
        Imgproc.rectangle(randomRects, new org.opencv.core.Point(120, 90), new org.opencv.core.Point(340, 310),
                new Scalar(20, 20, 20), 6);
        Imgproc.rectangle(randomRects, new org.opencv.core.Point(180, 150), new org.opencv.core.Point(250, 220),
                new Scalar(40, 140, 40), -1);

        try {
            assertFalse(detector.detect(blank).isDetected(), "Blank frame must not trigger false marker detection");
            assertFalse(detector.detect(randomRects).isDetected(), "Non-marker shapes must not trigger false detection");
        } finally {
            blank.release();
            randomRects.release();
        }
    }
}
