package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.ar.ARSceneManager;
import com.botanix.ar.ARTrackingResult;
import com.botanix.camera.CameraService;
import com.botanix.javafx.FlowerOverlayRenderer;
import com.botanix.models.FlowerModel;
import com.botanix.models.Plant;
import com.botanix.utils.ImageUtils;
import com.botanix.utils.OpenCVLoader;
import com.botanix.vision.MarkerDetector;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.io.InputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Controller for Real-Time Interactive Flower AR Studio:
 * - Connects live OpenCV multi-marker camera frames with FlowerOverlayRenderer (transparent SubScene)
 * - Coordinates FlowerLibraryController selections & additions into ARSceneManager
 * - Implements Demo Placement Mode and all 10 interactive per-flower controls.
 */
public class ARFlowerPlacementController implements ViewLifecycle {

    @FXML private FlowerLibraryController flowerLibraryController;

    @FXML private ComboBox<CameraService.CameraDevice> cameraSelector;
    @FXML private Button btnStartCamera;
    @FXML private Button btnPauseResume;
    @FXML private Button btnStopCamera;
    @FXML private ToggleButton btnMarkerTracking;

    @FXML private StackPane arViewportHost;
    @FXML private Label trackingStatusBadge;
    @FXML private Label placementStatusLabel;
    @FXML private ComboBox<ARSceneManager.PlacedFlower> placedFlowerSelector;

    private final ARSceneManager sceneManager = new ARSceneManager();
    private FlowerOverlayRenderer overlayRenderer;
    private final AtomicBoolean scanningCameras = new AtomicBoolean(false);
    private boolean syncingSelector = false;
    private boolean markerTrackingEnabled = true;

    @FXML
    public void initialize() {
        overlayRenderer = new FlowerOverlayRenderer(sceneManager);
        arViewportHost.getChildren().setAll(overlayRenderer);

        overlayRenderer.setOnFlowerSelected(flower -> refreshPlacedSelectorAndStatus());
        overlayRenderer.setOnDemoPositionSelected((nx, ny) -> {
            ARSceneManager.PlacedFlower sel = sceneManager.getSelectedFlower();
            if (sel != null) {
                placementStatusLabel.setText(String.format(
                        "Demo Placement Mode (Screen-Fixed): %s positioned at (%.0f%%, %.0f%%). Drag or click to move.",
                        sel.getModel().getName(), nx * 100.0, ny * 100.0));
            } else {
                placementStatusLabel.setText(String.format(
                        "Demo placement target set at (%.0f%%, %.0f%%). Click 'Add to Camera' on any flower.",
                        nx * 100.0, ny * 100.0));
            }
            refreshPlacedSelectorAndStatus();
        });

        if (flowerLibraryController != null) {
            flowerLibraryController.setOnSelectFlower(flower -> {
                placementStatusLabel.setText("Selected 3D model: " + flower.getName()
                        + " (" + flower.getScientificName() + "). Click '+ Add to Camera' to place in AR scene.");
            });
            flowerLibraryController.setOnAddToCamera(this::addFlowerToCamera);
        }

        if (placedFlowerSelector != null) {
            placedFlowerSelector.valueProperty().addListener((obs, oldVal, newVal) -> {
                if (!syncingSelector && newVal != null) {
                    sceneManager.setSelectedFlower(newVal);
                    overlayRenderer.syncSceneNodes();
                    updateSelectionInfoLabel();
                }
            });
        }

        btnMarkerTracking.setSelected(true);
        btnMarkerTracking.setOnAction(e -> {
            markerTrackingEnabled = btnMarkerTracking.isSelected();
            btnMarkerTracking.setText(markerTrackingEnabled ? "🎯 Marker Tracking: ON" : "📍 Demo Placement: ON");
            if (!markerTrackingEnabled) {
                sceneManager.updateTracking(List.of(), false);
                overlayRenderer.syncSceneNodes();
                trackingStatusBadge.setText("DEMO PLACEMENT");
                trackingStatusBadge.getStyleClass().setAll("warning-pill");
                placementStatusLabel.setText("Demo Placement Mode (Screen-Fixed): Click/drag inside the camera view or use Move buttons.");
            }
            refreshPlacedSelectorAndStatus();
        });

        scanCamerasAsync();
    }

