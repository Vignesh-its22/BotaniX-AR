package com.botanix.javafx;

import com.botanix.models.PartType;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Renders clean, labeled botanical educational diagrams natively in JavaFX
 * for each plant organ (Root, Stem, Leaf, Flower, Fruit, Seed).
 */
public class BotanicalIllustrationCanvas extends Canvas {

    public BotanicalIllustrationCanvas(double width, double height) {
        super(width, height);
    }

    public void renderPart(PartType partType) {
        GraphicsContext g = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();

        g.setFill(Color.web("#F4FAF5"));
        g.fillRoundRect(0, 0, w, h, 14, 14);
        g.setStroke(Color.web("#C8E6C9"));
        g.setLineWidth(1.5);
        g.strokeRoundRect(1, 1, w - 2, h - 2, 14, 14);

        if (partType == null) {
            drawOverviewDiagram(g, w, h);
            return;
        }

        switch (partType) {
            case ROOT -> drawRootDiagram(g, w, h);
            case STEM -> drawStemDiagram(g, w, h);
            case LEAF -> drawLeafDiagram(g, w, h);
            case FLOWER -> drawFlowerDiagram(g, w, h);
            case FRUIT -> drawFruitDiagram(g, w, h);
            case SEED -> drawSeedDiagram(g, w, h);
        }
    }

    private void drawOverviewDiagram(GraphicsContext g, double w, double h) {
        g.setFill(Color.web("#1B5E20"));
        g.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        g.fillText("Select a Plant Part to View Diagram", 24, 32);
    }

    private void drawRootDiagram(GraphicsContext g, double w, double h) {
        double cx = w * 0.42;
        g.setFill(Color.web("#EFEBE9"));
        g.fillRect(14, 48, w - 28, h - 62);

        // Taproot body
        g.setStroke(Color.web("#6D4C41"));
        g.setLineWidth(14);
        g.strokeLine(cx, 35, cx, h - 38);
        g.setLineWidth(4);
        g.strokeLine(cx, 75, cx - 60, 125);
        g.strokeLine(cx, 95, cx + 65, 145);
        g.strokeLine(cx, 130, cx - 50, 175);

        // Root hairs
        g.setStroke(Color.web("#A1887F"));
        g.setLineWidth(1.5);
        for (int i = 0; i < 6; i++) {
            double y = 110 + i * 14;
            g.strokeLine(cx - 7, y, cx - 28, y + 6);
            g.strokeLine(cx + 7, y + 4, cx + 28, y + 10);
        }
        // Root cap
        g.setFill(Color.web("#4E342E"));
        g.fillOval(cx - 10, h - 46, 20, 20);

        drawLabel(g, cx + 22, 62, "Primary Taproot");
        drawLabel(g, cx + 68, 145, "Lateral Root");
        drawLabel(g, cx - 115, 140, "Root Hairs");
        drawLabel(g, cx + 20, h - 32, "Root Cap & Meristem");
    }

    private void drawStemDiagram(GraphicsContext g, double w, double h) {
        double cx = w * 0.40;
        g.setFill(Color.web("#43A047"));
        g.fillRoundRect(cx - 16, 30, 32, h - 55, 8, 8);

        // Nodes
        g.setFill(Color.web("#1B5E20"));
        g.fillRect(cx - 18, 85, 36, 6);
        g.fillRect(cx - 18, 155, 36, 6);

        // Vascular bundle inset on right
        double bx = w * 0.74;
        double by = h * 0.48;
        g.setFill(Color.web("#E8F5E9"));
        g.setStroke(Color.web("#2E7D32"));
        g.setLineWidth(2);
        g.fillOval(bx - 42, by - 42, 84, 84);
        g.strokeOval(bx - 42, by - 42, 84, 84);
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3.0;
            g.setFill(Color.web("#E65100"));
            g.fillOval(bx + Math.cos(ang) * 24 - 5, by + Math.sin(ang) * 24 - 5, 10, 10);
            g.setFill(Color.web("#1565C0"));
            g.fillOval(bx + Math.cos(ang) * 14 - 4, by + Math.sin(ang) * 14 - 4, 8, 8);
        }

