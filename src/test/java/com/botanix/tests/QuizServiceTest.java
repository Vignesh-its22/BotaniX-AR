package com.botanix.tests;

import com.botanix.database.ActivityDao;
import com.botanix.database.DatabaseInitializer;
import com.botanix.database.DatabaseManager;
import com.botanix.database.QuizDao;
import com.botanix.models.QuizOption;
import com.botanix.models.QuizQuestion;
import com.botanix.models.QuizResult;
import com.botanix.quiz.QuizSession;
import com.botanix.services.QuizService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies quiz session evaluation, score percentage calculation, and SQLite result storage.
 */
class QuizServiceTest {

    @TempDir
    Path tempDir;

    private QuizService quizService;

    @BeforeEach
    void setUp() {
        DatabaseManager db = new DatabaseManager(tempDir.resolve("test-quiz.db"));
        new DatabaseInitializer(db).initialize();
        quizService = new QuizService(new QuizDao(db), new ActivityDao(db));
    }

    @Test
    void calculatesScoreAccuratelyAndPersistsQuizResult() {
        assertTrue(quizService.getTotalQuestionCount() >= 30);

        QuizSession session = quizService.startSession("All Topics", 10);
        assertEquals(10, session.getTotalQuestions());

        List<QuizQuestion> qs = session.getQuestions();
        // Answer first 7 correctly, last 3 incorrectly -> expect 70.0%
        for (int i = 0; i < qs.size(); i++) {
            QuizQuestion q = qs.get(i);
            QuizOption right = q.getCorrectOption();
            assertNotNull(right);
            if (i < 7) {
                session.recordAnswer(q.getId(), right.getOptionIndex());
            } else {
                int wrongIdx = (right.getOptionIndex() % 4) + 1;
                session.recordAnswer(q.getId(), wrongIdx);
            }
        }

        assertEquals(7, session.calculateCorrectCount());
        assertEquals(70.0, session.calculateScorePercentage(), 0.01);

        QuizResult saved = quizService.submitSession("Test Student", session);
        assertTrue(saved.getId() > 0);
        assertEquals(7, saved.getCorrectAnswers());
        assertEquals(70.0, saved.getScorePercentage(), 0.01);

        List<QuizResult> history = quizService.getPerformanceHistory();
        assertEquals(1, history.size());
        assertEquals("Test Student", history.get(0).getStudentName());
    }
}
