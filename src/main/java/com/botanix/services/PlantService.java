package com.botanix.services;

import com.botanix.database.ActivityDao;
import com.botanix.database.CategoryDao;
import com.botanix.database.PlantDao;
import com.botanix.database.PlantPartDao;
import com.botanix.models.PartType;
import com.botanix.models.Plant;
import com.botanix.models.PlantCategory;
import com.botanix.models.PlantPart;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Coordinates plant CRUD, search, marker mapping, anatomy lookup, and live UI change notifications.
 */
public class PlantService {

    private final PlantDao plantDao;
    private final CategoryDao categoryDao;
    private final PlantPartDao plantPartDao;
    private final ActivityDao activityDao;
    private final List<Runnable> changeListeners = new CopyOnWriteArrayList<>();

    public PlantService(PlantDao plantDao, CategoryDao categoryDao, PlantPartDao plantPartDao, ActivityDao activityDao) {
        this.plantDao = plantDao;
        this.categoryDao = categoryDao;
        this.plantPartDao = plantPartDao;
        this.activityDao = activityDao;
    }

    public void addChangeListener(Runnable listener) {
        if (listener != null) {
            changeListeners.add(listener);
        }
    }

    private void notifyListeners() {
        for (Runnable listener : changeListeners) {
            listener.run();
        }
    }

    public List<Plant> getAllPlants() {
        return plantDao.findAll();
    }

    public Optional<Plant> getPlantById(int id) {
        return plantDao.findById(id);
    }

    public Optional<Plant> findByMarkerCode(String markerCode) {
        return plantDao.findByMarkerCode(markerCode);
    }

    public List<Plant> searchPlants(String keyword, Integer categoryId) {
        return plantDao.search(keyword, categoryId);
    }

    public Plant createPlant(Plant plant) {
        Plant saved = plantDao.insert(plant);
        activityDao.record("ADMIN_CREATE", "Added plant: " + saved.getCommonName() + " [" + saved.getMarkerCode() + "]", saved.getCommonName());
        notifyListeners();
        return saved;
    }

    public boolean updatePlant(Plant plant) {
        boolean updated = plantDao.update(plant);
        if (updated) {
            activityDao.record("ADMIN_UPDATE", "Updated plant record: " + plant.getCommonName(), plant.getCommonName());
            notifyListeners();
        }
        return updated;
    }

    public boolean deletePlant(int plantId, String plantName) {
        boolean deleted = plantDao.delete(plantId);
        if (deleted) {
            activityDao.record("ADMIN_DELETE", "Deleted plant record: " + plantName, plantName);
            notifyListeners();
        }
        return deleted;
    }

    public List<PlantCategory> getAllCategories() {
        return categoryDao.findAll();
    }

    public PlantCategory createCategory(PlantCategory category) {
        PlantCategory saved = categoryDao.insert(category);
        activityDao.record("ADMIN_CATEGORY", "Added category: " + saved.getName(), saved.getName());
        notifyListeners();
        return saved;
    }

    public boolean updateCategory(PlantCategory category) {
        boolean updated = categoryDao.update(category);
        if (updated) {
            activityDao.record("ADMIN_CATEGORY", "Updated category: " + category.getName(), category.getName());
            notifyListeners();
        }
        return updated;
    }

    public boolean deleteCategory(int categoryId, String categoryName) {
        boolean deleted = categoryDao.delete(categoryId);
        if (deleted) {
            activityDao.record("ADMIN_CATEGORY", "Deleted category: " + categoryName, categoryName);
            notifyListeners();
        }
        return deleted;
    }

    public Optional<PlantPart> getPartDetails(PartType partType, Integer plantId) {
        return plantPartDao.findByType(partType, plantId);
    }

    public List<PlantPart> getGeneralParts() {
        return plantPartDao.findGeneralParts();
    }

    public void recordMarkerDetection(Plant plant) {
        if (plant != null) {
            activityDao.record("AR_SCAN", "Identified AR marker " + plant.getMarkerCode() + " -> " + plant.getCommonName(), plant.getCommonName());
        }
    }

    public void recordAnatomyExploration(PartType partType, Plant plant) {
        String target = plant != null ? plant.getCommonName() : "General Plant";
        activityDao.record("ANATOMY", "Inspected " + partType.getDisplayName() + " structure (" + target + ")", target);
    }
}
