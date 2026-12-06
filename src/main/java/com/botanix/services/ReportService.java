package com.botanix.services;

import com.botanix.database.ActivityDao;
import com.botanix.database.CategoryDao;
import com.botanix.database.LearningModuleDao;
import com.botanix.database.PlantDao;
import com.botanix.database.QuizDao;
import com.botanix.models.ActivityRecord;
import com.botanix.models.QuizResult;
import com.botanix.reports.ReportSummary;

import java.util.List;
import java.util.Map;

/**
 * Computes dashboard metrics, category breakdowns, learning progress, and quiz statistics from SQLite.
 */
public class ReportService {

    private final PlantDao plantDao;
    private final CategoryDao categoryDao;
    private final LearningModuleDao learningModuleDao;
    private final QuizDao quizDao;
    private final ActivityDao activityDao;

    public ReportService(PlantDao plantDao, CategoryDao categoryDao, LearningModuleDao learningModuleDao,
                         QuizDao quizDao, ActivityDao activityDao) {
        this.plantDao = plantDao;
        this.categoryDao = categoryDao;
        this.learningModuleDao = learningModuleDao;
        this.quizDao = quizDao;
        this.activityDao = activityDao;
    }

    public ReportSummary buildSummary() {
        int totalPlants = plantDao.countAll();
        int totalCategories = categoryDao.findAll().size();
        int totalModels = plantDao.countDistinctModels();
        int completedLessons = learningModuleDao.countCompleted();
        int totalLessons = learningModuleDao.countTotal();
        List<QuizResult> quizHistory = quizDao.findAllResults();
        int completedQuizzes = quizHistory.size();
        double avgScore = quizHistory.stream()
                .mapToDouble(QuizResult::getScorePercentage)
                .average()
                .orElse(0.0);
        avgScore = Math.round(avgScore * 10.0) / 10.0;

        Map<String, Integer> byCategory = plantDao.countByCategory();
        List<ActivityRecord> recent = activityDao.findRecent(15);

        return new ReportSummary(
                totalPlants, totalCategories, totalModels,
                completedLessons, totalLessons,
                completedQuizzes, avgScore,
                byCategory, quizHistory, recent
        );
    }

    public List<ActivityRecord> getRecentActivities(int limit) {
        return activityDao.findRecent(limit);
    }
}
