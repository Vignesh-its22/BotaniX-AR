package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.models.ActivityRecord;
import com.botanix.models.Plant;
import com.botanix.reports.ReportSummary;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

/**
 * Dashboard home view showing live SQLite statistics, quick access buttons, and recent activity.
 */
public class DashboardHomeController implements ViewLifecycle {

    @FXML private Label welcomeLabel;
    @FXML private Label totalPlantsLabel;
    @FXML private Label totalCategoriesLabel;
    @FXML private Label totalModelsLabel;
    @FXML private Label completedActivitiesLabel;
    @FXML private ListView<String> recentActivitiesList;

    @FXML
    public void initialize() {
        AppContext.getInstance().getPlantService().addChangeListener(() -> Platform.runLater(this::refreshStats));
        refreshStats();
    }

    @Override
    public void onViewActivated(Plant selectedPlant) {
        refreshStats();
    }

    private void refreshStats() {
        AppContext ctx = AppContext.getInstance();
        String learner = ctx.getSettingsService().getSettings().getLearnerName();
        welcomeLabel.setText("Welcome back, " + learner + " — BotaniX AR");

        ReportSummary summary = ctx.getReportService().buildSummary();
        totalPlantsLabel.setText(String.valueOf(summary.getTotalPlants()));
        totalCategoriesLabel.setText(String.valueOf(summary.getTotalCategories()));
        totalModelsLabel.setText(String.valueOf(summary.getTotalModels()));
        completedActivitiesLabel.setText(String.valueOf(summary.getCompletedLearningActivitiesTotal()));

        recentActivitiesList.getItems().clear();
        for (ActivityRecord rec : summary.getRecentActivities()) {
            recentActivitiesList.getItems().add("[" + rec.getActivityType() + "] " + rec.getDescription() + " (" + rec.getTimestamp() + ")");
        }
    }

    @FXML private void openArExplorer() { AppContext.getInstance().navigateTo("ar"); }
    @FXML private void openLibrary() { AppContext.getInstance().navigateTo("library"); }
    @FXML private void openAnatomy() { AppContext.getInstance().navigateTo("anatomy"); }
    @FXML private void openLearning() { AppContext.getInstance().navigateTo("learning"); }
    @FXML private void openQuiz() { AppContext.getInstance().navigateTo("quiz"); }
    @FXML private void openReports() { AppContext.getInstance().navigateTo("reports"); }
}
