package com.botanix.ar;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Generates printable BotaniX AR fiducial marker PNG cards, a combined print sheet,
 * botanical plant card illustrations, and the application icon.
 */
public final class MarkerAssetGenerator {

    private MarkerAssetGenerator() {
    }

    public static BufferedImage renderPrintableMarkerCard(String markerCode, String commonName, String scientificName) {
        int[][] pattern = MarkerCodeRegistry.getPattern(markerCode);
        if (pattern == null) {
            throw new IllegalArgumentException("Unknown marker code: " + markerCode);
        }

        int width = 520;
        int height = 620;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Pure white quiet zone background
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);

        // Outer subtle botanical frame
        g.setColor(new Color(27, 94, 32));
        g.setStroke(new BasicStroke(4f));
        g.drawRoundRect(16, 16, width - 32, height - 32, 20, 20);

        // Header
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("BotaniX AR Marker", 36, 56);
        g.setColor(new Color(46, 125, 50));
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.drawString(markerCode, width - 150, 56);

        // 6x6 fiducial square (black outer ring + 4x4 inner matrix)
        int gridSize = 360;
        int startX = (width - gridSize) / 2;
        int startY = 86;
        int cell = gridSize / 6;

        for (int r = 0; r < 6; r++) {
            for (int c = 0; c < 6; c++) {
                boolean isWhite = (r >= 1 && r <= 4 && c >= 1 && c <= 4) && (pattern[r - 1][c - 1] == 1);
                g.setColor(isWhite ? Color.WHITE : Color.BLACK);
                g.fillRect(startX + c * cell, startY + r * cell, cell, cell);
            }
        }

        // Footer species info
        g.setColor(new Color(27, 94, 32));
        g.setFont(new Font("SansSerif", Font.BOLD, 28));
        drawCenteredString(g, commonName, width, 495);

        g.setColor(new Color(85, 107, 87));
        g.setFont(new Font("SansSerif", Font.ITALIC, 19));
        drawCenteredString(g, scientificName, width, 530);

        g.setColor(new Color(110, 120, 110));
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        drawCenteredString(g, "Hold flat under webcam in BotaniX AR Explorer", width, 572);

        g.dispose();
        return img;
    }

    public static BufferedImage renderPlantIllustration(String commonName, String scientificName, Color accent) {
        int w = 480;
        int h = 300;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        GradientPaint bg = new GradientPaint(0, 0, new Color(232, 245, 233), w, h, new Color(200, 230, 201));
        g.setPaint(bg);
        g.fillRect(0, 0, w, h);

        // Decorative botanical leaves & blossom silhouette
        g.setColor(new Color(46, 125, 50, 70));
        g.fillOval(30, 140, 130, 70);
        g.fillOval(320, 140, 130, 70);

        g.setColor(new Color(46, 125, 50));
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(w / 2, 115, w / 2, 260);

        g.setColor(new Color(67, 160, 71));
        g.fillOval(w / 2 - 75, 165, 70, 34);
        g.fillOval(w / 2 + 5, 145, 70, 34);

        g.setColor(accent);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4.0;
            int px = (int) (w / 2.0 + Math.cos(angle) * 34) - 18;
            int py = (int) (95 + Math.sin(angle) * 34) - 18;
            g.fillOval(px, py, 36, 36);
        }
        g.setColor(new Color(27, 94, 32));
        g.fillOval(w / 2 - 20, 75, 40, 40);

        g.setColor(new Color(27, 94, 32));
        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        drawCenteredString(g, commonName, w, 282);

        g.dispose();
        return img;
    }

    public static BufferedImage renderAppIcon() {
        int s = 128;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(new Color(27, 94, 32));
        g.fillRoundRect(4, 4, s - 8, s - 8, 28, 28);

        g.setColor(new Color(165, 214, 167));
        g.fillOval(30, 26, 68, 68);

        g.setColor(new Color(27, 94, 32));
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(64, 38, 64, 102);
        g.drawLine(64, 66, 46, 52);
        g.drawLine(64, 58, 82, 46);

        g.dispose();
        return img;
    }

    private static void drawCenteredString(Graphics2D g, String text, int width, int y) {
        FontMetrics fm = g.getFontMetrics();
        int x = (width - fm.stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    public static void main(String[] args) throws IOException {
        Path projectRoot = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        Path resMarkers = projectRoot.resolve("src/main/resources/markers");
        Path topMarkers = projectRoot.resolve("resources/markers");
        Path resImages = projectRoot.resolve("src/main/resources/images");
        Path resIcons = projectRoot.resolve("src/main/resources/icons");

        Files.createDirectories(resMarkers);
        Files.createDirectories(topMarkers);
        Files.createDirectories(resImages);
        Files.createDirectories(resIcons);

        Map<String, String[]> species = new LinkedHashMap<>();
        species.put("MK-SUN-01", new String[]{"Sunflower", "Helianthus annuus", "sunflower.png", "255,193,7"});
        species.put("MK-ROS-02", new String[]{"Rose", "Rosa indica", "rose.png", "216,27,96"});
        species.put("MK-HIB-03", new String[]{"Hibiscus", "Hibiscus rosa-sinensis", "hibiscus.png", "229,57,53"});
        species.put("MK-TUL-04", new String[]{"Tulsi", "Ocimum tenuiflorum", "tulsi.png", "102,187,106"});
        species.put("MK-MAN-05", new String[]{"Mango", "Mangifera indica", "mango.png", "251,140,0"});
        species.put("MK-NEE-06", new String[]{"Neem", "Azadirachta indica", "neem.png", "56,142,60"});

        BufferedImage sheet = new BufferedImage(1080, 1900, BufferedImage.TYPE_INT_RGB);
        Graphics2D sg = sheet.createGraphics();
        sg.setColor(Color.WHITE);
        sg.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());

        int idx = 0;
        for (Map.Entry<String, String[]> entry : species.entrySet()) {
            String code = entry.getKey();
            String common = entry.getValue()[0];
            String sci = entry.getValue()[1];
            String imgName = entry.getValue()[2];
            String[] rgb = entry.getValue()[3].split(",");
            Color accent = new Color(Integer.parseInt(rgb[0]), Integer.parseInt(rgb[1]), Integer.parseInt(rgb[2]));

            BufferedImage card = renderPrintableMarkerCard(code, common, sci);
            String fileName = code + "_" + common + ".png";
            ImageIO.write(card, "png", resMarkers.resolve(fileName).toFile());
            ImageIO.write(card, "png", topMarkers.resolve(fileName).toFile());

            int col = idx % 2;
            int row = idx / 2;
            sg.drawImage(card, 15 + col * 530, 15 + row * 625, null);

            BufferedImage plantImg = renderPlantIllustration(common, sci, accent);
            ImageIO.write(plantImg, "png", resImages.resolve(imgName).toFile());
            idx++;
        }
        sg.dispose();

        ImageIO.write(sheet, "png", resMarkers.resolve("ALL_MARKERS_PRINT_SHEET.png").toFile());
        ImageIO.write(sheet, "png", topMarkers.resolve("ALL_MARKERS_PRINT_SHEET.png").toFile());
        ImageIO.write(renderAppIcon(), "png", resIcons.resolve("botanix-icon.png").toFile());
        System.out.println("Generated BotaniX AR markers, plant illustrations, and icon.");
    }
}
