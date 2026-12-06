package com.botanix.javafx;

import com.botanix.models.PartType;
import javafx.geometry.Bounds;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Shape3D;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Procedurally constructs well-proportioned, centered, anatomically segmented JavaFX 3D plant models
 * (Sunflower, Rose, Hibiscus, Tulsi, Mango, Neem, and custom species).
 * Caches shared PhongMaterials and normalizes every model to a 210-unit centered bounding box
 * so no plant part ever crops outside the 3D viewport.
 */
public final class Plant3DModelFactory {

    private static final double TARGET_MAX_EXTENT = 245.0;
    private static final Map<String, PhongMaterial> MATERIAL_CACHE = new ConcurrentHashMap<>();

    public static class Plant3DAssembly {
        private final Group rootGroup;
        private final Map<PartType, Group> partGroups;
        private final Map<PartType, Node> labelAnchors;
        private final double normalizedRadius;
        private final double modelWidth;
        private final double modelHeight;
        private final double modelDepth;

        public Plant3DAssembly(Group rootGroup, Map<PartType, Group> partGroups,
                               Map<PartType, Node> labelAnchors, double normalizedRadius,
                               double modelWidth, double modelHeight, double modelDepth) {
            this.rootGroup = rootGroup;
            this.partGroups = partGroups;
            this.labelAnchors = labelAnchors;
            this.normalizedRadius = normalizedRadius;
            this.modelWidth = modelWidth;
            this.modelHeight = modelHeight;
            this.modelDepth = modelDepth;
        }

        public Group getRootGroup() { return rootGroup; }
        public Map<PartType, Group> getPartGroups() { return partGroups; }
        public Map<PartType, Node> getLabelAnchors() { return labelAnchors; }
        public double getNormalizedRadius() { return normalizedRadius; }
        public double getModelWidth() { return modelWidth; }
        public double getModelHeight() { return modelHeight; }
        public double getModelDepth() { return modelDepth; }
    }

    private Plant3DModelFactory() {
    }

    public static Plant3DAssembly createPlantModel(String modelRef) {
        String ref = modelRef == null ? "MODEL_SUNFLOWER" : modelRef.trim().toUpperCase();
        return switch (ref) {
            case "MODEL_SUNFLOWER" -> buildSunflower();
            case "MODEL_ROSE" -> buildRose();
            case "MODEL_HIBISCUS" -> buildHibiscus();
            case "MODEL_TULSI" -> buildTulsi();
            case "MODEL_MANGO" -> buildMango();
            case "MODEL_NEEM" -> buildNeem();
            default -> buildGenericBotanical(ref);
        };
    }

    private static Plant3DAssembly buildSunflower() {
        Map<PartType, Group> parts = initPartGroups();
        Map<PartType, Node> anchors = new EnumMap<>(PartType.class);

        PhongMaterial rootMat = cachedMat("#795548", "#3E2723", 52);
        PhongMaterial stemMat = cachedMat("#2E7D32", "#1B5E20", 40);
        PhongMaterial leafMat = cachedMat("#43A047", "#1B5E20", 34);
        PhongMaterial petalMat = cachedMat("#FFB300", "#8D6E00", 28);
        PhongMaterial discMat = cachedMat("#4E342E", "#261A17", 54);
        PhongMaterial discRingMat = cachedMat("#6D4C41", "#3E2723", 44);
        PhongMaterial fruitMat = cachedMat("#5D4037", "#2E1F1B", 48);
        PhongMaterial seedMat = cachedMat("#8D6E63", "#4E342E", 36);

        Group rootG = parts.get(PartType.ROOT);
        addTaprootSystem(rootG, rootMat, 56, 6.2, 58);
        anchors.put(PartType.ROOT, anchorNode(rootG, 0, 95, 0));

        Group stemG = parts.get(PartType.STEM);
        Cylinder mainStem = new Cylinder(5.8, 132);
        mainStem.setMaterial(stemMat);
        mainStem.setTranslateY(-5);
        stemG.getChildren().add(mainStem);
        anchors.put(PartType.STEM, anchorNode(stemG, 11, 5, 0));

        Group leafG = parts.get(PartType.LEAF);
        for (int i = 0; i < 6; i++) {
            double y = 38 - i * 17;
            double yaw = i * 116.0;
            Group leaf = createOrganicLeaf(33, 18, leafMat, stemMat);
            leaf.setTranslateY(y);
            leaf.getTransforms().addAll(new Rotate(yaw, Rotate.Y_AXIS), new Rotate(-15, Rotate.Z_AXIS));
            leafG.getChildren().add(leaf);
        }
        anchors.put(PartType.LEAF, anchorNode(leafG, 30, 8, 0));

        Group flowerG = parts.get(PartType.FLOWER);
        Group head = new Group();
        head.setTranslateY(-75);
        head.setRotationAxis(Rotate.X_AXIS);
        head.setRotate(26);

        Cylinder disc = new Cylinder(22, 9);
        disc.setMaterial(discMat);
        disc.setRotationAxis(Rotate.X_AXIS);
        disc.setRotate(90);
        head.getChildren().add(disc);

        Cylinder innerRing = new Cylinder(15, 10);
        innerRing.setMaterial(discRingMat);
        innerRing.setRotationAxis(Rotate.X_AXIS);
        innerRing.setRotate(90);
        innerRing.setTranslateZ(-1.5);
        head.getChildren().add(innerRing);

        for (int i = 0; i < 20; i++) {
            double angleDeg = i * (360.0 / 20.0);
            Group ray = createOrganicPetal(26, 9.0, petalMat);
            ray.getTransforms().addAll(new Rotate(angleDeg, Rotate.Z_AXIS), new Rotate(10, Rotate.X_AXIS));
            ray.setTranslateZ(-2);
            head.getChildren().add(ray);
        }
        flowerG.getChildren().add(head);
        anchors.put(PartType.FLOWER, anchorNode(flowerG, 0, -98, -6));

        Group fruitG = parts.get(PartType.FRUIT);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0;
            Sphere hull = new Sphere(3.4);
            hull.setScaleY(1.45);
            hull.setMaterial(fruitMat);
            hull.setTranslateX(Math.cos(a) * 13);
            hull.setTranslateY(-75 + Math.sin(a) * 11);
            hull.setTranslateZ(-6);
            fruitG.getChildren().add(hull);
        }
        anchors.put(PartType.FRUIT, anchorNode(fruitG, 28, -70, -8));

