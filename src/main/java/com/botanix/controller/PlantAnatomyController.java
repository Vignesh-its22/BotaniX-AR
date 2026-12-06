package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.javafx.BotanicalIllustrationCanvas;
import com.botanix.javafx.InteractivePlant3DView;
import com.botanix.models.PartType;
import com.botanix.models.Plant;
import com.botanix.models.PlantPart;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.StackPane;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Controller for Module 4: Plant Anatomy Explorer.
 */
public class PlantAnatomyController implements ViewLifecycle {

    @FXML private ComboBox<Plant> plantCombo;
    @FXML private Button btnComplete;
    @FXML private Button btnRoot;
    @FXML private Button btnStem;
    @FXML private Button btnLeaf;
    @FXML private Button btnFlower;
    @FXML private Button btnFruit;
    @FXML private Button btnSeed;

    @FXML private StackPane anatomy3DHost;
    @FXML private StackPane diagramHost;
    @FXML private Label partTitleLabel;
    @FXML private Label partFunctionLabel;
    @FXML private TextArea partDescriptionArea;

    private InteractivePlant3DView viewport3D;
    private BotanicalIllustrationCanvas illustrationCanvas;
    private final Map<PartType, Button> partButtons = new EnumMap<>(PartType.class);

    @FXML
    public void initialize() {
        partButtons.put(PartType.ROOT, btnRoot);
        partButtons.put(PartType.STEM, btnStem);
        partButtons.put(PartType.LEAF, btnLeaf);
        partButtons.put(PartType.FLOWER, btnFlower);
        partButtons.put(PartType.FRUIT, btnFruit);
        partButtons.put(PartType.SEED, btnSeed);

        viewport3D = new InteractivePlant3DView();
        viewport3D.setAutoRotate(false);
        viewport3D.setOnPartSelected(this::selectPart);
        anatomy3DHost.getChildren().add(viewport3D);

        illustrationCanvas = new BotanicalIllustrationCanvas(410, 195);
        diagramHost.getChildren().add(illustrationCanvas);

        plantCombo.valueProperty().addListener((obs, o, newPlant) -> {
            if (newPlant != null) {
                viewport3D.loadPlantModel(newPlant.getModelReference());
                handleReset();
            }
        });

        AppContext.getInstance().getPlantService().addChangeListener(() -> Platform.runLater(this::reloadPlants));
        reloadPlants();
        handleReset();
    }

    @Override
    public void onViewActivated(Plant selectedPlant) {
        reloadPlants();
        if (selectedPlant != null) {
            plantCombo.getItems().stream()
                    .filter(p -> p.getId() == selectedPlant.getId())
                    .findFirst()
                    .ifPresent(p -> plantCombo.getSelectionModel().select(p));
        }
    }

    private void reloadPlants() {
        List<Plant> plants = AppContext.getInstance().getPlantService().getAllPlants();
        Plant current = plantCombo.getSelectionModel().getSelectedItem();
        plantCombo.getItems().setAll(plants);
        if (current != null) {
            plantCombo.getItems().stream()
                    .filter(p -> p.getId() == current.getId())
                    .findFirst()
                    .ifPresent(p -> plantCombo.getSelectionModel().select(p));
        } else if (!plants.isEmpty()) {
            plantCombo.getSelectionModel().select(0);
        }
    }

    private void selectPart(PartType type) {
        btnComplete.getStyleClass().remove("part-btn-active");
        for (Map.Entry<PartType, Button> entry : partButtons.entrySet()) {
            entry.getValue().getStyleClass().remove("part-btn-active");
            if (entry.getKey() == type) {
                entry.getValue().getStyleClass().add("part-btn-active");
            }
        }

        viewport3D.highlightPart(type);
        illustrationCanvas.renderPart(type);

        Plant active = plantCombo.getSelectionModel().getSelectedItem();
        Optional<PlantPart> partOpt = AppContext.getInstance().getPlantService()
                .getPartDetails(type, active != null ? active.getId() : null);

        if (partOpt.isPresent()) {
            PlantPart part = partOpt.get();
            partTitleLabel.setText(part.getTitle() + (active != null ? " — " + active.getCommonName() : ""));
            partFunctionLabel.setText("Biological Function: " + part.getFunctionSummary());
            partDescriptionArea.setText(part.getDetailedDescription());
        } else {
            partTitleLabel.setText(type.getDisplayName());
            partFunctionLabel.setText("Biological Function: " + type.getShortRole());
            partDescriptionArea.setText("Inspect the highlighted 3D structure on the left.");
        }
        AppContext.getInstance().getPlantService().recordAnatomyExploration(type, active);
    }

    @FXML private void selectRoot() { selectPart(PartType.ROOT); }
    @FXML private void selectStem() { selectPart(PartType.STEM); }
    @FXML private void selectLeaf() { selectPart(PartType.LEAF); }
    @FXML private void selectFlower() { selectPart(PartType.FLOWER); }
    @FXML private void selectFruit() { selectPart(PartType.FRUIT); }
    @FXML private void selectSeed() { selectPart(PartType.SEED); }

    @FXML
    private void handleReset() {
        partButtons.values().forEach(b -> b.getStyleClass().remove("part-btn-active"));
        if (!btnComplete.getStyleClass().contains("part-btn-active")) {
            btnComplete.getStyleClass().add("part-btn-active");
        }
        viewport3D.resetCamera();
        illustrationCanvas.renderPart(null);

        Plant active = plantCombo.getSelectionModel().getSelectedItem();
        if (active != null) {
            partTitleLabel.setText("Complete Plant: " + active.getCommonName() + " (" + active.getScientificName() + ")");
            partFunctionLabel.setText("Category: " + active.getCategoryName() + " • Click any plant part button or click directly on the 3D model.");
            partDescriptionArea.setText(active.getDescription() + "\n\nHabitat: " + active.getHabitat() + "\nUses: " + active.getUses());
        } else {
            partTitleLabel.setText("Complete Plant Overview");
            partFunctionLabel.setText("Choose Root, Stem, Leaf, Flower, Fruit, or Seed above—or click directly on the 3D plant.");
            partDescriptionArea.setText("BotaniX AR highlights the chosen organ in 3D, renders a labeled botanical diagram, and explains its biological function.");
        }
    }
}
