package com.botanix.database;

import com.botanix.models.PlantCategory;
import com.botanix.utils.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for plant_categories.
 */
public class CategoryDao {

    private final DatabaseManager databaseManager;

    public CategoryDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<PlantCategory> findAll() {
        List<PlantCategory> list = new ArrayList<>();
        String sql = "SELECT id, name, description, icon_name FROM plant_categories ORDER BY name ASC";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to load plant categories", e);
        }
        return list;
    }

    public Optional<PlantCategory> findById(int id) {
        String sql = "SELECT id, name, description, icon_name FROM plant_categories WHERE id = ?";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to find category id=" + id, e);
        }
        return Optional.empty();
    }

    public PlantCategory insert(PlantCategory category) {
        String name = ValidationUtils.requireNonBlank(category.getName(), "Category Name");
        String desc = ValidationUtils.safeTrim(category.getDescription(), "Botanical category");
        String icon = ValidationUtils.safeTrim(category.getIconName(), "leaf");

        String sql = "INSERT INTO plant_categories (name, description, icon_name) VALUES (?, ?, ?)";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, desc);
            ps.setString(3, icon);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    category.setId(keys.getInt(1));
                }
            }
            category.setName(name);
            category.setDescription(desc);
            category.setIconName(icon);
            return category;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique")) {
                throw new IllegalArgumentException("Category already exists: " + name, e);
            }
            throw new IllegalStateException("Failed to insert category", e);
        }
    }

    public boolean update(PlantCategory category) {
        String name = ValidationUtils.requireNonBlank(category.getName(), "Category Name");
        String desc = ValidationUtils.safeTrim(category.getDescription(), "Botanical category");
        String icon = ValidationUtils.safeTrim(category.getIconName(), "leaf");

        String sql = "UPDATE plant_categories SET name = ?, description = ?, icon_name = ? WHERE id = ?";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, desc);
            ps.setString(3, icon);
            ps.setInt(4, category.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update category id=" + category.getId(), e);
        }
    }

    public boolean delete(int categoryId) {
        String countSql = "SELECT COUNT(*) FROM plants WHERE category_id = ?";
        String deleteSql = "DELETE FROM plant_categories WHERE id = ?";
        try (Connection conn = databaseManager.openConnection()) {
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                countPs.setInt(1, categoryId);
                try (ResultSet rs = countPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalStateException("Cannot delete category because plants are assigned to it.");
                    }
                }
            }
            try (PreparedStatement delPs = conn.prepareStatement(deleteSql)) {
                delPs.setInt(1, categoryId);
                return delPs.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to delete category id=" + categoryId, e);
        }
    }

    private PlantCategory mapRow(ResultSet rs) throws SQLException {
        return new PlantCategory(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getString("icon_name")
        );
    }
}