        drawLabel(g, cx + 24, 88, "Node & Axillary Bud");
        drawLabel(g, cx + 24, 124, "Internode");
        drawLabel(g, bx - 52, by - 50, "Cross-Section: Xylem & Phloem");
    }

    private void drawLeafDiagram(GraphicsContext g, double w, double h) {
        double cx = w * 0.45;
        double cy = h * 0.52;
        g.setFill(Color.web("#2E7D32"));
        g.fillOval(cx - 72, cy - 42, 144, 84);

        g.setStroke(Color.web("#A5D6A7"));
        g.setLineWidth(3);
        g.strokeLine(cx - 95, cy, cx + 70, cy); // petiole + midrib
        g.setLineWidth(1.6);
        for (int i = -2; i <= 2; i++) {
            double x = cx + i * 22;
            g.strokeLine(x, cy, x + 16, cy - 26);
            g.strokeLine(x, cy, x + 16, cy + 26);
        }
        drawLabel(g, cx - 108, cy + 22, "Petiole");
        drawLabel(g, cx + 10, cy - 48, "Midrib & Veins");
        drawLabel(g, cx + 48, cy + 48, "Lamina (Stomata below)");
    }

    private void drawFlowerDiagram(GraphicsContext g, double w, double h) {
        double cx = w * 0.45;
        double cy = h * 0.52;
        g.setStroke(Color.web("#2E7D32"));
        g.setLineWidth(5);
        g.strokeLine(cx, cy + 25, cx, h - 20);

        g.setFill(Color.web("#EC407A"));
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3.0;
            g.fillOval(cx + Math.cos(ang) * 34 - 18, cy + Math.sin(ang) * 34 - 18, 36, 36);
        }
        g.setFill(Color.web("#FDD835"));
        g.fillOval(cx - 16, cy - 16, 32, 32);
        g.setFill(Color.web("#2E7D32"));
        g.fillOval(cx - 6, cy - 6, 12, 12);

        drawLabel(g, cx + 45, cy - 42, "Corolla (Petals)");
        drawLabel(g, cx + 38, cy + 4, "Anther / Stamen");
        drawLabel(g, cx - 125, cy - 10, "Pistil (Stigma & Ovary)");
        drawLabel(g, cx + 18, cy + 56, "Sepals (Calyx)");
    }

    private void drawFruitDiagram(GraphicsContext g, double w, double h) {
        double cx = w * 0.46;
        double cy = h * 0.52;
        g.setFill(Color.web("#FB8C00"));
        g.fillOval(cx - 56, cy - 44, 112, 88);
        g.setFill(Color.web("#FFE082"));
        g.fillOval(cx - 46, cy - 34, 92, 68);
        g.setFill(Color.web("#8D6E63"));
        g.fillOval(cx - 20, cy - 14, 40, 28);

        drawLabel(g, cx + 52, cy - 35, "Exocarp (Skin)");
        drawLabel(g, cx + 52, cy, "Mesocarp (Flesh)");
        drawLabel(g, cx + 44, cy + 35, "Endocarp & Seed");
    }

    private void drawSeedDiagram(GraphicsContext g, double w, double h) {
        double cx = w * 0.46;
        double cy = h * 0.52;
        g.setFill(Color.web("#795548"));
        g.fillOval(cx - 54, cy - 38, 108, 76);
        g.setFill(Color.web("#FFF8E1"));
        g.fillOval(cx - 46, cy - 30, 92, 60);

        // Embryo radicle & plumule
        g.setFill(Color.web("#43A047"));
        g.fillOval(cx - 28, cy - 14, 18, 10);
        g.setFill(Color.web("#8D6E63"));
        g.fillOval(cx - 32, cy + 2, 12, 18);

        drawLabel(g, cx + 46, cy - 32, "Testa (Seed Coat)");
        drawLabel(g, cx + 38, cy + 4, "Cotyledon Food Reserve");
        drawLabel(g, cx - 120, cy - 18, "Plumule (Shoot)");
        drawLabel(g, cx - 120, cy + 24, "Radicle (Root)");
    }

    private void drawLabel(GraphicsContext g, double x, double y, String text) {
        g.setFill(Color.web("#1B5E20"));
        g.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 11.5));
        g.fillText("• " + text, Math.max(8, x), Math.max(18, y));
    }
}
