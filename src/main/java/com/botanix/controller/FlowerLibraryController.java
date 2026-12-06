package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.javafx.Flower3DFactory;
import com.botanix.models.FlowerModel;
import javafx.animation.AnimationTimer;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SnapshotParameters;
import javafx.scene.SubScene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.transform.Rotate;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Controller for the modular Flower Library panel displaying 10 distinct 3D flowers
 * with generated 3D thumbnails, live 3D selection preview, Select, and Add to Camera buttons.
 */
public class FlowerLibraryController {

    @FXML private TextField searchField;
    @FXML private StackPane preview3DHost;
    @FXML private Label selectedFlowerNameLabel;
    @FXML private Label selectedFlowerInfoLabel;
    @FXML private VBox flowerCardsContainer;

    private final Map<String, Image> thumbnailCache = new HashMap<>();
    private final Map<String, HBox> cardMap = new HashMap<>();

    private Group previewModelRoot;
    private final Rotate previewRotateY = new Rotate(18, Rotate.Y_AXIS);
    private AnimationTimer previewSpinTimer;

    private FlowerModel selectedFlower;
    private Consumer<FlowerModel> onSelectFlower;
    private Consumer<FlowerModel> onAddToCamera;

    @FXML
    public void initialize() {
        setupMini3DPreview();
        populateCards("");

        if (searchField != null) {
            searchField.textProperty().addListener((obs, o, query) -> populateCards(query));
        }

        List<FlowerModel> all = AppContext.getInstance().getFlowerCatalogService().getAllFlowers();
        if (!all.isEmpty()) {
            selectFlower(all.get(0));
        }
    }

    public void setOnSelectFlower(Consumer<FlowerModel> onSelectFlower) {
        this.onSelectFlower = onSelectFlower;
    }

    public void setOnAddToCamera(Consumer<FlowerModel> onAddToCamera) {
        this.onAddToCamera = onAddToCamera;
    }

    public FlowerModel getSelectedFlower() {
        return selectedFlower;
    }

    public void selectFlower(FlowerModel flower) {
        if (flower == null) {
            return;
        }
        this.selectedFlower = flower;
        selectedFlowerNameLabel.setText(flower.getName() + " (" + flower.getScientificName() + ")");
        String markerNote = flower.getLinkedMarkerCode() != null
                ? "Linked Marker: " + flower.getLinkedMarkerCode() + " • " + flower.getDescription()
                : flower.getDescription();
        selectedFlowerInfoLabel.setText(markerNote);

        load3DPreviewModel(flower);

        for (Map.Entry<String, HBox> entry : cardMap.entrySet()) {
            boolean active = entry.getKey().equals(flower.getId());
            entry.getValue().setStyle(active
                    ? "-fx-background-color: #E8F5E9; -fx-background-radius: 10; -fx-border-color: #2E7D32; -fx-border-width: 1.6; -fx-border-radius: 10; -fx-padding: 8;"
                    : "-fx-background-color: #FFFFFF; -fx-background-radius: 10; -fx-border-color: #DCE8DE; -fx-border-width: 1; -fx-border-radius: 10; -fx-padding: 8;");
        }

        if (onSelectFlower != null) {
            onSelectFlower.accept(flower);
        }
    }

    public void dispose() {
        if (previewSpinTimer != null) {
            previewSpinTimer.stop();
        }
        if (previewModelRoot != null) {
            previewModelRoot.getChildren().forEach(Flower3DFactory::disposeFlowerNode);
            previewModelRoot.getChildren().clear();
        }
    }

    private void populateCards(String query) {
        flowerCardsContainer.getChildren().clear();
        cardMap.clear();
        String norm = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);