    @Override
    public void onViewActivated(Plant selectedPlant) {
        if (selectedPlant != null && flowerLibraryController != null) {
            AppContext.getInstance().getFlowerCatalogService()
                    .findByName(selectedPlant.getCommonName())
                    .ifPresent(flowerLibraryController::selectFlower);
        }
    }

    @Override
    public void onViewDeactivated() {
        handleStopCamera();
    }

    public ARSceneManager getSceneManager() {
        return sceneManager;
    }

    public FlowerOverlayRenderer getOverlayRenderer() {
        return overlayRenderer;
    }

    public void addFlowerToCamera(FlowerModel model) {
        if (model == null) {
            return;
        }
        ARSceneManager.PlacedFlower placed = sceneManager.addFlower(model);
        overlayRenderer.syncSceneNodes();
        refreshPlacedSelectorAndStatus();
        if (placed != null) {
            placementStatusLabel.setText("Added " + model.getName() + " (#" + placed.getInstanceId()
                    + ") to AR scene. Total flowers: " + sceneManager.getPlacedFlowers().size());
        }
    }

    @FXML
    private void handleScanCameras() {
        scanCamerasAsync();
    }

    private void scanCamerasAsync() {
        if (AppContext.getInstance().getCameraService().isRunning()) {
            return;
        }
        if (scanningCameras.getAndSet(true)) {
            return;
        }
        cameraSelector.getItems().clear();
        cameraSelector.setPromptText("Scanning cameras...");
        Thread probe = new Thread(() -> {
            try {
                List<CameraService.CameraDevice> found = AppContext.getInstance().getCameraService().detectAvailableCameras();
                Platform.runLater(() -> {
                    cameraSelector.getItems().setAll(found);
                    if (found.isEmpty()) {
                        cameraSelector.getItems().add(new CameraService.CameraDevice(0, "No Webcam Detected (Demo Mode)"));
                        cameraSelector.getSelectionModel().select(0);
                        trackingStatusBadge.setText("DEMO READY");
                        trackingStatusBadge.getStyleClass().setAll("warning-pill");
                    } else {
                        int preferred = AppContext.getInstance().getSettingsService().getSettings().getPreferredCameraIndex();
                        cameraSelector.getSelectionModel().select(
                                found.stream().filter(d -> d.getIndex() == preferred).findFirst().orElse(found.get(0)));
                        trackingStatusBadge.setText("CAMERA READY");
                        trackingStatusBadge.getStyleClass().setAll("status-pill");
                    }
                });
            } finally {
                scanningCameras.set(false);
            }
        }, "BotaniX-FlowerAR-Probe");
        probe.setDaemon(true);
        probe.start();
    }

    @FXML
    private void handleStartCamera() {
        CameraService.CameraDevice selected = cameraSelector.getSelectionModel().getSelectedItem();
        int idx = selected != null ? selected.getIndex() : 0;

        AppContext ctx = AppContext.getInstance();
        ctx.getMarkerDetector().setConfidenceThreshold(ctx.getSettingsService().getSettings().getArDetectionThreshold());

        trackingStatusBadge.setText("STARTING...");
        trackingStatusBadge.getStyleClass().setAll("status-pill");
        btnStartCamera.setDisable(true);

        Thread starter = new Thread(() -> {
            int api = selected != null ? selected.getPreferredApi() : org.opencv.videoio.Videoio.CAP_ANY;
            boolean started = ctx.getCameraService().startMultiMarkerCamera(
                    idx, api, this::onCameraFrame, this::onCameraUnavailable);
            Platform.runLater(() -> {
                if (started) {
                    btnStartCamera.setDisable(true);
                    btnPauseResume.setDisable(false);
                    btnPauseResume.setText("⏸ Pause");
                    btnStopCamera.setDisable(false);
                    trackingStatusBadge.setText("LIVE WEBCAM");
                    trackingStatusBadge.getStyleClass().setAll("status-pill");
                }
            });
        }, "BotaniX-FlowerAR-Starter");
        starter.setDaemon(true);
        starter.start();
    }

