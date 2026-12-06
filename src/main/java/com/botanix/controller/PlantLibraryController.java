package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.models.Plant;
import com.botanix.models.PlantCategory;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controller for Module 5: Searchable & Filterable Plant Library.
 */
public class PlantLibraryController implements ViewLifecycle {

    @FXML private TextField searchField;
    @FXML private ComboBox<PlantCategory> categoryFilterCombo;
    @FXML private Label resultCountLabel;
    @FXML private FlowPane plantCardsPane;

    @FXML private ImageView detailImageView;
    @FXML private Label detailCommonName;
    @FXML private Label detailScientificName;
    @FXML private Label detailCategoryPill;
    @FXML private Label detailMarkerPill;
    @FXML private Label detailModelRef;
    @FXML private TextArea detailInfoArea;

    private Plant selectedPlant;
    private final Map<String, Image> imageCache = new ConcurrentHashMap<>();

    @FXML
    public void initialize() {
        searchField.textProperty().addListener((obs, o, n) -> loadPlants());
        categoryFilterCombo.valueProperty().addListener((obs, o, n) -> loadPlants());
        AppContext.getInstance().getPlantService().addChangeListener(() -> Platform.runLater(this::refreshAll));
        refreshAll();
    }

    @Override
    public void onViewActivated(Plant targetPlant) {
        refreshAll();
        if (targetPlant != null) {
            showPlantDetails(targetPlant);
        }
    }

    private void refreshAll() {
        List<PlantCategory> cats = AppContext.getInstance().getPlantService().getAllCategories();
        PlantCategory allOption = new PlantCategory(0, "All Categories", "", "leaf");
        categoryFilterCombo.getItems().setAll(allOption);
        categoryFilterCombo.getItems().addAll(cats);
        if (categoryFilterCombo.getSelectionModel().isEmpty()) {
            categoryFilterCombo.getSelectionModel().select(0);
        }
        loadPlants();
    }

    private void loadPlants() {
        String keyword = searchField.getText();
        PlantCategory cat = categoryFilterCombo.getSelectionModel().getSelectedItem();
        Integer catId = (cat != null && cat.getId() > 0) ? cat.getId() : null;

        List<Plant> plants = AppContext.getInstance().getPlantService().searchPlants(keyword, catId);
        resultCountLabel.setText(plants.size() + (plants.size() == 1 ? " plant" : " plants"));
        plantCardsPane.getChildren().clear();

        for (Plant plant : plants) {
            plantCardsPane.getChildren().add(buildPlantCard(plant));
        }

        if (!plants.isEmpty()) {
            if (selectedPlant == null || plants.stream().noneMatch(p -> p.getId() == selectedPlant.getId())) {
                showPlantDetails(plants.get(0));
            }
        } else {
            selectedPlant = null;
            detailCommonName.setText("No matching plants");
            detailScientificName.setText("");
            detailInfoArea.setText("Try clearing filters or adding a new plant in the Admin Panel.");
        }
    }

    private VBox buildPlantCard(Plant plant) {
        VBox card = new VBox(6);
        card.setPrefWidth(220);
        card.setPadding(new Insets(12));
        card.getStyleClass().add("card");
        card.setStyle(card.getStyle() + "; -fx-cursor: hand;");

        ImageView thumb = new ImageView(loadPlantImage(plant.getImagePath()));
        thumb.setFitWidth(194);
        thumb.setFitHeight(112);
        thumb.setPreserveRatio(true);

        Label name = new Label(plant.getCommonName());
        name.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1B5E20;");

        Label sci = new Label(plant.getScientificName());
        sci.setStyle("-fx-font-style: italic; -fx-font-size: 12px; -fx-text-fill: #546E5A;");

        Label meta = new Label(plant.getCategoryName() + " • " + plant.getMarkerCode());
        meta.setStyle("-fx-font-size: 11px; -fx-text-fill: #2E7D32; -fx-font-weight: bold;");

        card.getChildren().addAll(thumb, name, sci, meta);
        card.setOnMouseClicked(e -> showPlantDetails(plant));
        return card;
    }

    private void showPlantDetails(Plant plant) {
        this.selectedPlant = plant;
        detailImageView.setImage(loadPlantImage(plant.getImagePath()));
        detailCommonName.setText(plant.getCommonName() + " (ID #" + plant.getId() + ")");
        detailScientificName.setText(plant.getScientificName());
        detailCategoryPill.setText(plant.getCategoryName());
        detailMarkerPill.setText("Marker: " + plant.getMarkerCode());
        detailModelRef.setText("3D Model Reference: " + plant.getModelReference());
        detailInfoArea.setText(
                "Botanical Description:\n" + plant.getDescription() + "\n\n" +
                "Natural Habitat:\n" + plant.getHabitat() + "\n\n" +
                "Key Uses:\n" + plant.getUses()
        );
    }

    private Image loadPlantImage(String path) {
        String candidate = (path == null || path.isBlank()) ? "/images/sunflower.png" : path;
        return imageCache.computeIfAbsent(candidate, key -> {
            try (InputStream in = getClass().getResourceAsStream(key)) {
                if (in != null) {
                    return new Image(in);
                }
            } catch (Exception ignored) {
            }
            try (InputStream fallback = getClass().getResourceAsStream("/images/sunflower.png")) {
                if (fallback != null) {
                    return new Image(fallback);
                }
            } catch (Exception ignored) {
            }
            return null;
        });
    }

    @FXML
    private void handleClearFilters() {
        searchField.clear();
        categoryFilterCombo.getSelectionModel().select(0);
    }

    @FXML
    private void handleOpen3DModel() {
        if (selectedPlant != null) {
            AppContext.getInstance().navigateTo("ar", selectedPlant);
        }
    }

    @FXML
    private void handleOpenAnatomy() {
        if (selectedPlant != null) {
            AppContext.getInstance().navigateTo("anatomy", selectedPlant);
        }
    }
}
