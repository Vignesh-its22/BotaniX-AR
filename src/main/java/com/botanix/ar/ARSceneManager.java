package com.botanix.ar;

import com.botanix.camera.CameraService;
import com.botanix.javafx.Flower3DFactory;
import com.botanix.models.FlowerModel;
import javafx.scene.Group;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Manages the active 3D flower instances placed into the AR camera scene:
 * independent selection, multi-flower additions, rotation/scale/position controls,
 * multi-marker coordinate anchoring with smooth interpolation, and node disposal.
 */
public class ARSceneManager {

    public static final double DEFAULT_NORM_X = 0.50;
    public static final double DEFAULT_NORM_Y = 0.56;
    public static final double DEFAULT_YAW = 18.0;
    public static final double MIN_SCALE = 0.45;
    public static final double MAX_SCALE = 2.40;

    public static class PlacedFlower {
        private final String instanceId;
        private final FlowerModel model;
        private final Group node3D;

        private double normX;
        private double normY;
        private double trackedNormX;
        private double trackedNormY;
        private double yawDegrees = DEFAULT_YAW;
        private double tiltRollDegrees = 0.0;
        private double userScale = 1.0;
        private double markerDistanceScale = 1.0;
        private String anchoredMarkerCode;
        private boolean currentlyTracked;

        PlacedFlower(String instanceId, FlowerModel model, Group node3D, double normX, double normY) {
            this.instanceId = instanceId;
            this.model = model;
            this.node3D = node3D;
            this.normX = clamp(normX, 0.08, 0.92);
            this.normY = clamp(normY, 0.12, 0.92);
            this.trackedNormX = this.normX;
            this.trackedNormY = this.normY;
        }

        public String getInstanceId() { return instanceId; }
        public FlowerModel getModel() { return model; }
        public Group getNode3D() { return node3D; }
        public double getNormX() { return normX; }
        public double getNormY() { return normY; }
        public double getEffectiveNormX() { return currentlyTracked ? trackedNormX : normX; }
        public double getEffectiveNormY() { return currentlyTracked ? trackedNormY : normY; }
        public double getYawDegrees() { return yawDegrees; }
        public double getTiltRollDegrees() { return tiltRollDegrees; }
        public double getUserScale() { return userScale; }
        public double getEffectiveScale() { return userScale * (currentlyTracked ? markerDistanceScale : 1.0); }
        public String getAnchoredMarkerCode() { return anchoredMarkerCode; }
        public boolean isCurrentlyTracked() { return currentlyTracked; }

        @Override
        public String toString() {
            String suffix = currentlyTracked && anchoredMarkerCode != null
                    ? " [" + anchoredMarkerCode + "]"
                    : " [Demo]";
            return model.getName() + " #" + instanceId + suffix;
        }
    }

    private final List<PlacedFlower> placedFlowers = new ArrayList<>();
    private final AtomicInteger idSequence = new AtomicInteger(1);
    private PlacedFlower selectedFlower;
    private double demoCursorX = DEFAULT_NORM_X;
    private double demoCursorY = DEFAULT_NORM_Y;

    public List<PlacedFlower> getPlacedFlowers() {
        return Collections.unmodifiableList(placedFlowers);
    }

    public PlacedFlower getSelectedFlower() {
        return selectedFlower;
    }

    public void setSelectedFlower(PlacedFlower flower) {
        if (flower == null || placedFlowers.contains(flower)) {
            this.selectedFlower = flower;
        }
    }

    public void setDemoPlacementPoint(double normX, double normY) {
        this.demoCursorX = clamp(normX, 0.08, 0.92);
        this.demoCursorY = clamp(normY, 0.12, 0.92);
    }

    public PlacedFlower addFlower(FlowerModel model) {
        int existingCount = placedFlowers.size();
        // Stagger new placements gently so multiple flowers remain individually visible
        double staggerX = ((existingCount % 3) - 1) * 0.14;
        double staggerY = ((existingCount / 3) % 2) * 0.09;
        double startX = existingCount == 0 ? demoCursorX : clamp(DEFAULT_NORM_X + staggerX, 0.16, 0.84);
        double startY = existingCount == 0 ? demoCursorY : clamp(DEFAULT_NORM_Y + staggerY, 0.22, 0.86);
        return addFlowerAt(model, startX, startY);
    }

    public PlacedFlower addFlowerAt(FlowerModel model, double normX, double normY) {
        if (model == null) {
            return null;
        }
        String seq = String.valueOf(idSequence.getAndIncrement());
        Group node3D = Flower3DFactory.createFlowerNode(model);
        PlacedFlower instance = new PlacedFlower(seq, model, node3D, normX, normY);
        node3D.setUserData(instance);
        placedFlowers.add(instance);
        selectedFlower = instance;
        return instance;
    }