    private void onCameraUnavailable(String message) {
        btnStartCamera.setDisable(false);
        btnPauseResume.setDisable(true);
        btnStopCamera.setDisable(true);
        trackingStatusBadge.setText("DEMO MODE");
        trackingStatusBadge.getStyleClass().setAll("warning-pill");
        placementStatusLabel.setText(message + " Use Demo Placement Mode or 'Demo Marker Track' below.");
        showDemoBackdrop();
    }

    @FXML
    private void handlePauseResume() {
        CameraService cs = AppContext.getInstance().getCameraService();
        if (!cs.isRunning()) {
            return;
        }
        boolean nextPause = !cs.isPaused();
        cs.setPaused(nextPause);
        btnPauseResume.setText(nextPause ? "▶ Resume" : "⏸ Pause");
        trackingStatusBadge.setText(nextPause ? "PAUSED" : "LIVE WEBCAM");
    }

    @FXML
    private void handleStopCamera() {
        AppContext.getInstance().getCameraService().stopCamera();
        btnStartCamera.setDisable(false);
        btnPauseResume.setDisable(true);
        btnPauseResume.setText("⏸ Pause");
        btnStopCamera.setDisable(true);
        sceneManager.updateTracking(List.of(), false);
        overlayRenderer.clearCameraFrame();
        overlayRenderer.syncSceneNodes();
        trackingStatusBadge.setText("STOPPED");
        trackingStatusBadge.getStyleClass().setAll("status-pill");
        refreshPlacedSelectorAndStatus();
    }

    private void onCameraFrame(Image fxFrame, List<ARTrackingResult> detections) {
        overlayRenderer.updateCameraFrame(fxFrame);
        sceneManager.updateTracking(detections, markerTrackingEnabled);
        overlayRenderer.syncSceneNodes();

        if (!markerTrackingEnabled) {
            trackingStatusBadge.setText("DEMO PLACEMENT");
            trackingStatusBadge.getStyleClass().setAll("warning-pill");
            refreshPlacedSelectorAndStatus();
            return;
        }

        if (detections != null && !detections.isEmpty()) {
            long trackedFlowers = sceneManager.getPlacedFlowers().stream()
                    .filter(ARSceneManager.PlacedFlower::isCurrentlyTracked).count();
            String codes = detections.stream().map(ARTrackingResult::getMarkerCode).distinct()
                    .reduce((a, b) -> a + ", " + b).orElse("Marker");
            trackingStatusBadge.setText("TRACKED: " + codes);
            trackingStatusBadge.getStyleClass().setAll("status-pill");
            placementStatusLabel.setText(String.format(
                    "Marker Tracking Active (%s) — %d placed flower(s) anchored to live marker pose.",
                    codes, trackedFlowers));
        } else {
            trackingStatusBadge.setText("DEMO PLACEMENT");
            trackingStatusBadge.getStyleClass().setAll("warning-pill");
            placementStatusLabel.setText(
                    "No marker detected — Demo Placement Mode (Screen-Fixed) active. Show a BotaniX marker or click viewport to position.");
        }
        refreshPlacedSelectorOnly();
    }

