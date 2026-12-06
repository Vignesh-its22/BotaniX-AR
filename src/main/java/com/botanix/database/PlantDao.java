package com.botanix.database;

import com.botanix.models.Plant;
import com.botanix.utils.ValidationUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC Data Access Object for plants with search, category filtering, and duplicate marker validation.
 */
public class PlantDao {

    private final DatabaseManager databaseManager;

    private static final String BASE_SELECT =
            "SELECT p.id, p.common_name, p.scientific_name, p.category_id, c.name AS category_name, " +
            "p.description, p.habitat, p.uses, p.image_path, p.marker_code, p.model_reference, p.created_at " +
            "FROM plants p JOIN plant_categories c ON p.category_id = c.id ";

    public PlantDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public List<Plant> findAll() {
        List<Plant> list = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY p.id ASC";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to query all plants", e);
        }
        return list;
    }

    public Optional<Plant> findById(int id) {
        String sql = BASE_SELECT + "WHERE p.id = ?";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to find plant id=" + id, e);
        }
        return Optional.empty();
    }

    public Optional<Plant> findByMarkerCode(String markerCode) {
        if (markerCode == null || markerCode.isBlank()) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE UPPER(p.marker_code) = UPPER(?)";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, markerCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to find plant by marker code=" + markerCode, e);
        }
        return Optional.empty();
    }

    public List<Plant> search(String keyword, Integer categoryId) {
        List<Plant> results = new ArrayList<>();
        StringBuilder sql = new StringBuilder(BASE_SELECT + "WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim().toLowerCase() + "%";
            sql.append("AND (LOWER(p.common_name) LIKE ? OR LOWER(p.scientific_name) LIKE ? " +
                       "OR LOWER(p.description) LIKE ? OR LOWER(p.marker_code) LIKE ? OR LOWER(p.uses) LIKE ?) ");
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }

        if (categoryId != null && categoryId > 0) {
            sql.append("AND p.category_id = ? ");
            params.add(categoryId);
        }

        sql.append("ORDER BY p.common_name ASC");

        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof Integer) {
                    ps.setInt(i + 1, (Integer) param);
                } else {
                    ps.setString(i + 1, (String) param);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to search plants", e);
        }
        return results;
    }

    public boolean existsMarkerCode(String markerCode, Integer excludePlantId) {
        String sql = excludePlantId == null
                ? "SELECT COUNT(*) FROM plants WHERE UPPER(marker_code) = UPPER(?)"
                : "SELECT COUNT(*) FROM plants WHERE UPPER(marker_code) = UPPER(?) AND id <> ?";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, markerCode.trim());
            if (excludePlantId != null) {
                ps.setInt(2, excludePlantId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to check marker uniqueness", e);
        }
    }

    public Plant insert(Plant plant) {
        validatePlant(plant, null);
        String sql = "INSERT INTO plants (common_name, scientific_name, category_id, description, habitat, uses, image_path, marker_code, model_reference) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, plant.getCommonName());
            ps.setString(2, plant.getScientificName());
            ps.setInt(3, plant.getCategoryId());
            ps.setString(4, plant.getDescription());
            ps.setString(5, plant.getHabitat());
            ps.setString(6, plant.getUses());
            ps.setString(7, plant.getImagePath());
            ps.setString(8, plant.getMarkerCode());
            ps.setString(9, plant.getModelReference());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    plant.setId(keys.getInt(1));
                }
            }
            return findById(plant.getId()).orElse(plant);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to insert plant: " + plant.getCommonName(), e);
        }
    }

    public boolean update(Plant plant) {
        if (plant.getId() <= 0) {
            throw new IllegalArgumentException("Valid plant ID is required for update.");
        }
        validatePlant(plant, plant.getId());
        String sql = "UPDATE plants SET common_name = ?, scientific_name = ?, category_id = ?, " +
                     "description = ?, habitat = ?, uses = ?, image_path = ?, marker_code = ?, model_reference = ? " +
                     "WHERE id = ?";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, plant.getCommonName());
            ps.setString(2, plant.getScientificName());
            ps.setInt(3, plant.getCategoryId());
            ps.setString(4, plant.getDescription());
            ps.setString(5, plant.getHabitat());
            ps.setString(6, plant.getUses());
            ps.setString(7, plant.getImagePath());
            ps.setString(8, plant.getMarkerCode());
            ps.setString(9, plant.getModelReference());
            ps.setInt(10, plant.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update plant id=" + plant.getId(), e);
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM plants WHERE id = ?";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to delete plant id=" + id, e);
        }
    }

    public int countAll() {
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM plants");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to count plants", e);
        }
    }

    public int countDistinctModels() {
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(DISTINCT model_reference) FROM plants");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to count 3D models", e);
        }
    }

    public Map<String, Integer> countByCategory() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        String sql = "SELECT c.name, COUNT(p.id) AS total " +
                     "FROM plant_categories c LEFT JOIN plants p ON p.category_id = c.id " +
                     "GROUP BY c.id, c.name ORDER BY c.name ASC";
        try (Connection conn = databaseManager.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString("name"), rs.getInt("total"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to compute plant category counts", e);
        }
        return counts;
    }

    private void validatePlant(Plant plant, Integer excludeId) {
        plant.setCommonName(ValidationUtils.requireNonBlank(plant.getCommonName(), "Common Name"));
        plant.setScientificName(ValidationUtils.requireNonBlank(plant.getScientificName(), "Scientific Name"));
        if (plant.getCategoryId() <= 0) {
            throw new IllegalArgumentException("Valid plant category must be selected.");
        }
        plant.setDescription(ValidationUtils.requireNonBlank(plant.getDescription(), "Description"));
        plant.setHabitat(ValidationUtils.safeTrim(plant.getHabitat(), "Tropical and temperate regions"));
        plant.setUses(ValidationUtils.safeTrim(plant.getUses(), "Educational and ecological study"));
        plant.setImagePath(ValidationUtils.safeTrim(plant.getImagePath(), "/images/sunflower.png"));
        plant.setMarkerCode(ValidationUtils.normalizeMarkerCode(plant.getMarkerCode()));
        plant.setModelReference(ValidationUtils.safeTrim(plant.getModelReference(), "MODEL_GENERIC_PLANT"));

        if (existsMarkerCode(plant.getMarkerCode(), excludeId)) {
            throw new IllegalArgumentException("Duplicate marker code '" + plant.getMarkerCode() + "' is already assigned to another plant.");
        }
    }

    private Plant mapRow(ResultSet rs) throws SQLException {
        return new Plant(
                rs.getInt("id"),
                rs.getString("common_name"),
                rs.getString("scientific_name"),
                rs.getInt("category_id"),
                rs.getString("category_name"),
                rs.getString("description"),
                rs.getString("habitat"),
                rs.getString("uses"),
                rs.getString("image_path"),
                rs.getString("marker_code"),
                rs.getString("model_reference"),
                rs.getString("created_at")
        );
    }
}
