package com.botanix.services;

import com.botanix.database.ActivityDao;
import com.botanix.database.QuizDao;
import com.botanix.models.QuizQuestion;
import com.botanix.models.QuizResult;
import com.botanix.quiz.QuizSession;

import java.util.List;

/**
 * Provides quiz question loading, automated answer evaluation, score calculation, and SQLite persistence.
 */
public class QuizService {

    private final QuizDao quizDao;
    private final ActivityDao activityDao;

    public QuizService(QuizDao quizDao, ActivityDao activityDao) {
        this.quizDao = quizDao;
        this.activityDao = activityDao;
    }

    public List<String> getQuizCategories() {
        return quizDao.findDistinctCategories();
    }

    public int getTotalQuestionCount() {
        return quizDao.countQuestions();
    }

    public QuizSession startSession(String topicFilter, int questionLimit) {
        List<QuizQuestion> loaded = quizDao.findQuestions(topicFilter, questionLimit);
        return new QuizSession(loaded, (topicFilter == null || topicFilter.isBlank()) ? "All Topics" : topicFilter);
    }

    public QuizResult submitSession(String studentName, QuizSession session) {
        String name = (studentName == null || studentName.isBlank()) ? "Botany Student" : studentName.trim();
        int total = session.getTotalQuestions();
        int correct = session.calculateCorrectCount();
        double percentage = session.calculateScorePercentage();

        QuizResult result = new QuizResult(0, name, session.getTopicFilter(), total, correct, percentage, null);
        QuizResult saved = quizDao.saveResult(result);
        activityDao.record("QUIZ",
                String.format("Completed quiz (%s): %d/%d (%.1f%%)", session.getTopicFilter(), correct, total, percentage),
                session.getTopicFilter());
        return saved;
    }

    public List<QuizResult> getPerformanceHistory() {
        return quizDao.findAllResults();
    }
}
