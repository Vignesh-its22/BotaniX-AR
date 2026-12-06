package com.botanix.database;

import com.botanix.models.LearningModule;
import com.botanix.models.PartType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for learning_modules.
 */
public class LearningModuleDao {

    private final DatabaseManager databaseManager;

    public LearningModuleDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<LearningModule> findAllOrdered() {
        List<LearningModule> list = new ArrayList<>();
        String sql = "SELECT id, order_index, title, topic_key, summary, objectives, content_body, key_points, " +
                     "related_part_type, related_model_ref, completed FROM learning_modules ORDER BY order_index ASC";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load learning modules", e);
        }
        return list;
    }

    public boolean setCompleted(int moduleId, boolean completed) {
        String sql = "UPDATE learning_modules SET completed = ? WHERE id = ?";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, completed ? 1 : 0);
            ps.setInt(2, moduleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update learning module completion", e);
        }
    }

    public int countCompleted() {
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM learning_modules WHERE completed = 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to count completed modules", e);
        }
    }

    public int countTotal() {
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM learning_modules");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to count learning modules", e);
        }
    }

    private LearningModule mapRow(ResultSet rs) throws SQLException {
        String objectives = rs.getString("objectives");
        if (objectives == null || objectives.isBlank()) {
            objectives = rs.getString("summary");
        }
        return new LearningModule(
                rs.getInt("id"),
                rs.getInt("order_index"),
                rs.getString("title"),
                rs.getString("topic_key"),
                rs.getString("summary"),
                objectives,
                rs.getString("content_body"),
                rs.getString("key_points"),
                PartType.fromString(rs.getString("related_part_type")),
                rs.getString("related_model_ref"),
                rs.getInt("completed") == 1
        );
    }
}
