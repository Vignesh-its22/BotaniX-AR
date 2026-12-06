package com.botanix.app;

import com.botanix.camera.CameraManager;
import com.botanix.camera.CameraService;
import com.botanix.database.ActivityDao;
import com.botanix.database.CategoryDao;
import com.botanix.database.DatabaseInitializer;
import com.botanix.database.DatabaseManager;
import com.botanix.database.LearningModuleDao;
import com.botanix.database.PlantDao;
import com.botanix.database.PlantPartDao;
import com.botanix.database.QuizDao;
import com.botanix.models.Plant;
import com.botanix.services.FlowerCatalogService;
import com.botanix.services.LearningService;
import com.botanix.services.PlantService;
import com.botanix.services.QuizService;
import com.botanix.services.ReportService;
import com.botanix.services.SettingsService;
import com.botanix.vision.MarkerDetector;

import java.util.function.BiConsumer;

/**
 * Central dependency container and cross-module navigation coordinator for BotaniX AR.
 */
public class AppContext {

    private static AppContext instance;

    private final DatabaseManager databaseManager;
    private final PlantService plantService;
    private final LearningService learningService;
    private final QuizService quizService;
    private final ReportService reportService;
    private final SettingsService settingsService;
    private final FlowerCatalogService flowerCatalogService;
    private final MarkerDetector markerDetector;
    private final CameraManager cameraManager;

    private BiConsumer<String, Plant> navigationHandler;

    private AppContext() {
        this.databaseManager = new DatabaseManager();
        new DatabaseInitializer(databaseManager).initialize();

        CategoryDao categoryDao = new CategoryDao(databaseManager);
        PlantDao plantDao = new PlantDao(databaseManager);
        PlantPartDao plantPartDao = new PlantPartDao(databaseManager);
        LearningModuleDao learningModuleDao = new LearningModuleDao(databaseManager);
        QuizDao quizDao = new QuizDao(databaseManager);
        ActivityDao activityDao = new ActivityDao(databaseManager);

        this.plantService = new PlantService(plantDao, categoryDao, plantPartDao, activityDao);
        this.learningService = new LearningService(learningModuleDao, activityDao);
        this.quizService = new QuizService(quizDao, activityDao);
        this.reportService = new ReportService(plantDao, categoryDao, learningModuleDao, quizDao, activityDao);
        this.settingsService = new SettingsService();
        this.flowerCatalogService = new FlowerCatalogService();

        this.markerDetector = new MarkerDetector(plantService);
        this.markerDetector.setConfidenceThreshold(settingsService.getSettings().getArDetectionThreshold());
        this.cameraManager = new CameraManager(markerDetector);
    }

    public static synchronized AppContext getInstance() {
        if (instance == null) {
            instance = new AppContext();
        }
        return instance;
    }

    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public PlantService getPlantService() { return plantService; }
    public LearningService getLearningService() { return learningService; }
    public QuizService getQuizService() { return quizService; }
    public ReportService getReportService() { return reportService; }
    public SettingsService getSettingsService() { return settingsService; }
    public FlowerCatalogService getFlowerCatalogService() { return flowerCatalogService; }
    public MarkerDetector getMarkerDetector() { return markerDetector; }
    public CameraManager getCameraManager() { return cameraManager; }
    public CameraService getCameraService() { return cameraManager; }

    public void setNavigationHandler(BiConsumer<String, Plant> navigationHandler) {
        this.navigationHandler = navigationHandler;
    }

    public void navigateTo(String viewKey) {
        navigateTo(viewKey, null);
    }

    public void navigateTo(String viewKey, Plant selectedPlant) {
        if (navigationHandler != null) {
            navigationHandler.accept(viewKey, selectedPlant);
        }
    }

    public void shutdown() {
        cameraManager.stopCamera();
    }
}
