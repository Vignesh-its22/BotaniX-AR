package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.models.Plant;
import com.botanix.utils.OpenCVLoader;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Controls the primary JavaFX sidebar shell, smooth view transitions, and module lifecycles.
 */
public class MainDashboardController {

    @FXML private Button btnDashboard;
    @FXML private Button btnArExplorer;
    @FXML private Button btnFlowerAr;
    @FXML private Button btnPlantLibrary;
    @FXML private Button btnPlantAnatomy;
    @FXML private Button btnLearningCentre;
    @FXML private Button btnQuiz;
    @FXML private Button btnReports;
    @FXML private Button btnAdmin;
    @FXML private Button btnSettings;
    @FXML private Button btnExit;

    @FXML private Label pageTitleLabel;
    @FXML private Label pageSubtitleLabel;
    @FXML private Label openCvStatusBadge;
    @FXML private Label dbStatusBadge;
    @FXML private StackPane contentHost;

    private final Map<String, Node> viewCache = new HashMap<>();
    private final Map<String, Object> controllerCache = new HashMap<>();
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Map<String, String[]> headers = new HashMap<>();

    private String currentKey;

    @FXML
    public void initialize() {
        AppContext context = AppContext.getInstance();
        context.setNavigationHandler(this::switchView);

        navButtons.put("dashboard", btnDashboard);
        navButtons.put("ar", btnArExplorer);
        navButtons.put("flower-ar", btnFlowerAr);
        navButtons.put("library", btnPlantLibrary);
        navButtons.put("anatomy", btnPlantAnatomy);
        navButtons.put("learning", btnLearningCentre);
        navButtons.put("quiz", btnQuiz);
        navButtons.put("reports", btnReports);
        navButtons.put("admin", btnAdmin);
        navButtons.put("settings", btnSettings);

        headers.put("dashboard", new String[]{"Dashboard", "Overview of botanical specimens, 3D models, and learning progress"});
        headers.put("ar", new String[]{"AR Plant Explorer", "Webcam marker detection with OpenCV Java & interactive 3D botanical overlay"});
        headers.put("flower-ar", new String[]{"AR Flower Placement Studio", "Overlay and interactively manipulate 10 3D flowers over live webcam & tracked markers"});
        headers.put("library", new String[]{"Plant Library", "Searchable botanical catalogue linked to 3D models and markers"});
        headers.put("anatomy", new String[]{"Plant Anatomy Explorer", "Inspect Root, Stem, Leaf, Flower, Fruit, and Seed structures in 3D"});
        headers.put("learning", new String[]{"Learning Centre", "Guided botanical lessons with diagrams and 3D plant models"});
        headers.put("quiz", new String[]{"Quiz & Assessment", "Test your botanical knowledge with instant explanations and SQLite scoring"});
        headers.put("reports", new String[]{"Reports & Analytics", "Category breakdown, quiz performance charts, and recent activity logs"});
        headers.put("admin", new String[]{"Admin Panel (Java Swing)", "Manage plant records, botanical categories, marker IDs, and statistics"});
        headers.put("settings", new String[]{"Settings", "Configure learner profile, webcam selection, AR sensitivity, and 3D defaults"});

        if (OpenCVLoader.isLoaded()) {
            openCvStatusBadge.setText("OpenCV Ready");
            openCvStatusBadge.getStyleClass().setAll("status-pill");
        } else {
            openCvStatusBadge.setText("OpenCV Fallback");
            openCvStatusBadge.getStyleClass().setAll("warning-pill");
        }

        boolean dbOk = context.getDatabaseManager().verifyConnection();
        dbStatusBadge.setText(dbOk ? "SQLite Connected" : "DB Error");
        dbStatusBadge.getStyleClass().setAll(dbOk ? "status-pill" : "warning-pill");

        switchView("dashboard", null);
    }

    public void switchView(String key, Plant selectedPlant) {
        if (currentKey != null && !currentKey.equals(key)) {
            Object prevCtrl = controllerCache.get(currentKey);
            if (prevCtrl instanceof ViewLifecycle lifecycle) {
                lifecycle.onViewDeactivated();
            }
        }

        Node view = viewCache.get(key);
        if (view == null) {
            String fxmlPath = resolveFxml(key);
            try {
                FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                        getClass().getResource(fxmlPath), "Missing FXML: " + fxmlPath));
                view = loader.load();
                viewCache.put(key, view);
                controllerCache.put(key, loader.getController());
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load FXML view: " + fxmlPath, e);
            }
        }

        contentHost.getChildren().setAll(view);
        FadeTransition ft = new FadeTransition(Duration.millis(180), view);
        ft.setFromValue(0.35);
        ft.setToValue(1.0);
        ft.play();

        String[] titlePair = headers.getOrDefault(key, new String[]{"BotaniX AR", ""});
        pageTitleLabel.setText(titlePair[0]);
        pageSubtitleLabel.setText(titlePair[1]);

        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            entry.getValue().getStyleClass().remove("nav-button-active");
            if (entry.getKey().equals(key)) {
                entry.getValue().getStyleClass().add("nav-button-active");
            }
        }

        currentKey = key;
        Object ctrl = controllerCache.get(key);
        if (ctrl instanceof ViewLifecycle lifecycle) {
            lifecycle.onViewActivated(selectedPlant);
        }
    }

    private String resolveFxml(String key) {
        return switch (key) {
            case "dashboard" -> "/fxml/dashboard-home.fxml";
            case "ar" -> "/fxml/ar-explorer.fxml";
            case "flower-ar" -> "/fxml/ar-flower-studio.fxml";
            case "library" -> "/fxml/plant-library.fxml";
            case "anatomy" -> "/fxml/plant-anatomy.fxml";
            case "learning" -> "/fxml/learning-centre.fxml";
            case "quiz" -> "/fxml/quiz-view.fxml";
            case "reports" -> "/fxml/reports-view.fxml";
            case "admin" -> "/fxml/admin-panel.fxml";
            case "settings" -> "/fxml/settings-view.fxml";
            default -> "/fxml/dashboard-home.fxml";
        };
    }

    @FXML private void handleNavDashboard() { switchView("dashboard", null); }
    @FXML private void handleNavArExplorer() { switchView("ar", null); }
    @FXML private void handleNavFlowerAr() { switchView("flower-ar", null); }
    @FXML private void handleNavPlantLibrary() { switchView("library", null); }
    @FXML private void handleNavPlantAnatomy() { switchView("anatomy", null); }
    @FXML private void handleNavLearningCentre() { switchView("learning", null); }
    @FXML private void handleNavQuiz() { switchView("quiz", null); }
    @FXML private void handleNavReports() { switchView("reports", null); }
    @FXML private void handleNavAdmin() { switchView("admin", null); }
    @FXML private void handleNavSettings() { switchView("settings", null); }

    @FXML
    private void handleExit() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Exit BotaniX AR? Active webcam feeds will be safely released.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Exit");
        confirm.setHeaderText("Close BotaniX AR");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                controllerCache.values().forEach(ctrl -> {
                    if (ctrl instanceof ViewLifecycle lifecycle) {
                        lifecycle.onViewDeactivated();
                    }
                });
                AppContext.getInstance().shutdown();
                Platform.exit();
                System.exit(0);
            }
        });
    }
}
