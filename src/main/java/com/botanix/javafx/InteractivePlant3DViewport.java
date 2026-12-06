package com.botanix.javafx;

import com.botanix.models.PartType;
import javafx.animation.AnimationTimer;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.PickResult;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.Material;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Shape3D;
import javafx.scene.transform.Rotate;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Reusable interactive JavaFX 3D plant viewport.
 * Automatically centers and fits the full plant inside any SubScene dimensions,
 * handles window resizing cleanly, and provides a 2D botanical diagram fallback if Scene3D is unsupported.
 */
public class InteractivePlant3DViewport extends StackPane {

    private final Group worldRoot = new Group();
    private final Group modelContainer = new Group();
    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private final Rotate rotateX = new Rotate(-10, Rotate.X_AXIS);
    private final Rotate rotateY = new Rotate(22, Rotate.Y_AXIS);
    private final Pane subSceneWrapper = new Pane();
    private final Pane labelOverlay = new Pane();
    private final SubScene subScene;
    private final BotanicalIllustrationCanvas fallback2DCanvas;
    private final boolean scene3dSupported;

    private final Map<Shape3D, Material> originalMaterials = new HashMap<>();
    private final Map<PartType, Label> calloutLabels = new EnumMap<>(PartType.class);

    private Plant3DModelFactory.Plant3DAssembly currentAssembly;
    private Consumer<PartType> onPartSelected;
    private PartType currentPart = null;
    private String loadedModelReference = null;

    private double anchorX;
    private double anchorY;
    private double anchorAngleX;
    private double anchorAngleY;
    private double modelBoundRadius = 140.0;
    private double modelWidth = 135.0;
    private double modelHeight = 245.0;
    private double modelDepth = 135.0;
    private double zoomFactor = 1.0;
    private boolean autoRotate = true;
    private boolean showLabels = true;
    private boolean show2dFallback = false;

    private final PhongMaterial highlightMaterial;
    private final AnimationTimer rotationTimer;
    private ToggleButton autoRotateBtn;
    private ToggleButton showLabelsBtn;

