package com.botanix.reports;

import com.botanix.models.ActivityRecord;
import com.botanix.models.QuizResult;

import java.util.List;
import java.util.Map;

/**
 * Aggregated analytics snapshot displayed on the Dashboard and Reports modules.
 */
public class ReportSummary {
    private final int totalPlants;
    private final int totalCategories;
    private final int totalModels;
    private final int completedLearningModules;
    private final int totalLearningModules;
    private final int completedQuizzes;
    private final double averageQuizScore;
    private final Map<String, Integer> plantsByCategory;
    private final List<QuizResult> quizHistory;
    private final List<ActivityRecord> recentActivities;

    public ReportSummary(int totalPlants, int totalCategories, int totalModels,
                         int completedLearningModules, int totalLearningModules,
                         int completedQuizzes, double averageQuizScore,
                         Map<String, Integer> plantsByCategory,
                         List<QuizResult> quizHistory,
                         List<ActivityRecord> recentActivities) {
        this.totalPlants = totalPlants;
        this.totalCategories = totalCategories;
        this.totalModels = totalModels;
        this.completedLearningModules = completedLearningModules;
        this.totalLearningModules = totalLearningModules;
        this.completedQuizzes = completedQuizzes;
        this.averageQuizScore = averageQuizScore;
        this.plantsByCategory = plantsByCategory;
        this.quizHistory = quizHistory;
        this.recentActivities = recentActivities;
    }

    public int getTotalPlants() { return totalPlants; }
    public int getTotalCategories() { return totalCategories; }
    public int getTotalModels() { return totalModels; }
    public int getCompletedLearningModules() { return completedLearningModules; }
    public int getTotalLearningModules() { return totalLearningModules; }
    public int getCompletedQuizzes() { return completedQuizzes; }
    public double getAverageQuizScore() { return averageQuizScore; }
    public Map<String, Integer> getPlantsByCategory() { return plantsByCategory; }
    public List<QuizResult> getQuizHistory() { return quizHistory; }
    public List<ActivityRecord> getRecentActivities() { return recentActivities; }

    public int getCompletedLearningActivitiesTotal() {
        return completedLearningModules + completedQuizzes;
    }

    public double getLearningProgressPercent() {
        if (totalLearningModules <= 0) {
            return 0.0;
        }
        return Math.round((completedLearningModules * 1000.0) / totalLearningModules) / 10.0;
    }
}