    public PlacedFlower findByNode(javafx.scene.Node node) {
        javafx.scene.Node cursor = node;
        while (cursor != null) {
            if (cursor.getUserData() instanceof PlacedFlower pf) {
                return pf;
            }
            cursor = cursor.getParent();
        }
        return null;
    }

    public boolean removeSelected() {
        if (selectedFlower == null) {
            return false;
        }
        PlacedFlower target = selectedFlower;
        int idx = placedFlowers.indexOf(target);
        placedFlowers.remove(target);
        Flower3DFactory.disposeFlowerNode(target.getNode3D());
        if (placedFlowers.isEmpty()) {
            selectedFlower = null;
        } else {
            selectedFlower = placedFlowers.get(Math.max(0, Math.min(idx, placedFlowers.size() - 1)));
        }
        return true;
    }

    public void rotateSelectedLeft() {
        if (selectedFlower != null) {
            selectedFlower.yawDegrees = (selectedFlower.yawDegrees - 22.5) % 360.0;
        }
    }

    public void rotateSelectedRight() {
        if (selectedFlower != null) {
            selectedFlower.yawDegrees = (selectedFlower.yawDegrees + 22.5) % 360.0;
        }
    }

    public void increaseSelectedSize() {
        if (selectedFlower != null) {
            selectedFlower.userScale = clamp(selectedFlower.userScale * 1.15, MIN_SCALE, MAX_SCALE);
        }
    }

    public void decreaseSelectedSize() {
        if (selectedFlower != null) {
            selectedFlower.userScale = clamp(selectedFlower.userScale * 0.87, MIN_SCALE, MAX_SCALE);
        }
    }

    public void moveSelectedUp() {
        if (selectedFlower != null) {
            selectedFlower.normY = clamp(selectedFlower.normY - 0.05, 0.12, 0.92);
            if (!selectedFlower.currentlyTracked) {
                selectedFlower.trackedNormY = selectedFlower.normY;
            }
        }
    }

    public void moveSelectedDown() {
        if (selectedFlower != null) {
            selectedFlower.normY = clamp(selectedFlower.normY + 0.05, 0.12, 0.92);
            if (!selectedFlower.currentlyTracked) {
                selectedFlower.trackedNormY = selectedFlower.normY;
            }
        }
    }

    public void moveSelectedTo(double normX, double normY) {
        if (selectedFlower != null) {
            selectedFlower.normX = clamp(normX, 0.08, 0.92);
            selectedFlower.normY = clamp(normY, 0.12, 0.92);
            if (!selectedFlower.currentlyTracked) {
                selectedFlower.trackedNormX = selectedFlower.normX;
                selectedFlower.trackedNormY = selectedFlower.normY;
            }
        }
    }

    public void resetSelectedPosition() {
        if (selectedFlower == null) {
            return;
        }
        selectedFlower.normX = DEFAULT_NORM_X;
        selectedFlower.normY = DEFAULT_NORM_Y;
        selectedFlower.yawDegrees = DEFAULT_YAW;
        selectedFlower.userScale = 1.0;
        if (!selectedFlower.currentlyTracked) {
            selectedFlower.trackedNormX = DEFAULT_NORM_X;
            selectedFlower.trackedNormY = DEFAULT_NORM_Y;
            selectedFlower.tiltRollDegrees = 0.0;
            selectedFlower.markerDistanceScale = 1.0;
        }
    }

    public void resetSceneTransforms() {
        demoCursorX = DEFAULT_NORM_X;
        demoCursorY = DEFAULT_NORM_Y;
        for (int i = 0; i < placedFlowers.size(); i++) {
            PlacedFlower pf = placedFlowers.get(i);
            double staggerX = (i == 0) ? 0.0 : ((i % 3) - 1) * 0.14;
            double staggerY = (i == 0) ? 0.0 : ((i / 3) % 2) * 0.09;
            pf.normX = clamp(DEFAULT_NORM_X + staggerX, 0.16, 0.84);
            pf.normY = clamp(DEFAULT_NORM_Y + staggerY, 0.22, 0.86);
            pf.yawDegrees = DEFAULT_YAW;
            pf.userScale = 1.0;
            if (!pf.currentlyTracked) {
                pf.trackedNormX = pf.normX;
                pf.trackedNormY = pf.normY;
                pf.tiltRollDegrees = 0.0;
                pf.markerDistanceScale = 1.0;
            }
        }
    }

