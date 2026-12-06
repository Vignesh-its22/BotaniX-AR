package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.javafx.BotanicalIllustrationCanvas;
import com.botanix.javafx.InteractivePlant3DView;
import com.botanix.models.LearningModule;
import com.botanix.models.Plant;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.layout.StackPane;

import java.util.List;

/**
 * Controller for Module 7: Interactive Learning Centre with structured lessons,
 * objectives, 3D model view, botanical diagrams, and progress tracking.
 */
public class LearningCentreController implements ViewLifecycle {

    @FXML private ProgressBar courseProgressBar;
    @FXML private Label progressLabel;
    @FXML private ListView<LearningModule> lessonsListView;

    @FXML private Label lessonTitleLabel;
    @FXML private Label lessonSummaryLabel;
    @FXML private Label lessonStatusPill;
    @FXML private TextArea objectivesArea;
    @FXML private TextArea lessonBodyArea;
    @FXML private TextArea keyPointsArea;
    @FXML private StackPane lesson3DHost;
    @FXML private StackPane lessonDiagramHost;

    @FXML private Button btnPrevious;
    @FXML private Button btnRepeat;
    @FXML private Button btnNext;
    @FXML private Button btnMarkComplete;

    private List<LearningModule> modules;
    private int currentIndex = 0;
    private InteractivePlant3DView viewport3D;
    private BotanicalIllustrationCanvas diagramCanvas;
    private String loadedModelRef = "";

    @FXML
    public void initialize() {
        viewport3D = new InteractivePlant3DView();
        viewport3D.setAutoRotate(true);
        viewport3D.setShowLabels(true);
        lesson3DHost.getChildren().add(viewport3D);

        diagramCanvas = new BotanicalIllustrationCanvas(360, 180);
        lessonDiagramHost.getChildren().add(diagramCanvas);

        lessonsListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(LearningModule item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String prefix = item.isCompleted() ? "✔ " : "○ ";
                    setText(prefix + item.getTitle());
                }
            }
        });

        lessonsListView.getSelectionModel().selectedIndexProperty().addListener((obs, o, idx) -> {
            if (idx != null && modules != null && idx.intValue() >= 0 && idx.intValue() < modules.size()) {
                currentIndex = idx.intValue();
                displayCurrentLesson();
            }
        });

        loadModules();
    }

    @Override
    public void onViewActivated(Plant selectedPlant) {
        loadModules();
    }

    private void loadModules() {
        modules = AppContext.getInstance().getLearningService().getAllModules();
        lessonsListView.getItems().setAll(modules);
        updateProgressHeader();
        if (!modules.isEmpty()) {
            currentIndex = Math.max(0, Math.min(currentIndex, modules.size() - 1));
            lessonsListView.getSelectionModel().select(currentIndex);
            displayCurrentLesson();
        }
    }

    private void updateProgressHeader() {
        long done = modules.stream().filter(LearningModule::isCompleted).count();
        int total = modules.size();
        courseProgressBar.setProgress(total > 0 ? (double) done / total : 0.0);
        progressLabel.setText(done + " of " + total + " lessons completed");
    }

    private void displayCurrentLesson() {
        if (modules == null || modules.isEmpty()) {
            return;
        }
        LearningModule m = modules.get(currentIndex);
        lessonTitleLabel.setText(m.getTitle());
        lessonSummaryLabel.setText(m.getSummary());
        objectivesArea.setText(m.getObjectives());
        lessonBodyArea.setText(m.getContentBody());
        keyPointsArea.setText(m.getKeyPoints());

        if (m.isCompleted()) {
            lessonStatusPill.setText("COMPLETED");
            lessonStatusPill.getStyleClass().setAll("status-pill");
            btnMarkComplete.setText("✔ Completed (Undo)");
        } else {
            lessonStatusPill.setText("IN PROGRESS");
            lessonStatusPill.getStyleClass().setAll("warning-pill");
            btnMarkComplete.setText("✔ Mark Lesson Completed");
        }

        if (!m.getRelatedModelRef().equals(loadedModelRef)) {
            loadedModelRef = m.getRelatedModelRef();
            viewport3D.loadPlantModel(loadedModelRef);
        }
        viewport3D.highlightPart(m.getRelatedPartType());
        diagramCanvas.renderPart(m.getRelatedPartType());

        btnPrevious.setDisable(currentIndex <= 0);
        btnNext.setDisable(currentIndex >= modules.size() - 1);
    }

    @FXML
    private void handlePrevious() {
        if (currentIndex > 0) {
            currentIndex--;
            lessonsListView.getSelectionModel().select(currentIndex);
        }
    }

    @FXML
    private void handleNext() {
        if (currentIndex + 1 < modules.size()) {
            currentIndex++;
            lessonsListView.getSelectionModel().select(currentIndex);
        }
    }

    @FXML
    private void handleRepeat() {
        viewport3D.resetCamera();
        loadedModelRef = "";
        displayCurrentLesson();
    }

    @FXML
    private void handleMarkComplete() {
        if (modules == null || modules.isEmpty()) {
            return;
        }
        LearningModule m = modules.get(currentIndex);
        boolean nextState = !m.isCompleted();
        AppContext.getInstance().getLearningService().markModuleCompleted(m, nextState);
        lessonsListView.refresh();
        updateProgressHeader();
        displayCurrentLesson();
    }
}
