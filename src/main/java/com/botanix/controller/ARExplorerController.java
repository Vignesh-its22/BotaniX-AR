package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.ar.ARTrackingResult;
import com.botanix.ar.MarkerCodeRegistry;
import com.botanix.camera.CameraService;
import com.botanix.javafx.InteractivePlant3DViewport;
import com.botanix.models.PartType;
import com.botanix.models.Plant;
import com.botanix.models.PlantPart;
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
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

import java.io.File;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Controller for Module 2: AR Plant Explorer (Windows-reliable OpenCV Webcam + Marker Test / Demo Mode + 3D Overlay).
 */
public class ARExplorerController implements ViewLifecycle {

    @FXML private ComboBox<CameraService.CameraDevice> cameraSelector;
    @FXML private Button btnStartCamera;
    @FXML private Button btnPauseResume;
    @FXML private Button btnStopCamera;
    @FXML private Label trackingModeBadge;
    @FXML private StackPane cameraFeedContainer;
    @FXML private ImageView cameraImageView;
    @FXML private VBox noCameraOverlay;
    @FXML private Label detectionBannerLabel;

    @FXML private ComboBox<Plant> demoPlantSelector;
    @FXML private Label detectedPlantTitle;
    @FXML private Label detectedPlantScientific;
    @FXML private Label detectedMarkerPill;
    @FXML private StackPane viewport3DHost;
    @FXML private TextArea detectedPlantInfoArea;

    private InteractivePlant3DViewport viewport3D;
    private Plant activePlant;
    private String lastLoggedMarker = "";
    private final AtomicBoolean scanningCameras = new AtomicBoolean(false);

    @FXML
    public void initialize() {
        viewport3D = new InteractivePlant3DViewport();
        viewport3D.setAutoRotate(AppContext.getInstance().getSettingsService().getSettings().isAutoRotate3d());
        viewport3D.setShowLabels(AppContext.getInstance().getSettingsService().getSettings().isShow3dLabels());
        viewport3D.setOnPartSelected(this::showPartInfo);
        viewport3DHost.getChildren().add(viewport3D);

        // Bind preview ImageView smoothly to container size
        cameraImageView.fitWidthProperty().bind(cameraFeedContainer.widthProperty().subtract(16));
        cameraImageView.fitHeightProperty().bind(cameraFeedContainer.heightProperty().subtract(16));

        AppContext.getInstance().getPlantService().addChangeListener(() -> Platform.runLater(this::reloadPlantOptions));
        reloadPlantOptions();
        scanCamerasAsync();
    }

    @Override
    public void onViewActivated(Plant selectedPlant) {
        reloadPlantOptions();
        if (selectedPlant != null) {
            demoPlantSelector.getSelectionModel().select(selectedPlant);
            displayPlantModel(selectedPlant, selectedPlant.getMarkerCode(), 1.0, "Direct Library Selection");
        }
    }

    @Override
    public void onViewDeactivated() {
        handleStopCamera();
    }

