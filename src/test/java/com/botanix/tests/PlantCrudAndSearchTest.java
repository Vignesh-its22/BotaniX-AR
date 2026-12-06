package com.botanix.tests;

import com.botanix.database.ActivityDao;
import com.botanix.database.CategoryDao;
import com.botanix.database.DatabaseInitializer;
import com.botanix.database.DatabaseManager;
import com.botanix.database.PlantDao;
import com.botanix.database.PlantPartDao;
import com.botanix.models.Plant;
import com.botanix.models.PlantCategory;
import com.botanix.services.PlantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies Plant insertion, retrieval, updating, deletion, duplicate marker rejection, and search.
 */
class PlantCrudAndSearchTest {

    @TempDir
    Path tempDir;

    private PlantService plantService;

    @BeforeEach
    void setUp() {
        DatabaseManager db = new DatabaseManager(tempDir.resolve("test-crud.db"));
        new DatabaseInitializer(db).initialize();
        plantService = new PlantService(new PlantDao(db), new CategoryDao(db), new PlantPartDao(db), new ActivityDao(db));
    }

    @Test
    void insertsRetrievesUpdatesDeletesAndSearchesPlant() {
        List<PlantCategory> categories = plantService.getAllCategories();
        assertFalse(categories.isEmpty());
        int categoryId = categories.get(0).getId();

        Plant aloe = new Plant();
        aloe.setCommonName("Aloe Vera");
        aloe.setScientificName("Aloe barbadensis miller");
        aloe.setCategoryId(categoryId);
        aloe.setDescription("Succulent medicinal plant storing water-rich gel in thick fleshy leaves.");
        aloe.setHabitat("Arid and semi-arid tropical zones");
        aloe.setUses("Skin soothing gel, herbal beverages");
        aloe.setImagePath("/images/tulsi.png");
        aloe.setMarkerCode("MK-ALO-07");
        aloe.setModelReference("MODEL_GENERIC_PLANT");

        Plant created = plantService.createPlant(aloe);
        assertTrue(created.getId() > 0);
        assertEquals("MK-ALO-07", created.getMarkerCode());

        // Retrieval by ID and marker
        Optional<Plant> fetched = plantService.getPlantById(created.getId());
        assertTrue(fetched.isPresent());
        assertEquals("Aloe Vera", fetched.get().getCommonName());
        assertTrue(plantService.findByMarkerCode("mk-alo-07").isPresent());

        // Duplicate marker ID check
        Plant duplicate = new Plant();
        duplicate.setCommonName("Fake Aloe");
        duplicate.setScientificName("Aloe fake");
        duplicate.setCategoryId(categoryId);
        duplicate.setDescription("Duplicate marker test");
        duplicate.setMarkerCode("MK-ALO-07");
        assertThrows(IllegalArgumentException.class, () -> plantService.createPlant(duplicate));

        // Search by keyword
        List<Plant> searchHits = plantService.searchPlants("barbadensis", null);
        assertEquals(1, searchHits.size());
        assertEquals("Aloe Vera", searchHits.get(0).getCommonName());

        // Update
        created.setHabitat("Sunny sandy soils");
        assertTrue(plantService.updatePlant(created));
        assertEquals("Sunny sandy soils", plantService.getPlantById(created.getId()).orElseThrow().getHabitat());

        // Delete
        assertTrue(plantService.deletePlant(created.getId(), created.getCommonName()));
        assertTrue(plantService.getPlantById(created.getId()).isEmpty());
    }
}
