package com.botanix.database;

import com.botanix.models.PartType;
import com.botanix.models.PlantPart;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for plant_parts anatomy data.
 */
public class PlantPartDao {

    private final DatabaseManager databaseManager;

    public PlantPartDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<PlantPart> findGeneralParts() {
        List<PlantPart> list = new ArrayList<>();
        String sql = "SELECT id, plant_id, part_type, title, function_summary, detailed_description, illustration_path " +
                     "FROM plant_parts WHERE plant_id IS NULL ORDER BY id ASC";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to query plant parts", e);
        }
        return list;
    }

    public Optional<PlantPart> findByType(PartType partType, Integer plantId) {
        if (plantId != null) {
            String plantSql = "SELECT id, plant_id, part_type, title, function_summary, detailed_description, illustration_path " +
                              "FROM plant_parts WHERE part_type = ? AND plant_id = ?";
            try (Connection conn = databaseManager.openConnection();
                 PreparedStatement ps = conn.prepareStatement(plantSql)) {
                ps.setString(1, partType.name());
                ps.setInt(2, plantId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
            } catch (SQLException e) {
                throw new IllegalStateException("Failed to query plant-specific part", e);
            }
        }

        String generalSql = "SELECT id, plant_id, part_type, title, function_summary, detailed_description, illustration_path " +
                            "FROM plant_parts WHERE part_type = ? AND plant_id IS NULL LIMIT 1";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(generalSql)) {
            ps.setString(1, partType.name());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to query general plant part", e);
        }
        return Optional.empty();
    }

    private PlantPart mapRow(ResultSet rs) throws SQLException {
        int rawPlantId = rs.getInt("plant_id");
        Integer plantId = rs.wasNull() ? null : rawPlantId;
        return new PlantPart(
                rs.getInt("id"),
                plantId,
                PartType.fromString(rs.getString("part_type")),
                rs.getString("title"),
                rs.getString("function_summary"),
                rs.getString("detailed_description"),
                rs.getString("illustration_path")
        );
    }
}