    private void reloadPlantOptions() {
        List<Plant> plants = AppContext.getInstance().getPlantService().getAllPlants();
        Plant current = demoPlantSelector.getSelectionModel().getSelectedItem();
        demoPlantSelector.getItems().setAll(plants);
        if (current != null) {
            demoPlantSelector.getItems().stream()
                    .filter(p -> p.getId() == current.getId())
                    .findFirst()
                    .ifPresent(p -> demoPlantSelector.getSelectionModel().select(p));
        } else if (!plants.isEmpty()) {
            demoPlantSelector.getSelectionModel().select(0);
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
        Thread t = new Thread(() -> {
            try {
                List<CameraService.CameraDevice> found = AppContext.getInstance().getCameraService().detectAvailableCameras();
                Platform.runLater(() -> {
                    cameraSelector.getItems().setAll(found);
                    if (found.isEmpty()) {
                        cameraSelector.getItems().add(new CameraService.CameraDevice(0, "No Webcam Detected (Demo Mode)"));
                        cameraSelector.getSelectionModel().select(0);
                        trackingModeBadge.setText("DEMO READY");
                        trackingModeBadge.getStyleClass().setAll("warning-pill");
                    } else {
                        int preferred = AppContext.getInstance().getSettingsService().getSettings().getPreferredCameraIndex();
                        cameraSelector.getSelectionModel().select(
                                found.stream().filter(d -> d.getIndex() == preferred).findFirst().orElse(found.get(0)));
                        trackingModeBadge.setText("CAMERA READY");
                        trackingModeBadge.getStyleClass().setAll("status-pill");
                    }
                });
            } finally {
                scanningCameras.set(false);
            }
        }, "BotaniX-Camera-Probe");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    private void handleStartCamera() {
        CameraService.CameraDevice selected = cameraSelector.getSelectionModel().getSelectedItem();
        int idx = selected != null ? selected.getIndex() : 0;

        AppContext ctx = AppContext.getInstance();
        ctx.getMarkerDetector().setConfidenceThreshold(ctx.getSettingsService().getSettings().getArDetectionThreshold());

        trackingModeBadge.setText("STARTING...");
        trackingModeBadge.getStyleClass().setAll("status-pill");
        btnStartCamera.setDisable(true);

        // Open webcam asynchronously so JavaFX UI thread never blocks during driver initialization
        Thread starter = new Thread(() -> {
            boolean started = (selected != null)
                    ? ctx.getCameraService().startCamera(idx, selected.getPreferredApi(), this::onCameraFrame, this::onCameraUnavailable)
                    : ctx.getCameraService().startCamera(idx, this::onCameraFrame, this::onCameraUnavailable);

            Platform.runLater(() -> {
                if (started) {
                    noCameraOverlay.setVisible(false);
                    btnStartCamera.setDisable(true);
                    btnPauseResume.setDisable(false);
                    btnPauseResume.setText("⏸ Pause");
                    btnStopCamera.setDisable(false);
                    trackingModeBadge.setText("LIVE WEBCAM");
                    trackingModeBadge.getStyleClass().setAll("status-pill");
                }
            });
        }, "BotaniX-Camera-Starter");
        starter.setDaemon(true);
        starter.start();
    }

    private void onCameraUnavailable(String unavailableMsg) {
        noCameraOverlay.setVisible(true);
        btnStartCamera.setDisable(false);
        btnPauseResume.setDisable(true);
        btnStopCamera.setDisable(true);
        trackingModeBadge.setText("DEMO MODE");
        trackingModeBadge.getStyleClass().setAll("warning-pill");
        detectionBannerLabel.setText(unavailableMsg + " Use 'Test Marker' below for Demo Mode.");
        detectionBannerLabel.getStyleClass().setAll("warning-pill");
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
        trackingModeBadge.setText(nextPause ? "PAUSED" : "LIVE WEBCAM");
    }

    @FXML
    private void handleStopCamera() {
        AppContext.getInstance().getCameraService().stopCamera();
        btnStartCamera.setDisable(false);
        btnPauseResume.setDisable(true);
        btnPauseResume.setText("⏸ Pause");
        btnStopCamera.setDisable(true);
        noCameraOverlay.setVisible(true);
        trackingModeBadge.setText("STOPPED");
        trackingModeBadge.getStyleClass().setAll("status-pill");
    }

    private void onCameraFrame(Image fxFrame, ARTrackingResult result) {
        if (fxFrame != null) {
            cameraImageView.setImage(fxFrame);
            noCameraOverlay.setVisible(false);
        }

        if (result != null && result.isDetected() && result.getMatchedPlant() != null) {
            Plant matched = result.getMatchedPlant();
            detectionBannerLabel.setText(String.format(
                    "Detected Marker %s -> %s (Confidence: %.0f%% | %s)",
                    result.getMarkerCode(), matched.getCommonName(),
                    result.getConfidence() * 100.0, result.getDetectionMethod()));
            detectionBannerLabel.getStyleClass().setAll("status-pill");

            if (activePlant == null || activePlant.getId() != matched.getId()) {
                displayPlantModel(matched, result.getMarkerCode(), result.getConfidence(), result.getDetectionMethod());
            }
            if (!result.getMarkerCode().equals(lastLoggedMarker)) {
                lastLoggedMarker = result.getMarkerCode();
                AppContext.getInstance().getPlantService().recordMarkerDetection(matched);
            }
        } else {
            detectionBannerLabel.setText("No marker detected. Hold a printed BotaniX AR marker card flat under even lighting.");
            detectionBannerLabel.getStyleClass().setAll("warning-pill");
        }
    }

    @FXML
    private void handleRunDemoDetection() {
        Plant chosen = demoPlantSelector.getSelectionModel().getSelectedItem();
        if (chosen == null) {
            return;
        }
        handleStopCamera();

        if (!OpenCVLoader.load()) {
            detectionBannerLabel.setText("OpenCV unavailable (" + OpenCVLoader.getStatusMessage() + ") — showing offline plant preview.");
            displayPlantModel(chosen, chosen.getMarkerCode(), 1.0, "Offline Preview");
            return;
        }

        if (MarkerCodeRegistry.getPattern(chosen.getMarkerCode()) == null) {
            detectionBannerLabel.setText("DEMO MODE: Custom admin plant '" + chosen.getCommonName() + "' (" + chosen.getMarkerCode() + ").");
            detectionBannerLabel.getStyleClass().setAll("status-pill");
            displayPlantModel(chosen, chosen.getMarkerCode(), 1.0, "Demo Mode (Custom Record)");
            return;
        }

        MarkerDetector detector = AppContext.getInstance().getMarkerDetector();
        Mat cardMat = detector.loadMarkerCardBgr(chosen);
        if (cardMat == null || cardMat.empty()) {
            detectionBannerLabel.setText("Marker card asset missing for " + chosen.getMarkerCode());
            detectionBannerLabel.getStyleClass().setAll("warning-pill");
            return;
        }

        Mat scene = new Mat(480, 640, CvType.CV_8UC3, new Scalar(232, 240, 234));
        Mat resizedCard = new Mat();
        try {
            Imgproc.resize(cardMat, resizedCard, new Size(270, 322));
            resizedCard.copyTo(scene.submat(new org.opencv.core.Rect(185, 78, 270, 322)));
            Imgproc.putText(scene, "DEMO MODE - OpenCV Marker Test", new Point(18, 30),
                    Imgproc.FONT_HERSHEY_SIMPLEX, 0.65, new Scalar(27, 94, 32), 2);

            ARTrackingResult result = detector.detect(scene, true);
            if (result.isDetected()) {
                detector.drawOverlay(scene, result);
            }

            Image preview = ImageUtils.matToFXImage(scene);
            trackingModeBadge.setText("DEMO MODE");
            trackingModeBadge.getStyleClass().setAll("warning-pill");
            onCameraFrame(preview, result);
        } finally {
            cardMat.release();
            resizedCard.release();
            scene.release();
        }
    }

    @FXML
    private void handleTestAllMarkers() {
        handleStopCamera();
        if (!OpenCVLoader.load()) {
            new Alert(Alert.AlertType.WARNING, "OpenCV native library is not loaded.").showAndWait();
            return;
        }

        MarkerDetector detector = AppContext.getInstance().getMarkerDetector();
        List<Plant> plants = AppContext.getInstance().getPlantService().getAllPlants();
        StringBuilder report = new StringBuilder("Independent OpenCV Marker Verification Results:\n\n");
        int passed = 0;
        int checked = 0;

        for (Plant p : plants) {
            if (MarkerCodeRegistry.getPattern(p.getMarkerCode()) == null) {
                continue;
            }
            checked++;
            Mat card = detector.loadMarkerCardBgr(p);
            if (card == null || card.empty()) {
                report.append("✘ ").append(p.getMarkerCode()).append(" (").append(p.getCommonName()).append("): Marker image missing\n");
                continue;
            }
            Mat scene = new Mat(480, 640, CvType.CV_8UC3, new Scalar(236, 242, 237));
            Mat resized = new Mat();
            try {
                Imgproc.resize(card, resized, new Size(260, 310));
                resized.copyTo(scene.submat(new org.opencv.core.Rect(190, 85, 260, 310)));
                ARTrackingResult res = detector.detect(scene, true);
                if (res.isDetected() && res.getMarkerCode().equalsIgnoreCase(p.getMarkerCode())) {
                    passed++;
                    report.append(String.format("✔ %s -> %s (%.0f%% via %s)\n",
                            res.getMarkerCode(), res.getMatchedPlant().getCommonName(),
                            res.getConfidence() * 100.0, res.getDetectionMethod()));
                } else {
                    report.append("✘ ").append(p.getMarkerCode()).append(" -> Not detected\n");
                }
            } finally {
                card.release();
                resized.release();
                scene.release();
            }
        }

        Alert alert = new Alert(passed == checked ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
        alert.setTitle("Marker Detection Diagnostic");
        alert.setHeaderText(passed + " / " + checked + " Registered Plant Markers Verified");
        alert.setContentText(report.toString());
        alert.showAndWait();
    }

    @FXML
    private void handleTestImageFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Marker Photo / Image for OpenCV AR Detection");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.bmp"));
        File file = chooser.showOpenDialog(cameraFeedContainer.getScene().getWindow());
        if (file == null) {
            return;
        }
        handleStopCamera();
        if (!OpenCVLoader.load()) {
            new Alert(Alert.AlertType.WARNING, "OpenCV native library is not loaded.").showAndWait();
            return;
        }
        Mat img = Imgcodecs.imread(file.getAbsolutePath());
        if (img.empty()) {
            img.release();
            new Alert(Alert.AlertType.ERROR, "Unable to read image file: " + file.getName()).showAndWait();
            return;
        }
        try {
            MarkerDetector detector = AppContext.getInstance().getMarkerDetector();
            ARTrackingResult result = detector.detect(img, true);
            if (result.isDetected()) {
                detector.drawOverlay(img, result);
            }
            Image fx = ImageUtils.matToFXImage(img);
            trackingModeBadge.setText("IMAGE TEST");
            trackingModeBadge.getStyleClass().setAll("status-pill");
            onCameraFrame(fx, result);
        } finally {
            img.release();
        }
    }

