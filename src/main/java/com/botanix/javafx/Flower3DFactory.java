package com.botanix.javafx;

import com.botanix.models.FlowerModel;
import javafx.geometry.Bounds;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.Shape3D;
import javafx.scene.shape.Sphere;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Procedural JavaFX 3D flower factory with cached shared TriangleMesh prototypes and PhongMaterials.
 * Builds 10 distinct botanical flower species (Hibiscus, Rose, Sunflower, Lotus, Tulip,
 * Jasmine, Orchid, Marigold, Lily, Daisy), each complete with stem, green leaves, petals,
 * and flower center, without regenerating heavy mesh or material allocations per placement.
 */
public final class Flower3DFactory {

    public static final double TARGET_HEIGHT = 132.0;

    private static final Map<String, PhongMaterial> MATERIAL_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, TriangleMesh> MESH_CACHE = new ConcurrentHashMap<>();

    private Flower3DFactory() {
    }

    /**
     * Acquires a lightweight renderable 3D flower assembly backed by cached meshes and materials.
     */
    public static Group createFlowerNode(FlowerModel flower) {
        String id = (flower == null || flower.getId() == null) ? "hibiscus" : flower.getId().trim().toLowerCase();
        return createFlowerNodeById(id);
    }

    public static Group createFlowerNodeById(String flowerId) {
        String id = flowerId == null ? "hibiscus" : flowerId.trim().toLowerCase();
        Group raw = switch (id) {
            case "hibiscus" -> buildHibiscus();
            case "rose" -> buildRose();
            case "sunflower" -> buildSunflower();
            case "lotus" -> buildLotus();
            case "tulip" -> buildTulip();
            case "jasmine" -> buildJasmine();
            case "orchid" -> buildOrchid();
            case "marigold" -> buildMarigold();
            case "lily" -> buildLily();
            case "daisy" -> buildDaisy();
            default -> buildHibiscus();
        };
        return normalizeFlower(raw, id);
    }

    /**
     * Releases child scene-graph references cleanly when a placed flower is removed from the AR scene.
     */
    public static void disposeFlowerNode(Node node) {
        if (node == null) {
            return;
        }
        node.setUserData(null);
        if (node instanceof Shape3D shape) {
            shape.setMaterial(null);
            if (shape instanceof MeshView mv) {
                mv.setMesh(null);
            }
        } else if (node instanceof Group group) {
            for (Node child : group.getChildren()) {
                disposeFlowerNode(child);
            }
            group.getChildren().clear();
        }
    }

    /**
     * Normalizes height to TARGET_HEIGHT with stem bottom near y = +32 and blossom top near y = -100,
     * so AR markers naturally anchor the lower stem base while blossoms rise cleanly above the marker.
     */
    private static Group normalizeFlower(Group inner, String id) {
        Bounds b = inner.getBoundsInLocal();
        double cx = (b.getMinX() + b.getMaxX()) / 2.0;
        double cz = (b.getMinZ() + b.getMaxZ()) / 2.0;
        double h = Math.max(1.0, b.getHeight());
        double scale = TARGET_HEIGHT / h;

        // Place stem base roughly at +32 in local container coordinates
        double targetBaseOffsetY = 32.0 / scale;
        inner.getTransforms().addAll(
                new Scale(scale, scale, scale),
                new Translate(-cx, targetBaseOffsetY - b.getMaxY(), -cz)
        );

        Group root = new Group(inner);
        root.setUserData(id);
        return root;
    }

    private static Group buildHibiscus() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group petals = partGroup("petals");
        Group center = partGroup("center");

        PhongMaterial stemMat = mat("#27632A", "#133616", 42);
        PhongMaterial leafMat = mat("#3D9B45", "#1B5E20", 34);
        PhongMaterial petalMat = mat("#E91E63", "#880E4F", 28);
        PhongMaterial centerMat = mat("#FFC107", "#997000", 24);

        addStemWithCalyx(stem, stemMat, 4.2, 86, -42, 7.5);
        addOppositeLeaves(leaves, leafMat, stemMat, 26, 15, -6, 18);