    /**
     * Explicit Demo Marker Tracking verification mode: places real Hibiscus + Sunflower marker cards
     * into a 640x480 OpenCV frame, runs MarkerDetector.detectAll, and anchors 3D flowers to them.
     */
    @FXML
    private void handleDemoMarkerTrack() {
        handleStopCamera();
        if (!OpenCVLoader.load()) {
            showDemoBackdrop();
            placementStatusLabel.setText("OpenCV unavailable — using screen-fixed Demo Placement Mode.");
            return;
        }

        List<Plant> plants = AppContext.getInstance().getPlantService().getAllPlants();
        Plant hibPlant = plants.stream().filter(p -> "MK-HIB-03".equalsIgnoreCase(p.getMarkerCode())).findFirst().orElse(null);
        Plant sunPlant = plants.stream().filter(p -> "MK-SUN-01".equalsIgnoreCase(p.getMarkerCode())).findFirst().orElse(null);

        MarkerDetector detector = AppContext.getInstance().getMarkerDetector();
        Mat card1 = detector.loadMarkerCardBgr(hibPlant);
        Mat card2 = detector.loadMarkerCardBgr(sunPlant);
        if (card1 == null || card2 == null) {
            if (card1 != null) card1.release();
            if (card2 != null) card2.release();
            showDemoBackdrop();
            return;
        }

        if (sceneManager.getPlacedFlowers().isEmpty()) {
            AppContext.getInstance().getFlowerCatalogService().findById("hibiscus").ifPresent(sceneManager::addFlower);
            AppContext.getInstance().getFlowerCatalogService().findById("sunflower").ifPresent(sceneManager::addFlower);
        }

        Mat scene = new Mat(480, 640, CvType.CV_8UC3, new Scalar(212, 226, 214));
        Mat r1 = new Mat();
        Mat r2 = new Mat();
        try {
            Imgproc.resize(card1, r1, new Size(210, 250));
            Imgproc.resize(card2, r2, new Size(210, 250));
            r1.copyTo(scene.submat(new Rect(55, 115, 210, 250)));
            r2.copyTo(scene.submat(new Rect(375, 115, 210, 250)));
            Imgproc.putText(scene, "DEMO MULTI-MARKER TRACKING TEST", new Point(115, 36),
                    Imgproc.FONT_HERSHEY_SIMPLEX, 0.65, new Scalar(27, 94, 32), 2);

            List<ARTrackingResult> results = detector.detectAll(scene, true);
            detector.drawReticles(scene, results);
            Image fxImg = ImageUtils.matToFXImage(scene);

            markerTrackingEnabled = true;
            btnMarkerTracking.setSelected(true);
            btnMarkerTracking.setText("🎯 Marker Tracking: ON");
            onCameraFrame(fxImg, results);
        } finally {
            card1.release();
            card2.release();
            r1.release();
            r2.release();
            scene.release();
        }
    }

    private void showDemoBackdrop() {
        WritableImage bg = new WritableImage(640, 480);
        var pw = bg.getPixelWriter();
        for (int y = 0; y < 480; y++) {
            double t = y / 480.0;
            Color c = Color.color(0.11 + t * 0.05, 0.22 + t * 0.08, 0.14 + t * 0.05);
            for (int x = 0; x < 640; x++) {
                pw.setColor(x, y, c);
            }
        }
        overlayRenderer.updateCameraFrame(bg);
        overlayRenderer.syncSceneNodes();
    }

    @FXML
    private void handleShowMarkersDialog() {
        Stage dialog = new Stage();
        dialog.setTitle("BotaniX AR — Printable Marker Cards");
        VBox box = new VBox(10);
        box.setPadding(new Insets(14));
        box.setStyle("-fx-background-color: white;");

        Label info = new Label("Hold one or more printed marker cards in front of the webcam to anchor multiple 3D flowers simultaneously.");
        info.setWrapText(true);
        info.setStyle("-fx-font-weight: bold; -fx-text-fill: #1B5E20;");

        ImageView sheetView = new ImageView();
        sheetView.setPreserveRatio(true);
        sheetView.setFitWidth(760);
        try (InputStream in = getClass().getResourceAsStream("/markers/ALL_MARKERS_PRINT_SHEET.png")) {
            if (in != null) {
                sheetView.setImage(new Image(in));
            }
        } catch (Exception ignored) {
        }

        ScrollPane scroll = new ScrollPane(sheetView);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(600);
        box.getChildren().addAll(info, scroll);
        dialog.setScene(new Scene(box, 810, 680));
        dialog.show();
    }

