package com.botanix.javafx;

import com.botanix.ar.ARSceneManager;
import javafx.geometry.Pos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.PickResult;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Cylinder;
import javafx.scene.transform.Rotate;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Composites the live OpenCV webcam ImageView directly underneath a transparent JavaFX 3D SubScene
 * so multiple 3D flower models render smoothly over the camera stream.
 * Supports direct 3D flower picking/dragging and exact 4:3 webcam-to-3D coordinate projection.
 */
public class FlowerOverlayRenderer extends StackPane {

    private static final double CAMERA_Z = -800.0;
    private static final double FOV_DEGREES = 35.0;
    private static final double CAMERA_ASPECT = 4.0 / 3.0;

    private final ARSceneManager sceneManager;
    private final ImageView cameraFeedView = new ImageView();
    private final VBox standbyOverlay = new VBox(8);
    private final Pane subSceneWrapper = new Pane();
    private final SubScene arSubScene;
    private final Group worldRoot = new Group();
    private final Group flowersLayer = new Group();
    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private final Cylinder selectionRing;

    private Consumer<ARSceneManager.PlacedFlower> onFlowerSelected;
    private BiConsumer<Double, Double> onDemoPositionSelected;

    private double dragStartSceneX;
    private double dragStartSceneY;
    private double dragOriginNormX;
    private double dragOriginNormY;
    private boolean draggingFlower = false;

    public FlowerOverlayRenderer(ARSceneManager sceneManager) {
        this.sceneManager = sceneManager;
        setMinSize(0, 0);
        setPrefSize(640, 480);
        setStyle("-fx-background-color: #102516; -fx-background-radius: 12; " +
                 "-fx-border-color: #2E7D32; -fx-border-width: 1.5; -fx-border-radius: 12;");

        cameraFeedView.setPreserveRatio(true);
        cameraFeedView.setSmooth(true);
        cameraFeedView.fitWidthProperty().bind(widthProperty().subtract(4));
        cameraFeedView.fitHeightProperty().bind(heightProperty().subtract(4));

        Label standbyTitle = new Label("Live AR Flower Camera Viewport");
        standbyTitle.setStyle("-fx-text-fill: #E8F5E9; -fx-font-size: 16px; -fx-font-weight: bold;");
        Label standbyHint = new Label("Start your webcam above to track markers in real time, or click 'Demo Backdrop' / 'Add to Camera' for Demo Placement Mode.");
        standbyHint.setWrapText(true);
        standbyHint.setStyle("-fx-text-fill: #A5D6A7; -fx-font-size: 12.5px; -fx-text-alignment: center;");
        standbyOverlay.setAlignment(Pos.CENTER);
        standbyOverlay.setMaxWidth(440);
        standbyOverlay.setMouseTransparent(true);
        standbyOverlay.getChildren().addAll(standbyTitle, standbyHint);

        // Soft emerald-gold 3D selection ring highlighting the stem base of the active flower
        selectionRing = new Cylinder(24, 2.5);
        PhongMaterial ringMat = new PhongMaterial(Color.web("#FFC107"));
        ringMat.setSpecularColor(Color.web("#FFF8E1"));
        selectionRing.setMaterial(ringMat);
        selectionRing.setVisible(false);
        selectionRing.setMouseTransparent(true);

        AmbientLight ambient = new AmbientLight(Color.rgb(104, 110, 104));
        PointLight keyLight = new PointLight(Color.rgb(225, 224, 216));
        keyLight.setTranslateX(850);
        keyLight.setTranslateY(-900);
        keyLight.setTranslateZ(-1150);

        PointLight rimLight = new PointLight(Color.rgb(74, 86, 78));
        rimLight.setTranslateX(-800);
        rimLight.setTranslateY(420);
        rimLight.setTranslateZ(-800);

        worldRoot.getChildren().addAll(flowersLayer, selectionRing, ambient, keyLight, rimLight);

        camera.setFieldOfView(FOV_DEGREES);
        camera.setNearClip(10.0);
        camera.setFarClip(3500.0);
        camera.setTranslateZ(CAMERA_Z);

        subSceneWrapper.setMinSize(0, 0);
        subSceneWrapper.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        arSubScene = new SubScene(worldRoot, 640, 480, true, SceneAntialiasing.BALANCED);
        arSubScene.setFill(Color.TRANSPARENT);
        arSubScene.setCamera(camera);
        arSubScene.widthProperty().bind(subSceneWrapper.widthProperty());
        arSubScene.heightProperty().bind(subSceneWrapper.heightProperty());
        subSceneWrapper.getChildren().add(arSubScene);

        getChildren().addAll(cameraFeedView, standbyOverlay, subSceneWrapper);

        subSceneWrapper.widthProperty().addListener((obs, o, n) -> syncSceneNodes());
        subSceneWrapper.heightProperty().addListener((obs, o, n) -> syncSceneNodes());

        installMouseInteraction();
    }

    public SubScene getArSubScene() {
        return arSubScene;
    }

    public void updateCameraFrame(Image image) {
        if (image != null) {
            cameraFeedView.setImage(image);
            standbyOverlay.setVisible(false);
        }
    }

    public void clearCameraFrame() {
        cameraFeedView.setImage(null);
        standbyOverlay.setVisible(sceneManager.getPlacedFlowers().isEmpty());
    }

    public void setOnFlowerSelected(Consumer<ARSceneManager.PlacedFlower> onFlowerSelected) {
        this.onFlowerSelected = onFlowerSelected;
    }

    public void setOnDemoPositionSelected(BiConsumer<Double, Double> onDemoPositionSelected) {
        this.onDemoPositionSelected = onDemoPositionSelected;
    }

