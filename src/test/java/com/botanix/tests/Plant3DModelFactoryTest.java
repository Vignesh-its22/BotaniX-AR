package com.botanix.tests;

import com.botanix.javafx.Plant3DModelFactory;
import com.botanix.models.PartType;
import javafx.geometry.Bounds;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Shape3D;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies all 6 JavaFX 3D plant models build all 6 anatomical part groups,
 * stay centered around (0,0,0), normalize within bounded viewport proportions,
 * and apply high-contrast botanical PhongMaterials.
 */
class Plant3DModelFactoryTest {

    @Test
    void allSixModelsBuildCenteredBoundedAssembliesWithSixParts() {
        String[] models = {
            "MODEL_SUNFLOWER", "MODEL_ROSE", "MODEL_HIBISCUS",
            "MODEL_TULSI", "MODEL_MANGO", "MODEL_NEEM"
        };

        for (String modelRef : models) {
            Plant3DModelFactory.Plant3DAssembly assembly = Plant3DModelFactory.createPlantModel(modelRef);
            assertNotNull(assembly);
            assertNotNull(assembly.getRootGroup());
            assertEquals(6, assembly.getPartGroups().size(), modelRef + " should contain all 6 plant parts");

            for (PartType type : PartType.values()) {
                assertFalse(assembly.getPartGroups().get(type).getChildren().isEmpty(),
                        modelRef + " missing geometry for part " + type);
                assertNotNull(assembly.getLabelAnchors().get(type),
                        modelRef + " missing label anchor for part " + type);
            }

            Bounds b = assembly.getRootGroup().getBoundsInParent();
            double cx = (b.getMinX() + b.getMaxX()) / 2.0;
            double cy = (b.getMinY() + b.getMaxY()) / 2.0;
            double cz = (b.getMinZ() + b.getMaxZ()) / 2.0;

            assertTrue(Math.abs(cx) < 2.0, modelRef + " X center drifted: " + cx);
            assertTrue(Math.abs(cy) < 2.0, modelRef + " Y center drifted: " + cy);
            assertTrue(Math.abs(cz) < 2.0, modelRef + " Z center drifted: " + cz);

            double maxExtent = Math.max(b.getWidth(), Math.max(b.getHeight(), b.getDepth()));
            assertTrue(maxExtent <= 252.0 && maxExtent >= 230.0,
                    modelRef + " extent should normalize near 245 units, was " + maxExtent);
        }
    }

    @Test
    void hibiscusUsesExplicitHighContrastBotanicalColors() {
        Plant3DModelFactory.Plant3DAssembly hibiscus = Plant3DModelFactory.createPlantModel("MODEL_HIBISCUS");

        assertTrue(hasDiffuseColor(hibiscus.getPartGroups().get(PartType.STEM), Color.web("#27632A")));
        assertTrue(hasDiffuseColor(hibiscus.getPartGroups().get(PartType.LEAF), Color.web("#3D9B45")));
        assertTrue(hasDiffuseColor(hibiscus.getPartGroups().get(PartType.FLOWER), Color.web("#E91E63")));
        assertTrue(hasDiffuseColor(hibiscus.getPartGroups().get(PartType.FLOWER), Color.web("#FFC107")));
        assertTrue(hasDiffuseColor(hibiscus.getPartGroups().get(PartType.ROOT), Color.web("#795548")));
        assertTrue(hasDiffuseColor(hibiscus.getPartGroups().get(PartType.SEED), Color.web("#5D4037")));
    }

    private boolean hasDiffuseColor(Group group, Color expected) {
        List<Color> found = new ArrayList<>();
        collectDiffuseColors(group, found);
        return found.stream().anyMatch(c ->
                Math.abs(c.getRed() - expected.getRed()) < 0.02
                        && Math.abs(c.getGreen() - expected.getGreen()) < 0.02
                        && Math.abs(c.getBlue() - expected.getBlue()) < 0.02);
    }

    private void collectDiffuseColors(Node node, List<Color> out) {
        if (node instanceof Shape3D shape && shape.getMaterial() instanceof PhongMaterial pm && pm.getDiffuseColor() != null) {
            out.add(pm.getDiffuseColor());
        } else if (node instanceof Group g) {
            for (Node child : g.getChildren()) {
                collectDiffuseColors(child, out);
            }
        }
    }
}
