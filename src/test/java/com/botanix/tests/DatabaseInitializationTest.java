package com.botanix.tests;

import com.botanix.database.DatabaseInitializer;
import com.botanix.database.DatabaseManager;
import com.botanix.database.LearningModuleDao;
import com.botanix.database.PlantDao;
import com.botanix.database.PlantPartDao;
import com.botanix.database.QuizDao;
import com.botanix.models.QuizQuestion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies automatic SQLite schema creation (8 tables) and idempotent initial data seeding.
 */
class DatabaseInitializationTest {

    @TempDir
    Path tempDir;

    @Test
    void initializesAllEightTablesAndSeedsDataIdempotently() throws Exception {
        Path dbPath = tempDir.resolve("test-init.db");
        DatabaseManager db = new DatabaseManager(dbPath);
        DatabaseInitializer initializer = new DatabaseInitializer(db);

        initializer.initialize();
        initializer.initialize(); // Verify idempotent re-run does not duplicate rows

        Set<String> tables = new HashSet<>();
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT name FROM sqlite_master WHERE type='table'");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                tables.add(rs.getString("name"));
            }
        }

        assertTrue(tables.contains("plants"));
        assertTrue(tables.contains("plant_categories"));
        assertTrue(tables.contains("plant_parts"));
        assertTrue(tables.contains("learning_modules"));
        assertTrue(tables.contains("quiz_questions"));
        assertTrue(tables.contains("quiz_options"));
        assertTrue(tables.contains("quiz_results"));
        assertTrue(tables.contains("activity_history"));

        PlantDao plantDao = new PlantDao(db);
        assertEquals(6, plantDao.countAll(), "Should seed exactly 6 initial plants");

        PlantPartDao partDao = new PlantPartDao(db);
        assertEquals(6, partDao.findGeneralParts().size(), "Should seed 6 canonical plant parts");

        LearningModuleDao learningDao = new LearningModuleDao(db);
        assertEquals(6, learningDao.countTotal(), "Should seed 6 structured learning lessons");
        assertTrue(learningDao.findAllOrdered().stream()
                .allMatch(m -> m.getObjectives() != null && !m.getObjectives().isBlank()),
                "Every learning module must include learning objectives");

        QuizDao quizDao = new QuizDao(db);
        List<QuizQuestion> questions = quizDao.findQuestions("All Topics", 100);
        assertTrue(questions.size() >= 30, "Should seed at least 30 quiz questions");
        for (QuizQuestion q : questions) {
            assertEquals(4, q.getOptions().size(), "Each question must have 4 options");
            assertNotNull(q.getCorrectOption(), "Each question must have a correct option");
        }
    }
}
