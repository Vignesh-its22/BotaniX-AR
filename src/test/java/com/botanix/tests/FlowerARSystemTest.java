package com.botanix.tests;

import com.botanix.ar.ARSceneManager;
import com.botanix.ar.ARTrackingResult;
import com.botanix.database.ActivityDao;
import com.botanix.database.CategoryDao;
import com.botanix.database.DatabaseInitializer;
import com.botanix.database.DatabaseManager;
import com.botanix.database.PlantDao;
import com.botanix.database.PlantPartDao;
import com.botanix.javafx.Flower3DFactory;
import com.botanix.models.FlowerModel;
import com.botanix.models.Plant;
import com.botanix.services.FlowerCatalogService;
import com.botanix.services.PlantService;
import com.botanix.utils.OpenCVLoader;
import com.botanix.vision.MarkerDetector;
import javafx.geometry.Bounds;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Shape3D;
import org.junit.jupiter.api.Test;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies all 10 3D flower models, multi-flower AR scene management & disposal,
 * and real OpenCV simultaneous multi-marker detection + flower pose anchoring.
 */
class FlowerARSystemTest {

    @Test
    void allTenFlowerModelsLoadWithValidCenteredNormalized3DGeometry() {
        FlowerCatalogService catalog = new FlowerCatalogService();
        List<FlowerModel> all = catalog.getAllFlowers();
        assertEquals(10, all.size(), "Catalog must contain all 10 required flowers");

        List<String> expectedNames = List.of(
                "Hibiscus", "Rose", "Sunflower", "Lotus", "Tulip",
                "Jasmine", "Orchid", "Marigold", "Lily", "Daisy"
        );
        for (String name : expectedNames) {
            FlowerModel fm = catalog.findByName(name).orElseThrow(() -> new AssertionError("Missing flower: " + name));
            Group node = Flower3DFactory.createFlowerNode(fm);
            assertNotNull(node);
            assertFalse(node.getChildren().isEmpty());

            List<Shape3D> shapes = new ArrayList<>();
            collectShapes(node, shapes);
            assertTrue(shapes.size() >= 8, name + " should have multi-part petals, center, stem, and leaves");

            Bounds b = node.getBoundsInParent();
            double cx = (b.getMinX() + b.getMaxX()) / 2.0;
            double cz = (b.getMinZ() + b.getMaxZ()) / 2.0;
            assertTrue(Math.abs(cx) < 2.0, name + " horizontal X center drifted: " + cx);
            assertTrue(Math.abs(cz) < 2.0, name + " horizontal Z center drifted: " + cz);
            assertTrue(b.getHeight() >= Flower3DFactory.TARGET_HEIGHT * 0.90
                            && b.getHeight() <= Flower3DFactory.TARGET_HEIGHT * 1.10,
                    name + " height should normalize near " + Flower3DFactory.TARGET_HEIGHT + ", got " + b.getHeight());
        }

        // Verify Hibiscus and Rose produce distinct flower colors
        Group hibiscus = Flower3DFactory.createFlowerNode(catalog.findByName("Hibiscus").orElseThrow());
        Group rose = Flower3DFactory.createFlowerNode(catalog.findByName("Rose").orElseThrow());
        assertTrue(hasDiffuseNear(hibiscus, Color.web("#E91E63")), "Hibiscus should contain pink/red petals");
        assertTrue(hasDiffuseNear(hibiscus, Color.web("#FFC107")), "Hibiscus should contain golden yellow center");
        assertTrue(hasDiffuseNear(rose, Color.web("#AD1457")), "Rose should contain deep rosette petals");
    }

    @Test
    void multiFlowerPlacementIndependentTransformsRemovalAndResetWorkCleanly() {
        FlowerCatalogService catalog = new FlowerCatalogService();
        ARSceneManager manager = new ARSceneManager();

        FlowerModel hibiscus = catalog.findById("hibiscus").orElseThrow();
        FlowerModel rose = catalog.findById("rose").orElseThrow();

        ARSceneManager.PlacedFlower f1 = manager.addFlower(hibiscus);
        ARSceneManager.PlacedFlower f2 = manager.addFlower(rose);
        assertEquals(2, manager.getPlacedFlowers().size());
        assertSame(f2, manager.getSelectedFlower());

        // Modify Rose independently
        double roseInitY = f2.getNormY();
        double hibInitY = f1.getNormY();
        manager.rotateSelectedRight();
        manager.increaseSelectedSize();
        manager.moveSelectedUp();

        assertEquals(ARSceneManager.DEFAULT_YAW + 22.5, f2.getYawDegrees(), 0.01);
        assertTrue(f2.getUserScale() > 1.05);
        assertTrue(f2.getNormY() < roseInitY);
        assertEquals(ARSceneManager.DEFAULT_YAW, f1.getYawDegrees(), 0.01, "Hibiscus must remain unaffected");
        assertEquals(hibInitY, f1.getNormY(), 0.001, "Hibiscus Y must remain unaffected");

        // Select Hibiscus and remove it; verify geometry disposal and Rose stays
        manager.setSelectedFlower(f1);
        assertTrue(manager.removeSelected());
        assertEquals(1, manager.getPlacedFlowers().size());
        assertSame(f2, manager.getSelectedFlower());
        assertTrue(f1.getNode3D().getChildren().isEmpty(), "Removed flower 3D node must be disposed");

        // Reset scene transforms restores yaw & scale
        manager.resetSceneTransforms();
        assertEquals(ARSceneManager.DEFAULT_YAW, f2.getYawDegrees(), 0.01);
        assertEquals(1.0, f2.getUserScale(), 0.001);

        // Clear all
        manager.clearAll();
        assertTrue(manager.getPlacedFlowers().isEmpty());
        assertNull(manager.getSelectedFlower());
    }