        List<FlowerModel> flowers = AppContext.getInstance().getFlowerCatalogService().getAllFlowers();
        for (FlowerModel flower : flowers) {
            if (!norm.isEmpty()
                    && !flower.getName().toLowerCase(Locale.ROOT).contains(norm)
                    && !flower.getScientificName().toLowerCase(Locale.ROOT).contains(norm)) {
                continue;
            }
            HBox card = buildFlowerCard(flower);
            cardMap.put(flower.getId(), card);
            flowerCardsContainer.getChildren().add(card);
        }
        if (selectedFlower != null && cardMap.containsKey(selectedFlower.getId())) {
            cardMap.get(selectedFlower.getId()).setStyle(
                    "-fx-background-color: #E8F5E9; -fx-background-radius: 10; -fx-border-color: #2E7D32; -fx-border-width: 1.6; -fx-border-radius: 10; -fx-padding: 8;");
        }
    }

    private HBox buildFlowerCard(FlowerModel flower) {
        ImageView thumbView = new ImageView(getOrCreateThumbnail(flower));
        thumbView.setFitWidth(62);
        thumbView.setFitHeight(62);
        thumbView.setPreserveRatio(true);

        StackPane thumbBox = new StackPane(thumbView);
        thumbBox.setPrefSize(66, 66);
        thumbBox.setMinSize(66, 66);
        thumbBox.setMaxSize(66, 66);
        thumbBox.setStyle("-fx-background-color: #E8F5E9; -fx-background-radius: 8; -fx-border-color: #C8E6C9; -fx-border-radius: 8;");

        Label nameLbl = new Label(flower.getName());
        nameLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-text-fill: #1B5E20;");

        Label sciLbl = new Label(flower.getScientificName());
        sciLbl.setStyle("-fx-font-style: italic; -fx-font-size: 11px; -fx-text-fill: #546E5A;");

        Button selectBtn = new Button("Select");
        selectBtn.getStyleClass().add("secondary-btn");
        selectBtn.setStyle("-fx-padding: 4 10 4 10; -fx-font-size: 11.5px;");
        selectBtn.setOnAction(e -> selectFlower(flower));

        Button addBtn = new Button("+ Add to Camera");
        addBtn.getStyleClass().add("primary-btn");
        addBtn.setStyle("-fx-padding: 4 10 4 10; -fx-font-size: 11.5px;");
        addBtn.setOnAction(e -> {
            selectFlower(flower);
            if (onAddToCamera != null) {
                onAddToCamera.accept(flower);
            }
        });

        HBox actions = new HBox(6, selectBtn, addBtn);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox details = new VBox(3, nameLbl, sciLbl, actions);
        HBox.setHgrow(details, Priority.ALWAYS);

        HBox card = new HBox(10, thumbBox, details);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: #FFFFFF; -fx-background-radius: 10; -fx-border-color: #DCE8DE; -fx-border-width: 1; -fx-border-radius: 10; -fx-padding: 8;");
        card.setOnMouseClicked(e -> selectFlower(flower));
        return card;
    }

    private void setupMini3DPreview() {
        preview3DHost.setStyle("-fx-background-color: #E8F5E9; -fx-background-radius: 10; -fx-border-color: #A5D6A7; -fx-border-radius: 10;");
        if (!Platform.isSupported(ConditionalFeature.SCENE3D)) {
            Label fallback = new Label("3D Preview Ready");
            preview3DHost.getChildren().setAll(fallback);
            return;
        }

        previewModelRoot = new Group();
        previewModelRoot.getTransforms().add(previewRotateY);

        AmbientLight ambient = new AmbientLight(Color.rgb(102, 108, 102));
        PointLight key = new PointLight(Color.rgb(224, 224, 215));
        key.setTranslateX(500);
        key.setTranslateY(-500);
        key.setTranslateZ(-650);

        Group world = new Group(previewModelRoot, ambient, key);
        PerspectiveCamera cam = new PerspectiveCamera(true);
        cam.setFieldOfView(35);
        cam.setNearClip(5);
        cam.setFarClip(2000);
        cam.setTranslateY(-30);
        cam.setTranslateZ(-295);

        SubScene sub = new SubScene(world, 290, 128, true, SceneAntialiasing.BALANCED);
        sub.setFill(Color.web("#E8F5E9"));
        sub.setCamera(cam);
        sub.widthProperty().bind(preview3DHost.widthProperty().subtract(4));
        sub.heightProperty().bind(preview3DHost.heightProperty().subtract(4));
        preview3DHost.getChildren().setAll(sub);

        previewSpinTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (preview3DHost.isVisible() && preview3DHost.getScene() != null) {
                    previewRotateY.setAngle((previewRotateY.getAngle() + 0.55) % 360.0);
                }
            }
        };
        previewSpinTimer.start();
    }

    private void load3DPreviewModel(FlowerModel flower) {
        if (previewModelRoot == null) {
            return;
        }
        previewModelRoot.getChildren().forEach(Flower3DFactory::disposeFlowerNode);
        previewModelRoot.getChildren().clear();

        Group node = Flower3DFactory.createFlowerNode(flower);
        node.setTranslateY(0);
        previewModelRoot.getChildren().add(node);
    }

    /**
     * Generates and caches crisp 3D miniature thumbnails of each actual 3D flower model.
     */
    private Image getOrCreateThumbnail(FlowerModel flower) {
        return thumbnailCache.computeIfAbsent(flower.getId(), id -> render3DThumbnail(flower));
    }

    private Image render3DThumbnail(FlowerModel flower) {
        if (!Platform.isSupported(ConditionalFeature.SCENE3D)) {
            return new WritableImage(64, 64);
        }
        Group model = Flower3DFactory.createFlowerNode(flower);
        model.getTransforms().add(new Rotate(24, Rotate.Y_AXIS));
        AmbientLight amb = new AmbientLight(Color.rgb(106, 112, 106));
        PointLight key = new PointLight(Color.rgb(225, 224, 215));
        key.setTranslateX(500);
        key.setTranslateY(-500);
        key.setTranslateZ(-650);

        Group world = new Group(model, amb, key);
        PerspectiveCamera cam = new PerspectiveCamera(true);
        cam.setFieldOfView(35);
        cam.setNearClip(5);
        cam.setFarClip(1500);
        cam.setTranslateY(-30);
        cam.setTranslateZ(-270);

        SubScene snapScene = new SubScene(world, 96, 96, true, SceneAntialiasing.BALANCED);
        snapScene.setFill(Color.web("#E8F5E9"));
        snapScene.setCamera(cam);

        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.web("#E8F5E9"));
        WritableImage img = snapScene.snapshot(params, null);
        Flower3DFactory.disposeFlowerNode(model);
        return img;
    }
}
