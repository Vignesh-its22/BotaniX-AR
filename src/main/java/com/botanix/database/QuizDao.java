package com.botanix.database;

import com.botanix.models.QuizOption;
import com.botanix.models.QuizQuestion;
import com.botanix.models.QuizResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC Data Access Object for quiz_questions, quiz_options, and quiz_results.
 */
public class QuizDao {

    private final DatabaseManager databaseManager;

    public QuizDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<QuizQuestion> findQuestions(String categoryFilter, int limit) {
        Map<Integer, QuizQuestion> map = new LinkedHashMap<>();
        boolean hasFilter = categoryFilter != null && !categoryFilter.isBlank() && !"All Topics".equalsIgnoreCase(categoryFilter);

        StringBuilder qSql = new StringBuilder(
                "SELECT id, question_text, category, difficulty, explanation FROM quiz_questions ");
        if (hasFilter) {
            qSql.append("WHERE category = ? ");
        }
        qSql.append("ORDER BY id ASC ");
        if (limit > 0) {
            qSql.append("LIMIT ? ");
        }

        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(qSql.toString())) {
            int idx = 1;
            if (hasFilter) {
                ps.setString(idx++, categoryFilter);
            }
            if (limit > 0) {
                ps.setInt(idx, limit);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    QuizQuestion q = new QuizQuestion(
                            rs.getInt("id"),
                            rs.getString("question_text"),
                            rs.getString("category"),
                            rs.getString("difficulty"),
                            rs.getString("explanation")
                    );
                    map.put(q.getId(), q);
                }
            }

            if (map.isEmpty()) {
                return new ArrayList<>();
            }

            String optSql = "SELECT id, question_id, option_index, option_text, is_correct " +
                            "FROM quiz_options ORDER BY question_id ASC, option_index ASC";
            try (PreparedStatement optPs = conn.prepareStatement(optSql);
                 ResultSet ors = optPs.executeQuery()) {
                while (ors.next()) {
                    int qId = ors.getInt("question_id");
                    QuizQuestion parent = map.get(qId);
                    if (parent != null) {
                        parent.getOptions().add(new QuizOption(
                                ors.getInt("id"),
                                qId,
                                ors.getInt("option_index"),
                                ors.getString("option_text"),
                                ors.getInt("is_correct") == 1
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load quiz questions", e);
        }
        return new ArrayList<>(map.values());
    }

    public List<String> findDistinctCategories() {
        List<String> categories = new ArrayList<>();
        String sql = "SELECT DISTINCT category FROM quiz_questions ORDER BY category ASC";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(rs.getString("category"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load quiz categories", e);
        }
        return categories;
    }

    public int countQuestions() {
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM quiz_questions");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to count quiz questions", e);
        }
    }

    public QuizResult saveResult(QuizResult result) {
        String sql = "INSERT INTO quiz_results (student_name, topic_filter, total_questions, correct_answers, score_percentage) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, result.getStudentName());
            ps.setString(2, result.getTopicFilter());
            ps.setInt(3, result.getTotalQuestions());
            ps.setInt(4, result.getCorrectAnswers());
            ps.setDouble(5, result.getScorePercentage());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    result.setId(keys.getInt(1));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to save quiz result", e);
        }
    }

    public List<QuizResult> findAllResults() {
        List<QuizResult> list = new ArrayList<>();
        String sql = "SELECT id, student_name, topic_filter, total_questions, correct_answers, score_percentage, taken_at " +
                     "FROM quiz_results ORDER BY id DESC";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new QuizResult(
                        rs.getInt("id"),
                        rs.getString("student_name"),
                        rs.getString("topic_filter"),
                        rs.getInt("total_questions"),
                        rs.getInt("correct_answers"),
                        rs.getDouble("score_percentage"),
                        rs.getString("taken_at")
                ));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load quiz results", e);
        }
        return list;
    }
}