    // ---- 10 Interactive Flower Controls ----

    @FXML
    private void handleAddFlower() {
        FlowerModel selected = flowerLibraryController != null
                ? flowerLibraryController.getSelectedFlower()
                : AppContext.getInstance().getFlowerCatalogService().getAllFlowers().get(0);
        addFlowerToCamera(selected);
    }

    @FXML
    private void handleRemoveSelected() {
        ARSceneManager.PlacedFlower removing = sceneManager.getSelectedFlower();
        if (sceneManager.removeSelected()) {
            overlayRenderer.syncSceneNodes();
            refreshPlacedSelectorAndStatus();
            if (removing != null) {
                placementStatusLabel.setText("Removed " + removing.getModel().getName()
                        + " (#" + removing.getInstanceId() + "). Remaining: " + sceneManager.getPlacedFlowers().size());
            }
        }
    }

    @FXML
    private void handleRotateLeft() {
        sceneManager.rotateSelectedLeft();
        overlayRenderer.syncSceneNodes();
        updateSelectionInfoLabel();
    }

    @FXML
    private void handleRotateRight() {
        sceneManager.rotateSelectedRight();
        overlayRenderer.syncSceneNodes();
        updateSelectionInfoLabel();
    }

    @FXML
    private void handleIncreaseSize() {
        sceneManager.increaseSelectedSize();
        overlayRenderer.syncSceneNodes();
        updateSelectionInfoLabel();
    }

    @FXML
    private void handleDecreaseSize() {
        sceneManager.decreaseSelectedSize();
        overlayRenderer.syncSceneNodes();
        updateSelectionInfoLabel();
    }

    @FXML
    private void handleMoveUp() {
        sceneManager.moveSelectedUp();
        overlayRenderer.syncSceneNodes();
        updateSelectionInfoLabel();
    }

    @FXML
    private void handleMoveDown() {
        sceneManager.moveSelectedDown();
        overlayRenderer.syncSceneNodes();
        updateSelectionInfoLabel();
    }

    @FXML
    private void handleResetPosition() {
        sceneManager.resetSceneTransforms();
        overlayRenderer.syncSceneNodes();
        refreshPlacedSelectorAndStatus();
        placementStatusLabel.setText("Reset flower positions, rotation, and scale.");
    }

    @FXML
    private void handleClearAll() {
        sceneManager.clearAll();
        overlayRenderer.syncSceneNodes();
        refreshPlacedSelectorAndStatus();
        placementStatusLabel.setText("Cleared all 3D flowers from the AR viewport.");
    }

    private void refreshPlacedSelectorOnly() {
        if (placedFlowerSelector == null) {
            return;
        }
        syncingSelector = true;
        try {
            placedFlowerSelector.getItems().setAll(sceneManager.getPlacedFlowers());
            placedFlowerSelector.getSelectionModel().select(sceneManager.getSelectedFlower());
        } finally {
            syncingSelector = false;
        }
    }

    private void refreshPlacedSelectorAndStatus() {
        refreshPlacedSelectorOnly();
        updateSelectionInfoLabel();
    }

    private void updateSelectionInfoLabel() {
        ARSceneManager.PlacedFlower sel = sceneManager.getSelectedFlower();
        if (sel == null) {
            if (sceneManager.getPlacedFlowers().isEmpty()) {
                placementStatusLabel.setText("No flowers placed. Select a flower on the left and click '+ Add to Camera'.");
            }
            return;
        }
        String mode = sel.isCurrentlyTracked()
                ? "Tracked to " + sel.getAnchoredMarkerCode()
                : "Demo Placement (Screen-Fixed)";
        placementStatusLabel.setText(String.format(
                "Selected: %s (#%s) | %s | Yaw %.0f° | Size %.2fx | Total: %d",
                sel.getModel().getName(), sel.getInstanceId(), mode,
                sel.getYawDegrees(), sel.getUserScale(), sceneManager.getPlacedFlowers().size()));
    }
}