    /**
     * Synchronizes JavaFX 3D scene-graph children and transforms with ARSceneManager state.
     */
    public void syncSceneNodes() {
        standbyOverlay.setVisible(cameraFeedView.getImage() == null && sceneManager.getPlacedFlowers().isEmpty());

        Set<Node> desiredNodes = new HashSet<>();
        for (ARSceneManager.PlacedFlower pf : sceneManager.getPlacedFlowers()) {
            desiredNodes.add(pf.getNode3D());
            if (!flowersLayer.getChildren().contains(pf.getNode3D())) {
                flowersLayer.getChildren().add(pf.getNode3D());
            }
            applyTransform(pf);
        }

        flowersLayer.getChildren().removeIf(node -> !desiredNodes.contains(node));

        ARSceneManager.PlacedFlower selected = sceneManager.getSelectedFlower();
        if (selected != null && desiredNodes.contains(selected.getNode3D())) {
            double[] world = mapNormalizedToWorld(selected.getEffectiveNormX(), selected.getEffectiveNormY());
            double s = selected.getEffectiveScale();
            selectionRing.setTranslateX(world[0]);
            selectionRing.setTranslateY(world[1] + 34.0 * s);
            selectionRing.setTranslateZ(10.0);
            selectionRing.setScaleX(s);
            selectionRing.setScaleZ(s);
            selectionRing.setVisible(true);
        } else {
            selectionRing.setVisible(false);
        }
    }

    private void applyTransform(ARSceneManager.PlacedFlower pf) {
        double[] world = mapNormalizedToWorld(pf.getEffectiveNormX(), pf.getEffectiveNormY());
        double s = pf.getEffectiveScale();
        Group g = pf.getNode3D();
        g.setTranslateX(world[0]);
        g.setTranslateY(world[1]);
        g.setTranslateZ(0.0);
        g.setScaleX(s);
        g.setScaleY(s);
        g.setScaleZ(s);
        g.getTransforms().setAll(
                new Rotate(pf.getTiltRollDegrees(), Rotate.Z_AXIS),
                new Rotate(pf.getYawDegrees(), Rotate.Y_AXIS)
        );
    }

    private double[] computeImageRect() {
        double vw = Math.max(120.0, arSubScene.getWidth());
        double vh = Math.max(120.0, arSubScene.getHeight());
        double viewAspect = vw / vh;
        double imgW;
        double imgH;
        if (viewAspect > CAMERA_ASPECT) {
            imgH = vh;
            imgW = imgH * CAMERA_ASPECT;
        } else {
            imgW = vw;
            imgH = imgW / CAMERA_ASPECT;
        }
        double imgX = (vw - imgW) / 2.0;
        double imgY = (vh - imgH) / 2.0;
        return new double[]{imgX, imgY, imgW, imgH, vw, vh};
    }

    private double[] mapNormalizedToWorld(double normX, double normY) {
        double[] rect = computeImageRect();
        double px = rect[0] + normX * rect[2];
        double py = rect[1] + normY * rect[3];
        double vw = rect[4];
        double vh = rect[5];

        double halfH = Math.abs(CAMERA_Z) * Math.tan(Math.toRadians(FOV_DEGREES / 2.0));
        double halfW = halfH * (vw / vh);

        double worldX = ((px / vw) - 0.5) * 2.0 * halfW;
        double worldY = ((py / vh) - 0.5) * 2.0 * halfH;
        return new double[]{worldX, worldY};
    }

    private double[] mapLocalPixelToNormalized(double px, double py) {
        double[] rect = computeImageRect();
        double normX = (px - rect[0]) / Math.max(1.0, rect[2]);
        double normY = (py - rect[1]) / Math.max(1.0, rect[3]);
        return new double[]{
                Math.max(0.06, Math.min(0.94, normX)),
                Math.max(0.10, Math.min(0.94, normY))
        };
    }

    private void installMouseInteraction() {
        arSubScene.setOnMousePressed(e -> {
            PickResult pick = e.getPickResult();
            ARSceneManager.PlacedFlower hit = (pick != null) ? sceneManager.findByNode(pick.getIntersectedNode()) : null;
            if (hit != null) {
                sceneManager.setSelectedFlower(hit);
                syncSceneNodes();
                if (onFlowerSelected != null) {
                    onFlowerSelected.accept(hit);
                }
                draggingFlower = true;
                dragStartSceneX = e.getX();
                dragStartSceneY = e.getY();
                dragOriginNormX = hit.getNormX();
                dragOriginNormY = hit.getNormY();
            } else {
                draggingFlower = false;
            }
        });

        arSubScene.setOnMouseDragged(e -> {
            if (!draggingFlower || sceneManager.getSelectedFlower() == null) {
                return;
            }
            double[] rect = computeImageRect();
            double dxNorm = (e.getX() - dragStartSceneX) / Math.max(1.0, rect[2]);
            double dyNorm = (e.getY() - dragStartSceneY) / Math.max(1.0, rect[3]);
            sceneManager.moveSelectedTo(dragOriginNormX + dxNorm, dragOriginNormY + dyNorm);
            syncSceneNodes();
        });

        arSubScene.setOnMouseClicked(e -> {
            if (e.isStillSincePress() && !draggingFlower) {
                double[] norm = mapLocalPixelToNormalized(e.getX(), e.getY());
                sceneManager.setDemoPlacementPoint(norm[0], norm[1]);
                if (sceneManager.getSelectedFlower() != null && !sceneManager.getSelectedFlower().isCurrentlyTracked()) {
                    sceneManager.moveSelectedTo(norm[0], norm[1]);
                    syncSceneNodes();
                }
                if (onDemoPositionSelected != null) {
                    onDemoPositionSelected.accept(norm[0], norm[1]);
                }
            }
            draggingFlower = false;
        });
    }
}