    public InteractivePlant3DViewport() {
        setMinSize(0, 0);
        setPrefSize(340, 280);
        setPadding(new Insets(2));
        setStyle("-fx-background-color: #E8F5E9; " +
                 "-fx-background-radius: 12; " +
                 "-fx-border-color: #81C784; " +
                 "-fx-border-width: 1.5; " +
                 "-fx-border-radius: 12;");

        this.scene3dSupported = Platform.isSupported(ConditionalFeature.SCENE3D);

        highlightMaterial = new PhongMaterial(Color.web("#0091EA"));
        highlightMaterial.setSpecularColor(Color.web("#40C4FF"));
        highlightMaterial.setSpecularPower(36);

        modelContainer.getTransforms().addAll(rotateX, rotateY);

        // Balanced soft ambient + distant key light + gentle contour fill so colors stay vivid
        AmbientLight ambient = new AmbientLight(Color.rgb(92, 100, 94));
        PointLight keyLight = new PointLight(Color.rgb(218, 218, 210));
        keyLight.setTranslateX(950);
        keyLight.setTranslateY(-950);
        keyLight.setTranslateZ(-1150);

        PointLight fillLight = new PointLight(Color.rgb(65, 76, 68));
        fillLight.setTranslateX(-900);
        fillLight.setTranslateY(350);
        fillLight.setTranslateZ(-800);

        worldRoot.getChildren().addAll(modelContainer, ambient, keyLight, fillLight);

        camera.setFieldOfView(35.0);
        camera.setNearClip(5.0);
        camera.setFarClip(3500.0);
        camera.setTranslateY(10.0);
        camera.setTranslateZ(-520.0);

        subSceneWrapper.setMinSize(0, 0);
        subSceneWrapper.setPrefSize(320, 260);
        subSceneWrapper.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        subSceneWrapper.setStyle("-fx-background-color: #E8F5E9; -fx-background-radius: 10;");

        subScene = new SubScene(worldRoot, 320, 260, true, SceneAntialiasing.BALANCED);
        subScene.setFill(Color.web("#E8F5E9"));
        subScene.setCamera(camera);
        subScene.widthProperty().bind(subSceneWrapper.widthProperty());
        subScene.heightProperty().bind(subSceneWrapper.heightProperty());
        subSceneWrapper.getChildren().add(subScene);

        fallback2DCanvas = new BotanicalIllustrationCanvas(320, 240);
        fallback2DCanvas.setVisible(false);
        fallback2DCanvas.setManaged(false);

        labelOverlay.setMouseTransparent(true);
        labelOverlay.setMinSize(0, 0);
        labelOverlay.prefWidthProperty().bind(widthProperty());
        labelOverlay.prefHeightProperty().bind(heightProperty());

        initCalloutLabels();
        HBox toolbar = buildFloatingToolbar();

        getChildren().addAll(subSceneWrapper, fallback2DCanvas, labelOverlay, toolbar);
        StackPane.setAlignment(toolbar, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toolbar, new Insets(8));

        subSceneWrapper.widthProperty().addListener((obs, o, n) -> updateCameraFit());
        subSceneWrapper.heightProperty().addListener((obs, o, n) -> updateCameraFit());

        if (!scene3dSupported) {
            enable2DFallback(true);
        }

        installMouseInteraction();

        rotationTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (autoRotate && isVisible() && getScene() != null && !show2dFallback) {
                    rotateY.setAngle((rotateY.getAngle() + 0.35) % 360.0);
                }
                if (!show2dFallback) {
                    updateLabelPositions();
                }
            }
        };
        rotationTimer.start();
    }

    private void initCalloutLabels() {
        for (PartType type : PartType.values()) {
            Label badge = new Label(type.getDisplayName());
            badge.setStyle("-fx-background-color: rgba(27,94,32,0.86); -fx-text-fill: white; " +
                           "-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-padding: 2 7 2 7; " +
                           "-fx-background-radius: 10;");
            badge.setVisible(false);
            calloutLabels.put(type, badge);
            labelOverlay.getChildren().add(badge);
        }
    }

    private HBox buildFloatingToolbar() {
        Button rotLeft = new Button("↺");
        rotLeft.setOnAction(e -> rotateY.setAngle(rotateY.getAngle() - 25));

        Button rotRight = new Button("↻");
        rotRight.setOnAction(e -> rotateY.setAngle(rotateY.getAngle() + 25));

        Button zoomIn = new Button("+");
        zoomIn.setOnAction(e -> adjustZoomFactor(-0.14));

        Button zoomOut = new Button("−");
        zoomOut.setOnAction(e -> adjustZoomFactor(0.14));

        Button resetBtn = new Button("Reset");
        resetBtn.setOnAction(e -> resetCamera());

        ToggleButton autoBtn = new ToggleButton("Spin");
        autoBtn.setSelected(autoRotate);
        autoBtn.setOnAction(e -> autoRotate = autoBtn.isSelected());
        this.autoRotateBtn = autoBtn;

        ToggleButton labelBtn = new ToggleButton("Labels");
        labelBtn.setSelected(showLabels);
        labelBtn.setOnAction(e -> {
            showLabels = labelBtn.isSelected();
            updateLabelPositions();
        });
        this.showLabelsBtn = labelBtn;

        ToggleButton mode2DBtn = new ToggleButton("2D Diagram");
        mode2DBtn.setSelected(!scene3dSupported);
        mode2DBtn.setOnAction(e -> enable2DFallback(mode2DBtn.isSelected()));

        for (Button b : new Button[]{rotLeft, rotRight, zoomIn, zoomOut, resetBtn}) {
            b.getStyleClass().add("viewport-tool-btn");
        }
        autoBtn.getStyleClass().add("viewport-tool-btn");
        labelBtn.getStyleClass().add("viewport-tool-btn");
        mode2DBtn.getStyleClass().add("viewport-tool-btn");

        HBox bar = new HBox(5, rotLeft, rotRight, zoomIn, zoomOut, resetBtn, autoBtn, labelBtn, mode2DBtn);
        bar.setAlignment(Pos.CENTER);
        bar.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        bar.setStyle("-fx-background-color: rgba(255,255,255,0.92); -fx-padding: 5 9 5 9; " +
                     "-fx-background-radius: 18; -fx-border-color: #A5D6A7; -fx-border-radius: 18;");
        return bar;
    }

    private void enable2DFallback(boolean enable) {
        this.show2dFallback = enable || !scene3dSupported;
        subSceneWrapper.setVisible(!show2dFallback);
        labelOverlay.setVisible(!show2dFallback);
        fallback2DCanvas.setVisible(show2dFallback);
        fallback2DCanvas.setManaged(show2dFallback);
        if (show2dFallback) {
            fallback2DCanvas.renderPart(currentPart);
        }
    }

    private void installMouseInteraction() {
        subScene.setOnMousePressed(e -> {
            anchorX = e.getSceneX();
            anchorY = e.getSceneY();
            anchorAngleX = rotateX.getAngle();
            anchorAngleY = rotateY.getAngle();
        });

        subScene.setOnMouseDragged(e -> {
            double dx = e.getSceneX() - anchorX;
            double dy = e.getSceneY() - anchorY;
            rotateY.setAngle(anchorAngleY + dx * 0.55);
            double newX = Math.max(-75, Math.min(75, anchorAngleX - dy * 0.45));
            rotateX.setAngle(newX);
        });

        subScene.setOnMouseClicked(e -> {
            if (e.isStillSincePress()) {
                PickResult pick = e.getPickResult();
                if (pick != null && pick.getIntersectedNode() != null) {
                    PartType part = resolvePartType(pick.getIntersectedNode());
                    if (part != null) {
                        highlightPart(part);
                        if (onPartSelected != null) {
                            onPartSelected.accept(part);
                        }
                    }
                }
            }
        });

        subScene.setOnScroll(e -> adjustZoomFactor(e.getDeltaY() > 0 ? -0.09 : 0.09));
    }

    private PartType resolvePartType(Node node) {
        Node cursor = node;
        while (cursor != null) {
            if (cursor.getUserData() instanceof PartType pt) {
                return pt;
            }
            cursor = cursor.getParent();
        }
        return null;
    }

    public void loadPlantModel(String modelReference) {
        String normalizedRef = modelReference == null ? "MODEL_SUNFLOWER" : modelReference.trim().toUpperCase();
        if (normalizedRef.equals(loadedModelReference) && currentAssembly != null) {
            highlightPart(null);
            return;
        }
        loadedModelReference = normalizedRef;
        modelContainer.getChildren().clear();
        originalMaterials.clear();
        currentPart = null;

        currentAssembly = Plant3DModelFactory.createPlantModel(normalizedRef);
        modelBoundRadius = currentAssembly.getNormalizedRadius();
        modelWidth = currentAssembly.getModelWidth();
        modelHeight = currentAssembly.getModelHeight();
        modelDepth = currentAssembly.getModelDepth();
        modelContainer.getChildren().add(currentAssembly.getRootGroup());
        cacheOriginalMaterials(currentAssembly.getRootGroup());

        zoomFactor = 1.0;
        rotateX.setAngle(-10);
        rotateY.setAngle(22);
        updateCameraFit();
        updateLabelPositions();
        if (show2dFallback) {
            fallback2DCanvas.renderPart(null);
        }
    }

    public SubScene getSubScene() {
        return subScene;
    }

    public void dispose() {
        rotationTimer.stop();
        modelContainer.getChildren().clear();
        originalMaterials.clear();
    }

    private void updateCameraFit() {
        double w = Math.max(140, subSceneWrapper.getWidth());
        double h = Math.max(140, subSceneWrapper.getHeight());
        double halfFovY = Math.toRadians(camera.getFieldOfView() / 2.0);
        double tanY = Math.tan(halfFovY);
        double aspect = Math.max(0.45, w / h);
        double tanX = tanY * aspect;

        double halfH = Math.max(70.0, modelHeight * 0.59 + modelDepth * 0.12);
        double halfHoriz = Math.max(70.0, Math.hypot(modelWidth, modelDepth) * 0.56);

        double distForHeight = halfH / tanY;
        double distForWidth = halfHoriz / tanX;
        double radiusFallback = (modelBoundRadius * 1.08) / Math.min(tanY, tanX);
        double baseDist = -Math.max(Math.max(distForHeight, distForWidth), radiusFallback * 0.88);
        double finalDist = Math.max(-1800.0, Math.min(-180.0, baseDist * zoomFactor));

        camera.setTranslateY(modelHeight * 0.045);
        camera.setTranslateZ(finalDist);
    }

    private void cacheOriginalMaterials(Node node) {
        if (node instanceof Shape3D shape) {
            originalMaterials.put(shape, shape.getMaterial());
        } else if (node instanceof Group group) {
            for (Node child : group.getChildren()) {
                cacheOriginalMaterials(child);
            }
        }
    }

    public void highlightPart(PartType partType) {
        this.currentPart = partType;
        if (show2dFallback) {
            fallback2DCanvas.renderPart(partType);
        }
        if (currentAssembly == null) {
            return;
        }
        for (Map.Entry<PartType, Group> entry : currentAssembly.getPartGroups().entrySet()) {
            boolean isSelected = (partType != null && entry.getKey() == partType);
            Group group = entry.getValue();
            applyHighlight(group, isSelected);
            group.setScaleX(isSelected ? 1.12 : 1.0);
            group.setScaleY(isSelected ? 1.12 : 1.0);
            group.setScaleZ(isSelected ? 1.12 : 1.0);
        }
        for (Map.Entry<PartType, Label> lbl : calloutLabels.entrySet()) {
            boolean isSelected = (partType != null && lbl.getKey() == partType);
            lbl.getValue().setStyle(isSelected
                    ? "-fx-background-color: #0277BD; -fx-text-fill: white; -fx-font-size: 11.5px; -fx-font-weight: bold; -fx-padding: 3 8 3 8; -fx-background-radius: 10;"
                    : "-fx-background-color: rgba(27,94,32,0.88); -fx-text-fill: white; -fx-font-size: 10.5px; -fx-font-weight: bold; -fx-padding: 2 7 2 7; -fx-background-radius: 10;");
        }
    }

    private void applyHighlight(Node node, boolean highlight) {
        if (node instanceof Shape3D shape) {
            if (highlight) {
                shape.setMaterial(highlightMaterial);
            } else {
                Material orig = originalMaterials.get(shape);
                if (orig != null) {
                    shape.setMaterial(orig);
                }
            }
        } else if (node instanceof Group group) {
            for (Node child : group.getChildren()) {
                applyHighlight(child, highlight);
            }
        }
    }

    public void adjustZoomFactor(double delta) {
        zoomFactor = Math.max(0.45, Math.min(2.1, zoomFactor + delta));
        updateCameraFit();
    }

    public void resetCamera() {
        rotateX.setAngle(-10);
        rotateY.setAngle(22);
        zoomFactor = 1.0;
        updateCameraFit();
        highlightPart(null);
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
        if (autoRotateBtn != null) {
            autoRotateBtn.setSelected(autoRotate);
        }
    }

    public void setShowLabels(boolean showLabels) {
        this.showLabels = showLabels;
        if (showLabelsBtn != null) {
            showLabelsBtn.setSelected(showLabels);
        }
        updateLabelPositions();
    }

    public void setOnPartSelected(Consumer<PartType> onPartSelected) {
        this.onPartSelected = onPartSelected;
    }

    private void updateLabelPositions() {
        if (currentAssembly == null || !showLabels || show2dFallback || subScene.getScene() == null) {
            calloutLabels.values().forEach(l -> l.setVisible(false));
            return;
        }
        double w = subScene.getWidth();
        double h = subScene.getHeight();
        if (w <= 40 || h <= 40) {
            return;
        }
        for (Map.Entry<PartType, Node> entry : currentAssembly.getLabelAnchors().entrySet()) {
            Label label = calloutLabels.get(entry.getKey());
            Node anchor = entry.getValue();
            if (label == null || anchor == null || anchor.getScene() == null) {
                continue;
            }
            Point2D scenePt = anchor.localToScene(0, 0, true);
            Point2D localPt = labelOverlay.sceneToLocal(scenePt);
            if (localPt != null && localPt.getX() > 6 && localPt.getX() < w - 50
                    && localPt.getY() > 6 && localPt.getY() < h - 54) {
                label.setLayoutX(localPt.getX() - 16);
                label.setLayoutY(localPt.getY() - 10);
                label.setVisible(true);
            } else {
                label.setVisible(false);
            }
        }
    }
}