        Group seedG = parts.get(PartType.SEED);
        for (int i = 0; i < 11; i++) {
            double r = 4.5 + (i % 3) * 4.4;
            double a = i * 2.399;
            Sphere s = new Sphere(2.5);
            s.setScaleY(1.4);
            s.setMaterial(seedMat);
            s.setTranslateX(Math.cos(a) * r);
            s.setTranslateY(-75 + Math.sin(a) * r * 0.9);
            s.setTranslateZ(-8);
            seedG.getChildren().add(s);
        }
        anchors.put(PartType.SEED, anchorNode(seedG, -26, -78, -10));

        return assembleNormalized(parts, anchors);
    }

    private static Plant3DAssembly buildRose() {
        Map<PartType, Group> parts = initPartGroups();
        Map<PartType, Node> anchors = new EnumMap<>(PartType.class);

        PhongMaterial rootMat = cachedMat("#795548", "#3E2723", 52);
        PhongMaterial stemMat = cachedMat("#27632A", "#1B431E", 40);
        PhongMaterial thornMat = cachedMat("#795548", "#4E342E", 44);
        PhongMaterial leafMat = cachedMat("#3D9B45", "#1B5E20", 34);
        PhongMaterial petalMat = cachedMat("#D81B60", "#7B1037", 28);
        PhongMaterial innerPetalMat = cachedMat("#AD1457", "#560027", 28);
        PhongMaterial hipMat = cachedMat("#E53935", "#8E1A17", 30);
        PhongMaterial seedMat = cachedMat("#C87D14", "#6E4408", 40);

        Group rootG = parts.get(PartType.ROOT);
        addBranchingRootSystem(rootG, rootMat, 48, 8, 56);
        anchors.put(PartType.ROOT, anchorNode(rootG, 0, 90, 0));

        Group stemG = parts.get(PartType.STEM);
        Cylinder stem = new Cylinder(4.8, 128);
        stem.setMaterial(stemMat);
        stem.setTranslateY(-6);
        stemG.getChildren().add(stem);
        for (int i = 0; i < 8; i++) {
            Cylinder thorn = new Cylinder(1.2, 7.5);
            thorn.setMaterial(thornMat);
            thorn.setTranslateY(42 - i * 13);
            double ang = i * 95;
            thorn.getTransforms().addAll(new Rotate(ang, Rotate.Y_AXIS), new Rotate(60, Rotate.Z_AXIS));
            thorn.setTranslateX(Math.cos(Math.toRadians(ang)) * 5.6);
            thorn.setTranslateZ(Math.sin(Math.toRadians(ang)) * 5.6);
            stemG.getChildren().add(thorn);
        }
        anchors.put(PartType.STEM, anchorNode(stemG, 11, 4, 0));

        Group leafG = parts.get(PartType.LEAF);
        for (int i = 0; i < 5; i++) {
            double y = 34 - i * 18;
            double yaw = i * 125.0;
            for (int l = -1; l <= 1; l++) {
                Group leaflet = createOrganicLeaf(23, 12, leafMat, stemMat);
                leaflet.setTranslateY(y + Math.abs(l) * 3);
                leaflet.getTransforms().addAll(
                        new Rotate(yaw + l * 30, Rotate.Y_AXIS),
                        new Rotate(-14, Rotate.Z_AXIS)
                );
                leafG.getChildren().add(leaflet);
            }
        }
        anchors.put(PartType.LEAF, anchorNode(leafG, 26, 12, 0));

        Group flowerG = parts.get(PartType.FLOWER);
        Group blossom = new Group();
        blossom.setTranslateY(-73);
        Sphere calyx = new Sphere(9);
        calyx.setMaterial(stemMat);
        calyx.setTranslateY(7);
        blossom.getChildren().add(calyx);

        for (int ring = 0; ring < 3; ring++) {
            int count = 5 + ring * 3;
            double r = 5.5 + ring * 6.2;
            double tilt = 26 + ring * 18;
            PhongMaterial ringMat = (ring == 0) ? innerPetalMat : petalMat;
            for (int i = 0; i < count; i++) {
                double deg = i * (360.0 / count) + ring * 22;
                Sphere petal = new Sphere(8 + ring * 2.5);
                petal.setScaleX(0.98);
                petal.setScaleY(1.28);
                petal.setScaleZ(0.30);
                petal.setMaterial(ringMat);
                petal.getTransforms().addAll(
                        new Rotate(deg, Rotate.Y_AXIS),
                        new Rotate(tilt, Rotate.X_AXIS)
                );
                petal.setTranslateX(Math.sin(Math.toRadians(deg)) * r);
                petal.setTranslateZ(Math.cos(Math.toRadians(deg)) * r);
                petal.setTranslateY(-5 - ring * 1.6);
                blossom.getChildren().add(petal);
            }
        }
        flowerG.getChildren().add(blossom);
        anchors.put(PartType.FLOWER, anchorNode(flowerG, 0, -92, 0));

        Group fruitG = parts.get(PartType.FRUIT);
        Cylinder hipStem = new Cylinder(2.2, 20);
        hipStem.setMaterial(stemMat);
        hipStem.setTranslateX(12);
        hipStem.setTranslateY(-30);
        hipStem.setRotationAxis(Rotate.Z_AXIS);
        hipStem.setRotate(-50);
        Sphere rosehip = new Sphere(8.5);
        rosehip.setScaleY(1.3);
        rosehip.setMaterial(hipMat);
        rosehip.setTranslateX(21);
        rosehip.setTranslateY(-37);
        fruitG.getChildren().addAll(hipStem, rosehip);
        anchors.put(PartType.FRUIT, anchorNode(fruitG, 30, -48, 0));

        Group seedG = parts.get(PartType.SEED);
        for (int i = 0; i < 4; i++) {
            Sphere s = new Sphere(2.4);
            s.setMaterial(seedMat);
            s.setTranslateX(18 + (i - 1.5) * 3.2);
            s.setTranslateY(-37 + (i % 2) * 3);
            s.setTranslateZ(8.5);
            seedG.getChildren().add(s);
        }
        anchors.put(PartType.SEED, anchorNode(seedG, 30, -24, 10));

        return assembleNormalized(parts, anchors);
    }

    private static Plant3DAssembly buildHibiscus() {
        Map<PartType, Group> parts = initPartGroups();
        Map<PartType, Node> anchors = new EnumMap<>(PartType.class);

        // User-specified strong high-contrast Hibiscus botanical palette
        PhongMaterial rootMat = cachedMat("#795548", "#3E2723", 54);
        PhongMaterial stemMat = cachedMat("#27632A", "#143817", 42);
        PhongMaterial leafMat = cachedMat("#3D9B45", "#1B5E20", 34);
        PhongMaterial petalMat = cachedMat("#E91E63", "#880E4F", 28);
        PhongMaterial centreMat = cachedMat("#FFC107", "#997000", 24);
        PhongMaterial capsuleMat = cachedMat("#6D4C41", "#3E2723", 48);
        PhongMaterial seedMat = cachedMat("#5D4037", "#2B1B17", 46);

        Group rootG = parts.get(PartType.ROOT);
        addTaprootSystem(rootG, rootMat, 48, 4.6, 57);
        addBranchingRootSystem(rootG, rootMat, 44, 7, 57);
        anchors.put(PartType.ROOT, anchorNode(rootG, 20, 86, 0));

        Group stemG = parts.get(PartType.STEM);
        Cylinder mainStem = new Cylinder(5.4, 128);
        mainStem.setMaterial(stemMat);
        mainStem.setTranslateY(-6);
        stemG.getChildren().add(mainStem);
        anchors.put(PartType.STEM, anchorNode(stemG, 14, 12, 0));

        Group leafG = parts.get(PartType.LEAF);
        for (int i = 0; i < 7; i++) {
            Group leaf = createOrganicLeaf(32, 19, leafMat, stemMat);
            leaf.setTranslateY(38 - i * 14);
            leaf.getTransforms().addAll(
                    new Rotate(i * 108.0 + 18, Rotate.Y_AXIS),
                    new Rotate(-15, Rotate.Z_AXIS),
                    new Rotate(18, Rotate.X_AXIS)
            );
            leafG.getChildren().add(leaf);
        }
        anchors.put(PartType.LEAF, anchorNode(leafG, 32, -16, 0));

        Group flowerG = parts.get(PartType.FLOWER);
        Group bloom = new Group();
        bloom.setTranslateY(-74);
        bloom.setRotationAxis(Rotate.X_AXIS);
        bloom.setRotate(34);

        // Dark green calyx cup supporting the flower
        Sphere calyx = new Sphere(8.5);
        calyx.setScaleZ(0.6);
        calyx.setMaterial(stemMat);
        calyx.setTranslateZ(6);
        bloom.getChildren().add(calyx);

        // 5 vibrant pink/red trumpet petals
        for (int i = 0; i < 5; i++) {
            double deg = i * 72.0;
            Group petal = createOrganicPetal(32, 22, petalMat);
            petal.getTransforms().addAll(new Rotate(deg, Rotate.Z_AXIS), new Rotate(26, Rotate.X_AXIS));
            bloom.getChildren().add(petal);
        }

        // Golden yellow central corolla heart & staminal column
        Sphere flowerCentreDisc = new Sphere(8.5);
        flowerCentreDisc.setScaleZ(0.45);
        flowerCentreDisc.setMaterial(centreMat);
        flowerCentreDisc.setTranslateZ(-3.5);
        bloom.getChildren().add(flowerCentreDisc);

        Cylinder column = new Cylinder(2.3, 28);
        column.setMaterial(petalMat);
        column.setRotationAxis(Rotate.X_AXIS);
        column.setRotate(90);
        column.setTranslateZ(-16);
        bloom.getChildren().add(column);

        for (int i = 0; i < 10; i++) {
            double ang = i * 36.0;
            Sphere anther = new Sphere(2.6);
            anther.setMaterial(centreMat);
            anther.setTranslateX(Math.cos(Math.toRadians(ang)) * 5.2);
            anther.setTranslateY(Math.sin(Math.toRadians(ang)) * 5.2);
            anther.setTranslateZ(-23 - (i % 3) * 3.0);
            bloom.getChildren().add(anther);
        }
        flowerG.getChildren().add(bloom);
        anchors.put(PartType.FLOWER, anchorNode(flowerG, 24, -84, -10));

        Group fruitG = parts.get(PartType.FRUIT);
        Cylinder capsuleStalk = new Cylinder(2.1, 18);
        capsuleStalk.setMaterial(stemMat);
        capsuleStalk.setTranslateX(-11);
        capsuleStalk.setTranslateY(-28);
        capsuleStalk.setRotationAxis(Rotate.Z_AXIS);
        capsuleStalk.setRotate(52);
        Sphere capsule = new Sphere(8.5);
        capsule.setScaleY(1.25);
        capsule.setMaterial(capsuleMat);
        capsule.setTranslateX(-19);
        capsule.setTranslateY(-35);
        fruitG.getChildren().addAll(capsuleStalk, capsule);
        anchors.put(PartType.FRUIT, anchorNode(fruitG, -28, -46, 0));

        Group seedG = parts.get(PartType.SEED);
        for (int i = 0; i < 5; i++) {
            Sphere s = new Sphere(2.5);
            s.setMaterial(seedMat);
            s.setTranslateX(-21 + (i - 2) * 2.8);
            s.setTranslateY(-34 + (i % 2) * 3.0);
            s.setTranslateZ(8.5);
            seedG.getChildren().add(s);
        }
        anchors.put(PartType.SEED, anchorNode(seedG, -30, -22, 11));

        return assembleNormalized(parts, anchors);
    }

    private static Plant3DAssembly buildTulsi() {
        Map<PartType, Group> parts = initPartGroups();
        Map<PartType, Node> anchors = new EnumMap<>(PartType.class);

        PhongMaterial rootMat = cachedMat("#795548", "#3E2723", 52);
        PhongMaterial stemMat = cachedMat("#6A1B9A", "#38006B", 38);
        PhongMaterial leafMat = cachedMat("#388E3C", "#1B5E20", 34);
        PhongMaterial flowerMat = cachedMat("#8E24AA", "#4A148C", 28);
        PhongMaterial nutletMat = cachedMat("#5D4037", "#2B1B17", 48);
        PhongMaterial seedMat = cachedMat("#795548", "#3E2723", 46);

        Group rootG = parts.get(PartType.ROOT);
        addBranchingRootSystem(rootG, rootMat, 44, 10, 52);
        anchors.put(PartType.ROOT, anchorNode(rootG, 0, 86, 0));

        Group stemG = parts.get(PartType.STEM);
        Box squareStem = new Box(7.6, 124, 7.6);
        squareStem.setMaterial(stemMat);
        squareStem.setTranslateY(-6);
        stemG.getChildren().add(squareStem);
        anchors.put(PartType.STEM, anchorNode(stemG, 10, 4, 0));

        Group leafG = parts.get(PartType.LEAF);
        for (int tier = 0; tier < 5; tier++) {
            double y = 38 - tier * 17;
            double rot = (tier % 2 == 0) ? 0 : 90;
            for (int side = 0; side < 2; side++) {
                Group leaf = createOrganicLeaf(26, 15, leafMat, stemMat);
                leaf.setTranslateY(y);
                leaf.getTransforms().addAll(
                        new Rotate(rot + side * 180, Rotate.Y_AXIS),
                        new Rotate(-14, Rotate.Z_AXIS)
                );
                leafG.getChildren().add(leaf);
            }
        }
        anchors.put(PartType.LEAF, anchorNode(leafG, 26, 10, 0));

        Group flowerG = parts.get(PartType.FLOWER);
        Cylinder racemeAxis = new Cylinder(2.2, 52);
        racemeAxis.setMaterial(stemMat);
        racemeAxis.setTranslateY(-82);
        flowerG.getChildren().add(racemeAxis);
        for (int whorl = 0; whorl < 5; whorl++) {
            double y = -60 - whorl * 10;
            for (int k = 0; k < 6; k++) {
                double ang = k * 60.0 + whorl * 15;
                Sphere floret = new Sphere(3.8);
                floret.setMaterial(flowerMat);
                floret.setTranslateX(Math.cos(Math.toRadians(ang)) * 6.5);
                floret.setTranslateZ(Math.sin(Math.toRadians(ang)) * 6.5);
                floret.setTranslateY(y);
                flowerG.getChildren().add(floret);
            }
        }
        anchors.put(PartType.FLOWER, anchorNode(flowerG, 0, -104, 0));

        Group fruitG = parts.get(PartType.FRUIT);
        for (int i = 0; i < 4; i++) {
            Sphere calyx = new Sphere(3.6);
            calyx.setMaterial(nutletMat);
            calyx.setTranslateX((i % 2 == 0 ? 1 : -1) * 7.5);
            calyx.setTranslateY(-46 - i * 4.5);
            fruitG.getChildren().add(calyx);
        }
        anchors.put(PartType.FRUIT, anchorNode(fruitG, -18, -54, 0));

        Group seedG = parts.get(PartType.SEED);
        for (int i = 0; i < 4; i++) {
            Sphere nutlet = new Sphere(2.3);
            nutlet.setMaterial(seedMat);
            nutlet.setTranslateX(9.5 + i * 2.4);
            nutlet.setTranslateY(-46);
            nutlet.setTranslateZ(5.5);
            seedG.getChildren().add(nutlet);
        }
        anchors.put(PartType.SEED, anchorNode(seedG, 18, -42, 8));

        return assembleNormalized(parts, anchors);
    }

    private static Plant3DAssembly buildMango() {
        Map<PartType, Group> parts = initPartGroups();
        Map<PartType, Node> anchors = new EnumMap<>(PartType.class);

        PhongMaterial rootMat = cachedMat("#6D4C41", "#3E2723", 54);
        PhongMaterial trunkMat = cachedMat("#5D4037", "#2B1B17", 54);
        PhongMaterial leafMat = cachedMat("#2E7D32", "#144A19", 34);
        PhongMaterial flowerMat = cachedMat("#FFB300", "#8D6E00", 28);
        PhongMaterial fruitMat = cachedMat("#F57C00", "#8C3B00", 26);
        PhongMaterial seedMat = cachedMat("#8D6E63", "#4E342E", 44);

        Group rootG = parts.get(PartType.ROOT);
        addTaprootSystem(rootG, rootMat, 54, 7.6, 58);
        anchors.put(PartType.ROOT, anchorNode(rootG, 0, 94, 0));

        Group stemG = parts.get(PartType.STEM);
        Cylinder trunk = new Cylinder(9.2, 114);
        trunk.setMaterial(trunkMat);
        trunk.setTranslateY(5);
        stemG.getChildren().add(trunk);
        for (int i = 0; i < 4; i++) {
            Cylinder branch = new Cylinder(4.3, 46);
            branch.setMaterial(trunkMat);
            branch.setTranslateY(-42);
            branch.getTransforms().addAll(new Rotate(i * 90 + 25, Rotate.Y_AXIS), new Rotate(48, Rotate.Z_AXIS));
            branch.setTranslateX(Math.cos(Math.toRadians(i * 90 + 25)) * 14);
            branch.setTranslateZ(Math.sin(Math.toRadians(i * 90 + 25)) * 14);
            stemG.getChildren().add(branch);
        }
        anchors.put(PartType.STEM, anchorNode(stemG, 15, 10, 0));

        Group leafG = parts.get(PartType.LEAF);
        for (int i = 0; i < 14; i++) {
            double ang = i * 25.7;
            double y = -52 - (i % 3) * 11;
            Group leaf = createOrganicLeaf(31, 11.0, leafMat, trunkMat);
            leaf.setTranslateY(y);
            leaf.getTransforms().addAll(new Rotate(ang, Rotate.Y_AXIS), new Rotate(14, Rotate.Z_AXIS));
            leaf.setTranslateX(Math.cos(Math.toRadians(ang)) * 12);
            leaf.setTranslateZ(Math.sin(Math.toRadians(ang)) * 12);
            leafG.getChildren().add(leaf);
        }
        anchors.put(PartType.LEAF, anchorNode(leafG, 34, -60, 0));

        Group flowerG = parts.get(PartType.FLOWER);
        for (int i = 0; i < 10; i++) {
            Sphere blossom = new Sphere(3.5);
            blossom.setMaterial(flowerMat);
            blossom.setTranslateX(-11 + (i % 4) * 7.0);
            blossom.setTranslateY(-82 - (i / 4) * 7.0);
            blossom.setTranslateZ((i % 2 == 0 ? 1 : -1) * 5.5);
            flowerG.getChildren().add(blossom);
        }
        anchors.put(PartType.FLOWER, anchorNode(flowerG, 0, -94, 0));

        Group fruitG = parts.get(PartType.FRUIT);
        for (int i = 0; i < 3; i++) {
            double ang = i * 120.0;
            Sphere mango = new Sphere(11.5);
            mango.setScaleY(1.42);
            mango.setScaleX(0.96);
            mango.setMaterial(fruitMat);
            mango.setTranslateX(Math.cos(Math.toRadians(ang)) * 25);
            mango.setTranslateZ(Math.sin(Math.toRadians(ang)) * 25);
            mango.setTranslateY(-30);
            fruitG.getChildren().add(mango);
        }
        anchors.put(PartType.FRUIT, anchorNode(fruitG, 32, -38, 0));

        Group seedG = parts.get(PartType.SEED);
        Sphere stone = new Sphere(6.8);
        stone.setScaleY(1.4);
        stone.setScaleZ(0.55);
        stone.setMaterial(seedMat);
        stone.setTranslateX(25);
        stone.setTranslateY(-30);
        stone.setTranslateZ(12.5);
        seedG.getChildren().add(stone);
        anchors.put(PartType.SEED, anchorNode(seedG, 32, -16, 15));

        return assembleNormalized(parts, anchors);
    }

    private static Plant3DAssembly buildNeem() {
        Map<PartType, Group> parts = initPartGroups();
        Map<PartType, Node> anchors = new EnumMap<>(PartType.class);

        PhongMaterial rootMat = cachedMat("#6D4C41", "#3E2723", 54);
        PhongMaterial trunkMat = cachedMat("#4E342E", "#261A17", 54);
        PhongMaterial leafMat = cachedMat("#388E3C", "#1B5E20", 34);
        PhongMaterial flowerMat = cachedMat("#FBC02D", "#8D6E00", 28);
        PhongMaterial fruitMat = cachedMat("#689F38", "#33691E", 30);
        PhongMaterial seedMat = cachedMat("#795548", "#3E2723", 46);

        Group rootG = parts.get(PartType.ROOT);
        addTaprootSystem(rootG, rootMat, 54, 6.8, 58);
        anchors.put(PartType.ROOT, anchorNode(rootG, 0, 94, 0));

        Group stemG = parts.get(PartType.STEM);
        Cylinder trunk = new Cylinder(8.2, 118);
        trunk.setMaterial(trunkMat);
        trunk.setTranslateY(4);
        stemG.getChildren().add(trunk);
        for (int i = 0; i < 5; i++) {
            Cylinder b = new Cylinder(3.5, 44);
            b.setMaterial(trunkMat);
            b.setTranslateY(-44);
            b.getTransforms().addAll(new Rotate(i * 72, Rotate.Y_AXIS), new Rotate(52, Rotate.Z_AXIS));
            b.setTranslateX(Math.cos(Math.toRadians(i * 72)) * 13);
            b.setTranslateZ(Math.sin(Math.toRadians(i * 72)) * 13);
            stemG.getChildren().add(b);
        }
        anchors.put(PartType.STEM, anchorNode(stemG, 13, 8, 0));

        Group leafG = parts.get(PartType.LEAF);
        for (int b = 0; b < 5; b++) {
            double yaw = b * 72.0;
            for (int pair = 0; pair < 4; pair++) {
                for (int side = -1; side <= 1; side += 2) {
                    Group leaflet = createOrganicLeaf(17.5, 7.2, leafMat, trunkMat);
                    leaflet.setTranslateY(-54 - pair * 5.5);
                    leaflet.getTransforms().addAll(
                            new Rotate(yaw + side * 35, Rotate.Y_AXIS),
                            new Rotate(-8, Rotate.Z_AXIS)
                    );
                    leaflet.setTranslateX(Math.cos(Math.toRadians(yaw)) * (13 + pair * 7));
                    leaflet.setTranslateZ(Math.sin(Math.toRadians(yaw)) * (13 + pair * 7));
                    leafG.getChildren().add(leaflet);
                }
            }
        }
        anchors.put(PartType.LEAF, anchorNode(leafG, 34, -62, 0));

        Group flowerG = parts.get(PartType.FLOWER);
        for (int i = 0; i < 12; i++) {
            Sphere star = new Sphere(3.2);
            star.setMaterial(flowerMat);
            star.setTranslateX(-14 + (i % 4) * 9.5);
            star.setTranslateY(-80 - (i / 4) * 7.5);
            star.setTranslateZ((i % 2 == 0 ? 1 : -1) * 7.5);
            flowerG.getChildren().add(star);
        }
        anchors.put(PartType.FLOWER, anchorNode(flowerG, 0, -92, 0));

        Group fruitG = parts.get(PartType.FRUIT);
        for (int i = 0; i < 5; i++) {
            Sphere drupe = new Sphere(5.2);
            drupe.setScaleY(1.35);
            drupe.setMaterial(fruitMat);
            drupe.setTranslateX(-20 + i * 10);
            drupe.setTranslateY(-38 - (i % 2) * 6);
            drupe.setTranslateZ(10);
            fruitG.getChildren().add(drupe);
        }
        anchors.put(PartType.FRUIT, anchorNode(fruitG, -24, -42, 12));

        Group seedG = parts.get(PartType.SEED);
        for (int i = 0; i < 3; i++) {
            Sphere kernel = new Sphere(3.1);
            kernel.setScaleY(1.3);
            kernel.setMaterial(seedMat);
            kernel.setTranslateX(-11 + i * 5.8);
            kernel.setTranslateY(-38);
            kernel.setTranslateZ(17);
            seedG.getChildren().add(kernel);
        }
        anchors.put(PartType.SEED, anchorNode(seedG, 18, -36, 20));

        return assembleNormalized(parts, anchors);
    }

    private static Plant3DAssembly buildGenericBotanical(String ref) {
        Plant3DAssembly base = buildHibiscus();
        int hash = Math.abs(ref.hashCode());
        Color customColor = Color.hsb((hash % 300) + 20, 0.78, 0.85);
        PhongMaterial customMat = new PhongMaterial(customColor);
        customMat.setSpecularColor(customColor.darker());
        customMat.setSpecularPower(32);
        applyMaterialRecursively(base.getPartGroups().get(PartType.FLOWER), customMat);
        return base;
    }

    private static void applyMaterialRecursively(Group group, PhongMaterial mat) {
        for (Node n : group.getChildren()) {
            if (n instanceof Shape3D shape) {
                shape.setMaterial(mat);
            } else if (n instanceof Group childGroup) {
                applyMaterialRecursively(childGroup, mat);
            }
        }
    }

    private static Map<PartType, Group> initPartGroups() {
        Map<PartType, Group> map = new EnumMap<>(PartType.class);
        for (PartType type : PartType.values()) {
            Group g = new Group();
            g.setUserData(type);
            map.put(type, g);
        }
        return map;
    }

    /**
     * Assembles all 6 part groups, centers their combined bounding box at (0,0,0),
     * and scales uniformly so the entire plant cleanly fits inside TARGET_MAX_EXTENT.
     */
    private static Plant3DAssembly assembleNormalized(Map<PartType, Group> parts, Map<PartType, Node> anchors) {
        Group inner = new Group();
        for (PartType type : PartType.values()) {
            Group g = parts.get(type);
            tagNodesWithPartType(g, type);
            inner.getChildren().add(g);
        }

        Bounds b = inner.getBoundsInLocal();
        double cx = (b.getMinX() + b.getMaxX()) / 2.0;
        double cy = (b.getMinY() + b.getMaxY()) / 2.0;
        double cz = (b.getMinZ() + b.getMaxZ()) / 2.0;
        double maxDim = Math.max(1.0, Math.max(b.getWidth(), Math.max(b.getHeight(), b.getDepth())));
        double scale = TARGET_MAX_EXTENT / maxDim;

        Group rootGroup = new Group(inner);
        inner.getTransforms().addAll(
                new Scale(scale, scale, scale),
                new Translate(-cx, -cy, -cz)
        );

        Bounds normBounds = rootGroup.getBoundsInParent();
        double radius = 0.5 * Math.hypot(normBounds.getWidth(), Math.hypot(normBounds.getHeight(), normBounds.getDepth()));
        return new Plant3DAssembly(
                rootGroup, parts, anchors, Math.max(105.0, radius),
                normBounds.getWidth(), normBounds.getHeight(), normBounds.getDepth()
        );
    }

    private static void tagNodesWithPartType(Node node, PartType type) {
        node.setUserData(type);
        if (node instanceof Group g) {
            for (Node child : g.getChildren()) {
                tagNodesWithPartType(child, type);
            }
        }
    }

    private static void addTaprootSystem(Group rootG, PhongMaterial mat, double depth, double topRadius, double startY) {
        Sphere crown = new Sphere(topRadius * 1.15);
        crown.setScaleY(0.75);
        crown.setMaterial(mat);
        crown.setTranslateY(startY + 2.0);
        rootG.getChildren().add(crown);

        Cylinder tap = new Cylinder(topRadius * 0.85, depth);
        tap.setMaterial(mat);
        tap.setTranslateY(startY + depth / 2.0);
        rootG.getChildren().add(tap);

        Sphere tapTip = new Sphere(topRadius * 0.72);
        tapTip.setScaleY(1.8);
        tapTip.setMaterial(mat);
        tapTip.setTranslateY(startY + depth);
        rootG.getChildren().add(tapTip);

        for (int i = 0; i < 8; i++) {
            double y = startY + 6 + (i * depth * 0.10);
            double yaw = i * 65.0;
            Cylinder lat = new Cylinder(1.9, 28);
            lat.setMaterial(mat);
            lat.setTranslateY(y);
            lat.getTransforms().addAll(new Rotate(yaw, Rotate.Y_AXIS), new Rotate(56, Rotate.Z_AXIS));
            lat.setTranslateX(Math.cos(Math.toRadians(yaw)) * 11);
            lat.setTranslateZ(Math.sin(Math.toRadians(yaw)) * 11);
            rootG.getChildren().add(lat);
        }
    }

    private static void addBranchingRootSystem(Group rootG, PhongMaterial mat, double length, int count, double startY) {
        Sphere crown = new Sphere(5.2);
        crown.setScaleY(0.75);
        crown.setMaterial(mat);
        crown.setTranslateY(startY + 2.0);
        rootG.getChildren().add(crown);

        for (int i = 0; i < count; i++) {
            double yaw = i * (360.0 / count);
            double tilt = 30 + (i % 3) * 9;
            Cylinder strand = new Cylinder(2.1, length);
            strand.setMaterial(mat);
            strand.setTranslateY(startY + length * 0.36);
            strand.getTransforms().addAll(new Rotate(yaw, Rotate.Y_AXIS), new Rotate(tilt, Rotate.Z_AXIS));
            strand.setTranslateX(Math.cos(Math.toRadians(yaw)) * 9.5);
            strand.setTranslateZ(Math.sin(Math.toRadians(yaw)) * 9.5);
            rootG.getChildren().add(strand);
        }
    }

    private static Node anchorNode(Group group, double x, double y, double z) {
        Sphere anchor = new Sphere(0.05);
        anchor.setVisible(false);
        anchor.setMouseTransparent(true);
        anchor.setTranslateX(x);
        anchor.setTranslateY(y);
        anchor.setTranslateZ(z);
        group.getChildren().add(anchor);
        return anchor;
    }

    private static PhongMaterial cachedMat(String diffuseHex, String specularHex, double specularPower) {
        String key = diffuseHex + "|" + specularHex + "|" + specularPower;
        return MATERIAL_CACHE.computeIfAbsent(key, k -> {
            PhongMaterial m = new PhongMaterial(Color.web(diffuseHex));
            m.setSpecularColor(Color.web(specularHex));
            m.setSpecularPower(specularPower);
            return m;
        });
    }

    /**
     * Smooth, artifact-free solid 3D botanical leaf built with scaled ellipsoid blade + petiole.
     */
    private static Group createOrganicLeaf(double length, double width, PhongMaterial leafMat, PhongMaterial stemMat) {
        Group g = new Group();
        Cylinder petiole = new Cylinder(1.1, length * 0.28);
        petiole.setMaterial(stemMat);
        petiole.setRotationAxis(Rotate.Z_AXIS);
        petiole.setRotate(90);
        petiole.setTranslateX(length * 0.14);

        Sphere blade = new Sphere(width * 0.52);
        blade.setScaleX((length * 0.44) / Math.max(1.0, width * 0.52));
        blade.setScaleY(0.18);
        blade.setScaleZ(1.0);
        blade.setMaterial(leafMat);
        blade.setTranslateX(length * 0.62);

        g.getChildren().addAll(petiole, blade);
        return g;
    }

    /**
     * Smooth, artifact-free solid 3D petal extending upward along -Y from the floral receptacle.
     */
    private static Group createOrganicPetal(double length, double width, PhongMaterial petalMat) {
        Group g = new Group();
        Sphere petal = new Sphere(width * 0.5);
        petal.setScaleY((length * 0.52) / Math.max(1.0, width * 0.5));
        petal.setScaleZ(0.22);
        petal.setMaterial(petalMat);
        petal.setTranslateY(-length * 0.52);
        g.getChildren().add(petal);
        return g;
    }
}
