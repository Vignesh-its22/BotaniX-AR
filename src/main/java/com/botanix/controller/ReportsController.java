package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.models.ActivityRecord;
import com.botanix.models.Plant;
import com.botanix.models.QuizResult;
import com.botanix.reports.ReportSummary;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

/**
 * Controller for Module 9: Reports and Analytics using JavaFX Charts & SQLite summaries.
 */
public class ReportsController implements ViewLifecycle {

    @FXML private Label repPlantsLabel;
    @FXML private Label repQuizzesLabel;
    @FXML private Label repAvgScoreLabel;
    @FXML private Label repProgressLabel;

    @FXML private PieChart categoryPieChart;
    @FXML private BarChart<String, Number> quizScoreBarChart;

    @FXML private TableView<ActivityRecord> activityTable;
    @FXML private TableColumn<ActivityRecord, String> colType;
    @FXML private TableColumn<ActivityRecord, String> colEntity;
    @FXML private TableColumn<ActivityRecord, String> colDescription;
    @FXML private TableColumn<ActivityRecord, String> colTimestamp;

    @FXML
    public void initialize() {
        colType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getActivityType()));
        colEntity.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRelatedEntity()));
        colDescription.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));
        colTimestamp.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimestamp()));

        AppContext.getInstance().getPlantService().addChangeListener(() -> Platform.runLater(this::refreshReport));
        refreshReport();
    }

    @Override
    public void onViewActivated(Plant selectedPlant) {
        refreshReport();
    }

    @FXML
    private void handleRefresh() {
        refreshReport();
    }

    private void refreshReport() {
        ReportSummary summary = AppContext.getInstance().getReportService().buildSummary();

        repPlantsLabel.setText(String.valueOf(summary.getTotalPlants()));
        repQuizzesLabel.setText(String.valueOf(summary.getCompletedQuizzes()));
        repAvgScoreLabel.setText(String.format("%.1f%%", summary.getAverageQuizScore()));
        repProgressLabel.setText(String.format("%.0f%% (%d/%d)",
                summary.getLearningProgressPercent(),
                summary.getCompletedLearningModules(),
                summary.getTotalLearningModules()));

        categoryPieChart.getData().clear();
        for (Map.Entry<String, Integer> entry : summary.getPlantsByCategory().entrySet()) {
            categoryPieChart.getData().add(new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue()));
        }

        quizScoreBarChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        List<QuizResult> history = summary.getQuizHistory();
        int start = Math.max(0, history.size() - 8);
        for (int i = history.size() - 1; i >= start; i--) {
            QuizResult r = history.get(i);
            series.getData().add(new XYChart.Data<>("#" + r.getId() + " " + shorten(r.getTopicFilter()), r.getScorePercentage()));
        }
        quizScoreBarChart.getData().add(series);

        activityTable.getItems().setAll(summary.getRecentActivities());
    }

    private String shorten(String text) {
        if (text == null) {
            return "";
        }
        return text.length() <= 12 ? text : text.substring(0, 10) + "..";
    }

    @FXML
    private void handleExportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export BotaniX AR Report");
        chooser.setInitialFileName("botanix-ar-report.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = chooser.showSaveDialog(repPlantsLabel.getScene().getWindow());
        if (file == null) {
            return;
        }
        ReportSummary summary = AppContext.getInstance().getReportService().buildSummary();
        StringBuilder sb = new StringBuilder();
        sb.append("BotaniX AR Analytics Report\n");
        sb.append("Total Plants,").append(summary.getTotalPlants()).append("\n");
        sb.append("Total Categories,").append(summary.getTotalCategories()).append("\n");
        sb.append("Completed Learning Modules,").append(summary.getCompletedLearningModules()).append("/")
                .append(summary.getTotalLearningModules()).append("\n");
        sb.append("Completed Quizzes,").append(summary.getCompletedQuizzes()).append("\n");
        sb.append("Average Quiz Score,").append(summary.getAverageQuizScore()).append("%\n\n");
        sb.append("Category,Plant Count\n");
        summary.getPlantsByCategory().forEach((k, v) -> sb.append("\"").append(k).append("\",").append(v).append("\n"));
        sb.append("\nActivity Type,Entity,Description,Timestamp\n");
        for (ActivityRecord rec : summary.getRecentActivities()) {
            sb.append("\"").append(rec.getActivityType()).append("\",\"")
              .append(rec.getRelatedEntity()).append("\",\"")
              .append(rec.getDescription().replace("\"", "'")).append("\",\"")
              .append(rec.getTimestamp()).append("\"\n");
        }
        try {
            Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
            new Alert(Alert.AlertType.INFORMATION, "Report exported successfully to:\n" + file.getAbsolutePath()).showAndWait();
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Failed to export report: " + e.getMessage()).showAndWait();
        }
    }
}