        Group head = angledHead(-46, 36);
        TriangleMesh cupped = getCuppedPetalMesh(28, 22, 5.5);
        for (int i = 0; i < 5; i++) {
            MeshView p = meshView(cupped, petalMat);
            p.getTransforms().addAll(new Rotate(i * 72.0, Rotate.Z_AXIS), new Rotate(26, Rotate.X_AXIS));
            petals.getChildren().add(p);
        }
        // Group petals + center inside head so blossom tilts cohesively
        head.getChildren().addAll(petals, center);

        Sphere disc = new Sphere(7.2);
        disc.setScaleZ(0.45);
        disc.setMaterial(centerMat);
        disc.setTranslateZ(-3);

        Cylinder column = new Cylinder(1.9, 25);
        column.setMaterial(petalMat);
        column.setRotationAxis(Rotate.X_AXIS);
        column.setRotate(90);
        column.setTranslateZ(-14);
        center.getChildren().addAll(disc, column);

        for (int i = 0; i < 9; i++) {
            double ang = Math.toRadians(i * 40.0);
            Sphere anther = new Sphere(2.2);
            anther.setMaterial(centerMat);
            anther.setTranslateX(Math.cos(ang) * 4.5);
            anther.setTranslateY(Math.sin(ang) * 4.5);
            anther.setTranslateZ(-21 - (i % 3) * 2.2);
            center.getChildren().add(anther);
        }