    public void clearAll() {
        for (PlacedFlower pf : placedFlowers) {
            Flower3DFactory.disposeFlowerNode(pf.getNode3D());
        }
        placedFlowers.clear();
        selectedFlower = null;
        demoCursorX = DEFAULT_NORM_X;
        demoCursorY = DEFAULT_NORM_Y;
    }

    /**
     * Anchors placed flowers smoothly to currently detected OpenCV marker positions & orientations.
     * Supports multiple flowers mapped across multiple simultaneous markers or clustered cleanly
     * around a single marker, falling back to Demo Placement Mode when no markers are visible.
     */
    public void updateTracking(List<ARTrackingResult> detections, boolean markerTrackingEnabled) {
        if (!markerTrackingEnabled || detections == null || detections.isEmpty() || placedFlowers.isEmpty()) {
            for (PlacedFlower pf : placedFlowers) {
                pf.currentlyTracked = false;
                pf.anchoredMarkerCode = null;
                pf.tiltRollDegrees = 0.0;
                pf.markerDistanceScale = 1.0;
                pf.trackedNormX = pf.normX;
                pf.trackedNormY = pf.normY;
            }
            return;
        }

        Map<PlacedFlower, ARTrackingResult> assignments = new LinkedHashMap<>();
        Set<ARTrackingResult> usedMarkers = new LinkedHashSet<>();

        // Pass 1: Match flowers that correspond directly to a specific printed marker (Hibiscus, Rose, Sunflower)
        for (PlacedFlower pf : placedFlowers) {
            String linked = pf.getModel().getLinkedMarkerCode();
            if (linked == null) {
                continue;
            }
            for (ARTrackingResult det : detections) {
                if (det.isDetected() && linked.equalsIgnoreCase(det.getMarkerCode())) {
                    assignments.put(pf, det);
                    usedMarkers.add(det);
                    break;
                }
            }
        }

        // Pass 2: Assign remaining flowers to unoccupied markers first, then share detected markers
        List<ARTrackingResult> availablePool = new ArrayList<>();
        for (ARTrackingResult det : detections) {
            if (det.isDetected() && !usedMarkers.contains(det)) {
                availablePool.add(det);
            }
        }
        if (availablePool.isEmpty()) {
            for (ARTrackingResult det : detections) {
                if (det.isDetected()) {
                    availablePool.add(det);
                }
            }
        }

        int poolIdx = 0;
        for (PlacedFlower pf : placedFlowers) {
            if (!assignments.containsKey(pf) && !availablePool.isEmpty()) {
                assignments.put(pf, availablePool.get(poolIdx % availablePool.size()));
                poolIdx++;
            }
        }

        // Track how many flowers share the same marker so bouquet flowers don't overlap identically
        Map<String, Integer> countPerMarker = new LinkedHashMap<>();
        for (PlacedFlower pf : placedFlowers) {
            ARTrackingResult res = assignments.get(pf);
            if (res == null || res.getCenterX() < 0) {
                pf.currentlyTracked = false;
                pf.anchoredMarkerCode = null;
                pf.tiltRollDegrees = 0.0;
                pf.markerDistanceScale = 1.0;
                pf.trackedNormX = pf.normX;
                pf.trackedNormY = pf.normY;
                continue;
            }

            String code = res.getMarkerCode();
            int slotIndex = countPerMarker.getOrDefault(code, 0);
            countPerMarker.put(code, slotIndex + 1);

            double sharedFanX = (slotIndex == 0) ? 0.0 : ((slotIndex % 2 == 1 ? 1 : -1) * ((slotIndex + 1) / 2) * 0.11);
            double userDeltaY = pf.normY - DEFAULT_NORM_Y;
            double targetX = clamp((res.getCenterX() / CameraService.TARGET_WIDTH) + sharedFanX, 0.06, 0.94);
            double targetY = clamp((res.getCenterY() / CameraService.TARGET_HEIGHT) + userDeltaY, 0.10, 0.94);
            double targetRoll = clamp(res.getRollDegrees(), -45.0, 45.0);
            double targetScale = clamp(res.getMarkerSpanPx() / 165.0, 0.70, 1.65);

            double alpha = pf.currentlyTracked ? 0.45 : 1.0;
            pf.trackedNormX = lerp(pf.trackedNormX, targetX, alpha);
            pf.trackedNormY = lerp(pf.trackedNormY, targetY, alpha);
            pf.tiltRollDegrees = lerp(pf.tiltRollDegrees, targetRoll, alpha);
            pf.markerDistanceScale = lerp(pf.markerDistanceScale, targetScale, alpha);
            pf.anchoredMarkerCode = code;
            pf.currentlyTracked = true;
        }
    }

    private static double lerp(double a, double b, double alpha) {
        return a + (b - a) * alpha;
    }

    private static double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }
}