    @FXML
    private void handleShowMarkersDialog() {
        Stage dialog = new Stage();
        dialog.setTitle("BotaniX AR — Printable Marker Cards");
        VBox box = new VBox(10);
        box.setPadding(new Insets(14));
        box.setStyle("-fx-background-color: white;");

        Label info = new Label("Print these marker cards (also saved in resources/markers/) on white paper and hold one flat in front of your webcam.");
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

    private void displayPlantModel(Plant plant, String markerCode, double confidence, String method) {
        this.activePlant = plant;
        detectedPlantTitle.setText(plant.getCommonName() + " (" + plant.getCategoryName() + ")");
        detectedPlantScientific.setText(plant.getScientificName() + " • Matched via " + method);
        detectedMarkerPill.setText(String.format("Marker: %s (%.0f%%)", markerCode, confidence * 100.0));
        viewport3D.loadPlantModel(plant.getModelReference());
        detectedPlantInfoArea.setText(
                "Description: " + plant.getDescription() + "\n" +
                "Habitat: " + plant.getHabitat() + "\n" +
                "Uses: " + plant.getUses()
        );
    }

    private void showPartInfo(PartType partType) {
        if (partType == null) {
            if (activePlant != null) {
                detectedPlantInfoArea.setText(
                        "Complete Plant: " + activePlant.getCommonName() + "\n" +
                        "Description: " + activePlant.getDescription() + "\n" +
                        "Habitat: " + activePlant.getHabitat());
            }
            return;
        }
        Optional<PlantPart> partOpt = AppContext.getInstance().getPlantService()
                .getPartDetails(partType, activePlant != null ? activePlant.getId() : null);
        partOpt.ifPresent(part -> detectedPlantInfoArea.setText(
                "Selected Part: " + part.getTitle() + "\n" +
                "Function: " + part.getFunctionSummary() + "\n\n" +
                part.getDetailedDescription()
        ));
    }

    @FXML private void showCompletePlant() { viewport3D.highlightPart(null); showPartInfo(null); }
    @FXML private void highlightRoot() { viewport3D.highlightPart(PartType.ROOT); showPartInfo(PartType.ROOT); }
    @FXML private void highlightStem() { viewport3D.highlightPart(PartType.STEM); showPartInfo(PartType.STEM); }
    @FXML private void highlightLeaf() { viewport3D.highlightPart(PartType.LEAF); showPartInfo(PartType.LEAF); }
    @FXML private void highlightFlower() { viewport3D.highlightPart(PartType.FLOWER); showPartInfo(PartType.FLOWER); }
    @FXML private void highlightFruit() { viewport3D.highlightPart(PartType.FRUIT); showPartInfo(PartType.FRUIT); }
    @FXML private void highlightSeed() { viewport3D.highlightPart(PartType.SEED); showPartInfo(PartType.SEED); }
}