        return assembleFlower(stem, leaves, head);
    }

    private static Group buildRose() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group petals = partGroup("petals");
        Group center = partGroup("center");

        PhongMaterial stemMat = mat("#2E7D32", "#144A19", 40);
        PhongMaterial thornMat = mat("#795548", "#3E2723", 46);
        PhongMaterial leafMat = mat("#388E3C", "#1B5E20", 34);
        PhongMaterial outerPetalMat = mat("#D81B60", "#7B1037", 28);
        PhongMaterial innerPetalMat = mat("#AD1457", "#560027", 28);
        PhongMaterial centerMat = mat("#FFB300", "#8D6E00", 24);

        addStemWithCalyx(stem, stemMat, 3.6, 84, -42, 8.2);
        for (int i = 0; i < 5; i++) {
            Cylinder thorn = new Cylinder(1.0, 6.2);
            thorn.setMaterial(thornMat);
            thorn.setTranslateY(28 - i * 13);
            double ang = i * 95.0;
            thorn.getTransforms().addAll(new Rotate(ang, Rotate.Y_AXIS), new Rotate(58, Rotate.Z_AXIS));
            thorn.setTranslateX(Math.cos(Math.toRadians(ang)) * 4.2);
            thorn.setTranslateZ(Math.sin(Math.toRadians(ang)) * 4.2);
            stem.getChildren().add(thorn);
        }

        addOppositeLeaves(leaves, leafMat, stemMat, 22, 12, -2, 22);
        addOppositeLeaves(leaves, leafMat, stemMat, 19, 11, 20, -14);

        Group head = angledHead(-48, 28);
        TriangleMesh rosePetal = getCuppedPetalMesh(22, 18, 7.2);
        for (int ring = 0; ring < 3; ring++) {
            int count = 5 + ring * 2;
            double tilt = 16 + ring * 18;
            double radius = 3.5 + ring * 4.2;
            PhongMaterial pm = (ring == 0) ? innerPetalMat : outerPetalMat;
            for (int i = 0; i < count; i++) {
                double deg = i * (360.0 / count) + ring * 24;
                MeshView mv = meshView(rosePetal, pm);
                double scale = 0.65 + ring * 0.22;
                mv.setScaleX(scale);
                mv.setScaleY(scale);
                mv.getTransforms().addAll(
                        new Rotate(deg, Rotate.Z_AXIS),
                        new Rotate(tilt, Rotate.X_AXIS),
                        new Translate(0, -radius, 0)
                );
                petals.getChildren().add(mv);
            }
        }
        Sphere coreStamen = new Sphere(4.2);
        coreStamen.setMaterial(centerMat);
        coreStamen.setTranslateZ(-6);
        center.getChildren().add(coreStamen);

        head.getChildren().addAll(petals, center);
        return assembleFlower(stem, leaves, head);
    }

    private static Group buildSunflower() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group petals = partGroup("petals");
        Group center = partGroup("center");

        PhongMaterial stemMat = mat("#2E7D32", "#1B5E20", 40);
        PhongMaterial leafMat = mat("#43A047", "#1B5E20", 34);
        PhongMaterial petalMat = mat("#FFB300", "#8D6E00", 28);
        PhongMaterial discMat = mat("#4E342E", "#261A17", 54);
        PhongMaterial seedRingMat = mat("#795548", "#3E2723", 46);

        addStemWithCalyx(stem, stemMat, 4.8, 86, -40, 8.0);
        addOppositeLeaves(leaves, leafMat, stemMat, 28, 17, 2, 16);

        Group head = angledHead(-48, 28);
        TriangleMesh ray = getPointedTepalMesh(25, 8.5, 2.0);
        for (int i = 0; i < 20; i++) {
            MeshView p = meshView(ray, petalMat);
            p.getTransforms().addAll(
                    new Rotate(i * 18.0, Rotate.Z_AXIS),
                    new Rotate((i % 2 == 0) ? 8 : 15, Rotate.X_AXIS),
                    new Translate(0, -10, 0)
            );
            petals.getChildren().add(p);
        }

        Cylinder disc = new Cylinder(15.5, 6.5);
        disc.setMaterial(discMat);
        disc.setRotationAxis(Rotate.X_AXIS);
        disc.setRotate(90);

        Cylinder inner = new Cylinder(10.5, 7.6);
        inner.setMaterial(seedRingMat);
        inner.setRotationAxis(Rotate.X_AXIS);
        inner.setRotate(90);
        inner.setTranslateZ(-1.2);
        center.getChildren().addAll(disc, inner);

        head.getChildren().addAll(petals, center);
        return assembleFlower(stem, leaves, head);
    }

    private static Group buildLotus() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group petals = partGroup("petals");
        Group center = partGroup("center");

        PhongMaterial stemMat = mat("#2E7D32", "#1B5E20", 40);
        PhongMaterial padMat = mat("#388E3C", "#144A19", 34);
        PhongMaterial outerPetal = mat("#EC407A", "#880E4F", 28);
        PhongMaterial innerPetal = mat("#F48FB1", "#AD1457", 28);
        PhongMaterial podMat = mat("#FDD835", "#997000", 30);
        PhongMaterial seedMat = mat("#5D4037", "#2B1B17", 48);

        addStemWithCalyx(stem, stemMat, 3.8, 82, -38, 7.0);

        // Iconic floating rounded lotus lily pad near base
        Cylinder lilyPad = new Cylinder(24, 2.2);
        lilyPad.setMaterial(padMat);
        lilyPad.setTranslateY(34);
        lilyPad.setTranslateX(8);
        lilyPad.setRotationAxis(Rotate.X_AXIS);
        lilyPad.setRotate(14);
        leaves.getChildren().add(lilyPad);

        Group head = angledHead(-42, 26);
        TriangleMesh lotusCup = getCuppedPetalMesh(26, 14, 7.5);
        for (int i = 0; i < 8; i++) {
            MeshView p = meshView(lotusCup, outerPetal);
            p.getTransforms().addAll(new Rotate(i * 45.0, Rotate.Z_AXIS), new Rotate(48, Rotate.X_AXIS));
            petals.getChildren().add(p);
        }
        for (int i = 0; i < 6; i++) {
            MeshView p = meshView(lotusCup, innerPetal);
            p.setScaleX(0.82);
            p.setScaleY(0.84);
            p.getTransforms().addAll(new Rotate(i * 60.0 + 22, Rotate.Z_AXIS), new Rotate(26, Rotate.X_AXIS));
            petals.getChildren().add(p);
        }

        // Flat-topped golden lotus seed pod receptacle
        Cylinder seedPod = new Cylinder(9.5, 10.0);
        seedPod.setMaterial(podMat);
        seedPod.setRotationAxis(Rotate.X_AXIS);
        seedPod.setRotate(90);
        seedPod.setTranslateZ(-5.0);
        center.getChildren().add(seedPod);
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(i * 60.0);
            Sphere seedHole = new Sphere(1.6);
            seedHole.setMaterial(seedMat);
            seedHole.setTranslateX(Math.cos(ang) * 4.8);
            seedHole.setTranslateY(Math.sin(ang) * 4.8);
            seedHole.setTranslateZ(-10.0);
            center.getChildren().add(seedHole);
        }

        head.getChildren().addAll(petals, center);
        return assembleFlower(stem, leaves, head);
    }

    private static Group buildTulip() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group petals = partGroup("petals");
        Group center = partGroup("center");

        PhongMaterial stemMat = mat("#43A047", "#1B5E20", 38);
        PhongMaterial leafMat = mat("#2E7D32", "#144A19", 34);
        PhongMaterial petalMat = mat("#E53935", "#8E1A17", 28);
        PhongMaterial petalBaseMat = mat("#FF7043", "#BF360C", 28);
        PhongMaterial centerMat = mat("#FFB300", "#8D6E00", 26);

        addStemWithCalyx(stem, stemMat, 3.8, 86, -34, 5.5);

        // Two tall upright sheathing strap leaves
        TriangleMesh strapLeaf = getPointedTepalMesh(46, 12, 4.0);
        for (int side = -1; side <= 1; side += 2) {
            MeshView blade = meshView(strapLeaf, leafMat);
            blade.setTranslateY(30);
            blade.getTransforms().addAll(
                    new Rotate(side * 22, Rotate.Z_AXIS),
                    new Rotate(side == 1 ? -14 : 18, Rotate.Y_AXIS)
            );
            leaves.getChildren().add(blade);
        }

        // Upright goblet chalice
        Group head = angledHead(-38, 16);
        TriangleMesh gobletPetal = getCuppedPetalMesh(30, 18, 9.0);
        for (int i = 0; i < 6; i++) {
            PhongMaterial pm = (i % 2 == 0) ? petalMat : petalBaseMat;
            MeshView p = meshView(gobletPetal, pm);
            p.getTransforms().addAll(
                    new Rotate(i * 60.0, Rotate.Z_AXIS),
                    new Rotate(i % 2 == 0 ? 18 : 24, Rotate.X_AXIS),
                    new Translate(0, -3.0, 0)
            );
            petals.getChildren().add(p);
        }

        Cylinder pistil = new Cylinder(2.5, 16);
        pistil.setMaterial(centerMat);
        pistil.setRotationAxis(Rotate.X_AXIS);
        pistil.setRotate(90);
        pistil.setTranslateZ(-9);
        center.getChildren().add(pistil);

        head.getChildren().addAll(petals, center);
        return assembleFlower(stem, leaves, head);
    }

    private static Group buildJasmine() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group blossoms = new Group();

        PhongMaterial stemMat = mat("#2E7D32", "#144A19", 40);
        PhongMaterial leafMat = mat("#388E3C", "#1B5E20", 34);
        PhongMaterial petalMat = mat("#F5F5F5", "#B0BEC5", 34);
        PhongMaterial throatMat = mat("#FFC107", "#997000", 26);

        addStemWithCalyx(stem, stemMat, 3.2, 82, -32, 4.5);
        addOppositeLeaves(leaves, leafMat, stemMat, 22, 12, 8, 16);

        // Cluster of 3 starry 5-petal white jasmine blooms
        TriangleMesh starPetal = getPointedTepalMesh(16, 6.2, 1.5);
        double[][] offsets = {{0, -48, 0, 28}, {-16, -34, -8, 34}, {16, -36, -6, 30}};
        for (double[] off : offsets) {
            Cylinder pedicel = new Cylinder(1.5, 16);
            pedicel.setMaterial(stemMat);
            pedicel.setTranslateX(off[0] * 0.5);
            pedicel.setTranslateY((off[1] - 30) * 0.5);
            stem.getChildren().add(pedicel);

            Group floret = angledHead(off[1], off[3]);
            floret.setTranslateX(off[0]);
            floret.setTranslateZ(off[2]);

            Group petals = partGroup("petals");
            for (int i = 0; i < 6; i++) {
                MeshView p = meshView(starPetal, petalMat);
                p.getTransforms().addAll(new Rotate(i * 60.0, Rotate.Z_AXIS), new Rotate(14, Rotate.X_AXIS));
                petals.getChildren().add(p);
            }
            Group center = partGroup("center");
            Sphere eye = new Sphere(4.2);
            eye.setMaterial(throatMat);
            eye.setTranslateZ(-2);
            center.getChildren().add(eye);

            floret.getChildren().addAll(petals, center);
            blossoms.getChildren().add(floret);
        }

        return assembleFlower(stem, leaves, blossoms);
    }

    private static Group buildOrchid() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group petals = partGroup("petals");
        Group center = partGroup("center");

        PhongMaterial stemMat = mat("#2E7D32", "#144A19", 40);
        PhongMaterial leafMat = mat("#1B5E20", "#0D3B12", 36);
        PhongMaterial wingMat = mat("#9C27B0", "#4A148C", 28);
        PhongMaterial sepalMat = mat("#BA68C8", "#6A1B9A", 28);
        PhongMaterial lipMat = mat("#E91E63", "#880E4F", 26);
        PhongMaterial goldMat = mat("#FFD54F", "#B28704", 24);

        addStemWithCalyx(stem, stemMat, 3.4, 86, -42, 4.5);

        // Broad basal orchid leaves near stem base
        TriangleMesh broadLeaf = getCuppedPetalMesh(30, 16, 4.0);
        for (int side = -1; side <= 1; side += 2) {
            MeshView l = meshView(broadLeaf, leafMat);
            l.setTranslateY(30);
            l.getTransforms().addAll(new Rotate(side * 65, Rotate.Z_AXIS), new Rotate(25, Rotate.X_AXIS));
            leaves.getChildren().add(l);
        }

        Group head = angledHead(-44, 34);
        TriangleMesh wingMesh = getCuppedPetalMesh(24, 20, 4.5);
        TriangleMesh sepalMesh = getPointedTepalMesh(22, 11, 2.5);

        // Dorsal sepal (top)
        MeshView dorsal = meshView(sepalMesh, sepalMat);
        petals.getChildren().add(dorsal);

        // 2 wide lateral moth wings
        for (int side = -1; side <= 1; side += 2) {
            MeshView wing = meshView(wingMesh, wingMat);
            wing.getTransforms().addAll(new Rotate(side * 78, Rotate.Z_AXIS), new Rotate(10, Rotate.X_AXIS));
            petals.getChildren().add(wing);

            MeshView lowerSepal = meshView(sepalMesh, sepalMat);
            lowerSepal.getTransforms().addAll(new Rotate(side * 145, Rotate.Z_AXIS), new Rotate(12, Rotate.X_AXIS));
            petals.getChildren().add(lowerSepal);
        }

        // Distinctive ruffled magenta labellum (lip) & golden column center
        MeshView lip = meshView(getRuffledPetalMesh(16, 15), lipMat);
        lip.getTransforms().addAll(new Rotate(180, Rotate.Z_AXIS), new Rotate(-28, Rotate.X_AXIS), new Translate(0, 2, -5));
        Sphere column = new Sphere(4.5);
        column.setMaterial(goldMat);
        column.setTranslateZ(-5);
        center.getChildren().addAll(lip, column);

        head.getChildren().addAll(petals, center);
        return assembleFlower(stem, leaves, head);
    }

    private static Group buildMarigold() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group petals = partGroup("petals");
        Group center = partGroup("center");

        PhongMaterial stemMat = mat("#2E7D32", "#144A19", 40);
        PhongMaterial leafMat = mat("#388E3C", "#1B5E20", 34);
        PhongMaterial orangeMat = mat("#FF6D00", "#A63D00", 30);
        PhongMaterial goldMat = mat("#FFA000", "#8D5600", 28);
        PhongMaterial coreMat = mat("#E65100", "#7F2A00", 36);

        addStemWithCalyx(stem, stemMat, 4.0, 84, -40, 8.5);
        addOppositeLeaves(leaves, leafMat, stemMat, 25, 11, 2, 14);
        addOppositeLeaves(leaves, leafMat, stemMat, 21, 10, 20, -18);

        Group head = angledHead(-46, 30);
        TriangleMesh ruffled = getRuffledPetalMesh(18, 12);
        // 3 concentric ruffled tiers forming a lush pom-pom marigold globe
        for (int tier = 0; tier < 3; tier++) {
            int count = 12 - tier * 2;
            double tilt = 42 - tier * 15;
            double zOff = -tier * 3.8;
            double scale = 1.0 - tier * 0.22;
            PhongMaterial pm = (tier % 2 == 0) ? orangeMat : goldMat;
            for (int i = 0; i < count; i++) {
                MeshView p = meshView(ruffled, pm);
                p.setScaleX(scale);
                p.setScaleY(scale);
                p.getTransforms().addAll(
                        new Rotate(i * (360.0 / count) + tier * 14, Rotate.Z_AXIS),
                        new Rotate(tilt, Rotate.X_AXIS),
                        new Translate(0, -3 + tier * 1.2, zOff)
                );
                petals.getChildren().add(p);
            }
        }
        Sphere cushion = new Sphere(6.5);
        cushion.setMaterial(coreMat);
        cushion.setTranslateZ(-10);
        center.getChildren().add(cushion);

        head.getChildren().addAll(petals, center);
        return assembleFlower(stem, leaves, head);
    }

    private static Group buildLily() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group petals = partGroup("petals");
        Group center = partGroup("center");

        PhongMaterial stemMat = mat("#2E7D32", "#144A19", 40);
        PhongMaterial leafMat = mat("#388E3C", "#1B5E20", 34);
        PhongMaterial tepalOuter = mat("#F48FB1", "#AD1457", 28);
        PhongMaterial tepalInner = mat("#EC407A", "#880E4F", 28);
        PhongMaterial stigmaMat = mat("#7CB342", "#33691E", 34);
        PhongMaterial antherMat = mat("#6D4C41", "#3E2723", 46);

        addStemWithCalyx(stem, stemMat, 4.0, 86, -38, 6.0);
        addOppositeLeaves(leaves, leafMat, stemMat, 27, 9, -4, 16);
        addOppositeLeaves(leaves, leafMat, stemMat, 25, 9, 16, -24);

        Group head = angledHead(-44, 34);
        TriangleMesh lilyTepal = getPointedTepalMesh(32, 12, 4.5);
        for (int i = 0; i < 6; i++) {
            PhongMaterial pm = (i % 2 == 0) ? tepalInner : tepalOuter;
            MeshView p = meshView(lilyTepal, pm);
            p.getTransforms().addAll(new Rotate(i * 60.0, Rotate.Z_AXIS), new Rotate(38, Rotate.X_AXIS));
            petals.getChildren().add(p);
        }

        // Protruding central green style + 6 arched stamens topped with brown pollen anthers
        Cylinder style = new Cylinder(1.5, 24);
        style.setMaterial(stigmaMat);
        style.setRotationAxis(Rotate.X_AXIS);
        style.setRotate(90);
        style.setTranslateZ(-13);
        Sphere stigma = new Sphere(2.8);
        stigma.setMaterial(stigmaMat);
        stigma.setTranslateZ(-25);
        center.getChildren().addAll(style, stigma);

        for (int i = 0; i < 6; i++) {
            double ang = i * 60.0 + 30;
            Cylinder filament = new Cylinder(0.9, 19);
            filament.setMaterial(stigmaMat);
            filament.getTransforms().addAll(
                    new Rotate(ang, Rotate.Z_AXIS),
                    new Rotate(72, Rotate.X_AXIS),
                    new Translate(0, 6, -10)
            );
            Sphere anther = new Sphere(2.4);
            anther.setScaleX(1.6);
            anther.setMaterial(antherMat);
            double rad = Math.toRadians(ang);
            anther.setTranslateX(Math.sin(rad) * 7.5);
            anther.setTranslateY(-Math.cos(rad) * 7.5);
            anther.setTranslateZ(-19);
            center.getChildren().addAll(filament, anther);
        }

        head.getChildren().addAll(petals, center);
        return assembleFlower(stem, leaves, head);
    }

    private static Group buildDaisy() {
        Group stem = partGroup("stem");
        Group leaves = partGroup("leaves");
        Group petals = partGroup("petals");
        Group center = partGroup("center");

        PhongMaterial stemMat = mat("#43A047", "#1B5E20", 38);
        PhongMaterial leafMat = mat("#388E3C", "#144A19", 34);
        PhongMaterial petalMat = mat("#F5F5F5", "#B0BEC5", 34);
        PhongMaterial domeMat = mat("#FFD600", "#A68A00", 26);

        addStemWithCalyx(stem, stemMat, 3.2, 86, -42, 6.2);
        addOppositeLeaves(leaves, leafMat, stemMat, 22, 12, 16, 14);

        Group head = angledHead(-48, 32);
        TriangleMesh ray = getPointedTepalMesh(24, 6.5, 1.4);
        for (int i = 0; i < 18; i++) {
            MeshView p = meshView(ray, petalMat);
            p.getTransforms().addAll(
                    new Rotate(i * 20.0, Rotate.Z_AXIS),
                    new Rotate(10, Rotate.X_AXIS),
                    new Translate(0, -6.5, 0)
            );
            petals.getChildren().add(p);
        }
        Sphere sunDome = new Sphere(11.0);
        sunDome.setScaleZ(0.45);
        sunDome.setMaterial(domeMat);
        sunDome.setTranslateZ(-3.0);
        center.getChildren().add(sunDome);

        head.getChildren().addAll(petals, center);
        return assembleFlower(stem, leaves, head);
    }

    private static Group assembleFlower(Group stem, Group leaves, Group head) {
        Group g = new Group(stem, leaves, head);
        return g;
    }

    private static Group partGroup(String role) {
        Group g = new Group();
        g.setUserData(role);
        return g;
    }

    private static Group angledHead(double yPos, double tiltDeg) {
        Group head = new Group();
        head.setTranslateY(yPos);
        head.setRotationAxis(Rotate.X_AXIS);
        head.setRotate(tiltDeg);
        return head;
    }

    private static void addStemWithCalyx(Group stemG, PhongMaterial stemMat,
                                         double radius, double height, double topY, double calyxRadius) {
        Cylinder cyl = new Cylinder(radius, height);
        cyl.setMaterial(stemMat);
        cyl.setTranslateY(topY + height / 2.0);
        Sphere baseCollar = new Sphere(radius * 1.15);
        baseCollar.setScaleY(0.6);
        baseCollar.setMaterial(stemMat);
        baseCollar.setTranslateY(topY + height);
        Sphere calyx = new Sphere(calyxRadius);
        calyx.setScaleY(0.75);
        calyx.setMaterial(stemMat);
        calyx.setTranslateY(topY);
        stemG.getChildren().addAll(cyl, baseCollar, calyx);
    }

    private static void addOppositeLeaves(Group leafG, PhongMaterial leafMat, PhongMaterial stemMat,
                                          double length, double width, double yPos, double yawOffset) {
        TriangleMesh leafMesh = getArchedLeafMesh(length, width);
        for (int side = -1; side <= 1; side += 2) {
            Group pair = new Group();
            Cylinder petiole = new Cylinder(1.1, 7.0);
            petiole.setMaterial(stemMat);
            petiole.setTranslateY(-3.5);
            MeshView blade = meshView(leafMesh, leafMat);
            blade.setTranslateY(-5.5);
            pair.getChildren().addAll(petiole, blade);
            pair.setTranslateY(yPos);
            pair.getTransforms().addAll(
                    new Rotate(yawOffset, Rotate.Y_AXIS),
                    new Rotate(side * 58, Rotate.Z_AXIS),
                    new Rotate(16, Rotate.X_AXIS)
            );
            leafG.getChildren().add(pair);
        }
    }

    private static MeshView meshView(TriangleMesh mesh, PhongMaterial material) {
        MeshView mv = new MeshView(mesh);
        mv.setMaterial(material);
        mv.setCullFace(CullFace.NONE);
        return mv;
    }

    private static PhongMaterial mat(String diffuseHex, String specularHex, double power) {
        String key = diffuseHex + "|" + specularHex + "|" + power;
        return MATERIAL_CACHE.computeIfAbsent(key, k -> {
            PhongMaterial m = new PhongMaterial(Color.web(diffuseHex));
            m.setSpecularColor(Color.web(specularHex));
            m.setSpecularPower(power);
            return m;
        });
    }

    private static TriangleMesh getCuppedPetalMesh(double length, double width, double cupDepth) {
        String key = "cup|" + length + "|" + width + "|" + cupDepth;
        return MESH_CACHE.computeIfAbsent(key, k -> buildParametricPetalMesh(length, width, cupDepth, false, false));
    }

    private static TriangleMesh getPointedTepalMesh(double length, double width, double arch) {
        String key = "point|" + length + "|" + width + "|" + arch;
        return MESH_CACHE.computeIfAbsent(key, k -> buildParametricPetalMesh(length, width, arch, true, false));
    }

    private static TriangleMesh getRuffledPetalMesh(double length, double width) {
        String key = "ruffle|" + length + "|" + width;
        return MESH_CACHE.computeIfAbsent(key, k -> buildParametricPetalMesh(length, width, 4.2, false, true));
    }

    private static TriangleMesh getArchedLeafMesh(double length, double width) {
        String key = "leaf|" + length + "|" + width;
        return MESH_CACHE.computeIfAbsent(key, k -> buildParametricPetalMesh(length, width, 2.5, true, false));
    }

    /**
     * Generates a smooth double-sided parametric 3D petal/leaf TriangleMesh extending along -Y.
     */
    private static TriangleMesh buildParametricPetalMesh(double length, double width, double depth,
                                                        boolean pointedTip, boolean ruffledEdge) {
        final int rows = 6;
        final int cols = 4;
        TriangleMesh mesh = new TriangleMesh();
        mesh.getTexCoords().addAll(0f, 0f);

        for (int r = 0; r <= rows; r++) {
            double v = (double) r / rows;
            double profile;
            if (pointedTip) {
                profile = Math.sin(v * Math.PI) * (1.0 - 0.15 * v);
            } else {
                profile = Math.pow(Math.sin(v * Math.PI * 0.92), 0.72);
            }
            if (r == 0) {
                profile = 0.16;
            }
            double halfW = (width * 0.5) * Math.max(0.05, profile);
            double y = -v * length;
            double zBow = -Math.sin(v * Math.PI) * depth;

            for (int c = 0; c <= cols; c++) {
                double u = ((double) c / cols) - 0.5; // -0.5 .. +0.5
                double x = u * 2.0 * halfW;
                double cup = (1.0 - 4.0 * u * u) * depth * 0.45 * Math.sin(v * Math.PI);
                double ripple = ruffledEdge ? Math.sin(u * 6.0 * Math.PI) * 1.3 * v : 0.0;
                double z = zBow + cup + ripple;
                mesh.getPoints().addAll((float) x, (float) y, (float) z);
            }
        }

        int stride = cols + 1;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int p00 = r * stride + c;
                int p01 = p00 + 1;
                int p10 = p00 + stride;
                int p11 = p10 + 1;
                mesh.getFaces().addAll(p00, 0, p10, 0, p01, 0);
                mesh.getFaces().addAll(p01, 0, p10, 0, p11, 0);
            }
        }
        return mesh;
    }
}
