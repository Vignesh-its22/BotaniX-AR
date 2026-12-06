package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.models.AppSettings;
import com.botanix.models.Plant;
import com.botanix.utils.OpenCVLoader;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;

import java.awt.Desktop;
import java.io.File;

/**
 * Controller for application preferences and environment diagnostics.
 */
public class SettingsController implements ViewLifecycle {

    @FXML private TextField learnerNameField;
    @FXML private Spinner<Integer> cameraIndexSpinner;
    @FXML private Slider thresholdSlider;
    @FXML private Label thresholdValueLabel;
    @FXML private CheckBox autoRotateCheck;
    @FXML private CheckBox showLabelsCheck;
    @FXML private Label dbPathLabel;
    @FXML private Label openCvInfoLabel;

    @FXML
    public void initialize() {
        cameraIndexSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 5, 0));
        thresholdSlider.valueProperty().addListener((obs, o, n) ->
                thresholdValueLabel.setText(Math.round(n.doubleValue() * 100.0) + "%"));
        loadFromService();
    }

    @Override
    public void onViewActivated(Plant selectedPlant) {
        loadFromService();
    }

    private void loadFromService() {
        AppContext ctx = AppContext.getInstance();
        AppSettings s = ctx.getSettingsService().getSettings();
        learnerNameField.setText(s.getLearnerName());
        cameraIndexSpinner.getValueFactory().setValue(s.getPreferredCameraIndex());
        thresholdSlider.setValue(s.getArDetectionThreshold());
        thresholdValueLabel.setText(Math.round(s.getArDetectionThreshold() * 100.0) + "%");
        autoRotateCheck.setSelected(s.isAutoRotate3d());
        showLabelsCheck.setSelected(s.isShow3dLabels());
        dbPathLabel.setText(ctx.getDatabaseManager().getDatabasePath().toAbsolutePath().toString());
        openCvInfoLabel.setText(OpenCVLoader.getStatusMessage());
    }

    @FXML
    private void handleSaveSettings() {
        AppContext ctx = AppContext.getInstance();
        AppSettings s = ctx.getSettingsService().getSettings();
        String name = learnerNameField.getText();
        s.setLearnerName((name == null || name.isBlank()) ? "Botany Student" : name.trim());
        s.setPreferredCameraIndex(cameraIndexSpinner.getValue());
        s.setArDetectionThreshold(Math.round(thresholdSlider.getValue() * 100.0) / 100.0);
        s.setAutoRotate3d(autoRotateCheck.isSelected());
        s.setShow3dLabels(showLabelsCheck.isSelected());

        ctx.getSettingsService().save(s);
        ctx.getMarkerDetector().setConfidenceThreshold(s.getArDetectionThreshold());

        new Alert(Alert.AlertType.INFORMATION, "Settings saved to " +
                ctx.getDatabaseManager().getDatabasePath().getParent()).showAndWait();
    }

    @FXML
    private void handleOpenMarkersFolder() {
        try {
            File markersDir = new File("resources/markers");
            if (!markersDir.exists()) {
                markersDir = new File("src/main/resources/markers");
            }
            if (markersDir.exists() && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(markersDir);
            } else {
                new Alert(Alert.AlertType.INFORMATION,
                        "Printable markers are located at:\n" + markersDir.getAbsolutePath()).showAndWait();
            }
        } catch (Exception e) {
            new Alert(Alert.AlertType.WARNING, "Unable to open folder automatically: " + e.getMessage()).showAndWait();
        }
    }
}
