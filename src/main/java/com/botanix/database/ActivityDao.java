package com.botanix.database;

import com.botanix.models.ActivityRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for activity_history.
 */
public class ActivityDao {

    private final DatabaseManager databaseManager;

    public ActivityDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public void record(String activityType, String description, String relatedEntity) {
        String sql = "INSERT INTO activity_history (activity_type, description, related_entity) VALUES (?, ?, ?)";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, activityType);
            ps.setString(2, description);
            ps.setString(3, relatedEntity);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to insert activity record", e);
        }
    }

    public List<ActivityRecord> findRecent(int limit) {
        List<ActivityRecord> list = new ArrayList<>();
        String sql = "SELECT id, activity_type, description, related_entity, timestamp " +
                     "FROM activity_history ORDER BY id DESC LIMIT ?";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ActivityRecord(
                            rs.getInt("id"),
                            rs.getString("activity_type"),
                            rs.getString("description"),
                            rs.getString("related_entity"),
                            rs.getString("timestamp")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load recent activities", e);
        }
        return list;
    }

    public int countAll() {
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM activity_history");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to count activity records", e);
        }
    }
}