    @Test
    void openCvMultiMarkerDetectionAnchorsMultipleFlowersSimultaneously() throws Exception {
        assertTrue(OpenCVLoader.load(), "OpenCV native library must load cleanly");
        Path tempDb = Files.createTempFile("botanix-flower-ar-test-", ".db");
        try {
            DatabaseManager db = new DatabaseManager(tempDb);
            new DatabaseInitializer(db).initialize();
            PlantService plantService = new PlantService(
                    new PlantDao(db), new CategoryDao(db), new PlantPartDao(db), new ActivityDao(db));
            MarkerDetector detector = new MarkerDetector(plantService);
            FlowerCatalogService catalog = new FlowerCatalogService();

            Plant hibPlant = plantService.findByMarkerCode("MK-HIB-03").orElseThrow();
            Plant sunPlant = plantService.findByMarkerCode("MK-SUN-01").orElseThrow();

            Mat card1 = detector.loadMarkerCardBgr(hibPlant);
            Mat card2 = detector.loadMarkerCardBgr(sunPlant);
            assertNotNull(card1);
            assertNotNull(card2);

            Mat frame = new Mat(480, 640, CvType.CV_8UC3, new Scalar(228, 238, 230));
            Mat r1 = new Mat();
            Mat r2 = new Mat();
            try {
                Imgproc.resize(card1, r1, new Size(200, 240));
                Imgproc.resize(card2, r2, new Size(200, 240));
                // Left marker centered near x=150, y=240; Right marker centered near x=480, y=240
                r1.copyTo(frame.submat(new Rect(50, 120, 200, 240)));
                r2.copyTo(frame.submat(new Rect(380, 120, 200, 240)));

                List<ARTrackingResult> detections = detector.detectAll(frame, true);
                assertEquals(2, detections.size(), "Expected both MK-HIB-03 and MK-SUN-01 markers detected simultaneously");

                ARSceneManager sceneManager = new ARSceneManager();
                ARSceneManager.PlacedFlower fHib = sceneManager.addFlower(catalog.findById("hibiscus").orElseThrow());
                ARSceneManager.PlacedFlower fSun = sceneManager.addFlower(catalog.findById("sunflower").orElseThrow());

                sceneManager.updateTracking(detections, true);
                assertTrue(fHib.isCurrentlyTracked(), "Hibiscus must anchor to MK-HIB-03");
                assertTrue(fSun.isCurrentlyTracked(), "Sunflower must anchor to MK-SUN-01");
                assertEquals("MK-HIB-03", fHib.getAnchoredMarkerCode());
                assertEquals("MK-SUN-01", fSun.getAnchoredMarkerCode());
                assertTrue(fHib.getEffectiveNormX() < 0.40, "Hibiscus should track left marker, X=" + fHib.getEffectiveNormX());
                assertTrue(fSun.getEffectiveNormX() > 0.60, "Sunflower should track right marker, X=" + fSun.getEffectiveNormX());

                // Disabling tracking falls back to Demo Placement Mode cleanly
                sceneManager.updateTracking(detections, false);
                assertFalse(fHib.isCurrentlyTracked());
                assertNull(fHib.getAnchoredMarkerCode());
            } finally {
                card1.release();
                card2.release();
                r1.release();
                r2.release();
                frame.release();
            }
        } finally {
            Files.deleteIfExists(tempDb);
        }
    }

    private void collectShapes(Node node, List<Shape3D> out) {
        if (node instanceof Shape3D shape) {
            out.add(shape);
        } else if (node instanceof Group group) {
            for (Node c : group.getChildren()) {
                collectShapes(c, out);
            }
        }
    }

    private boolean hasDiffuseNear(Group root, Color expected) {
        List<Shape3D> shapes = new ArrayList<>();
        collectShapes(root, shapes);
        return shapes.stream()
                .map(Shape3D::getMaterial)
                .filter(PhongMaterial.class::isInstance)
                .map(PhongMaterial.class::cast)
                .map(PhongMaterial::getDiffuseColor)
                .anyMatch(c -> c != null
                        && Math.abs(c.getRed() - expected.getRed()) < 0.03
                        && Math.abs(c.getGreen() - expected.getGreen()) < 0.03
                        && Math.abs(c.getBlue() - expected.getBlue()) < 0.03);
    }
}
