package com.botanix.ar;

import com.botanix.models.Plant;
import org.opencv.core.Point;

/**
 * Result of analyzing a single camera frame for BotaniX AR botanical markers.
 */
public class ARTrackingResult {
    private final boolean detected;
    private final String markerCode;
    private final Plant matchedPlant;
    private final double confidence;
    private final Point[] corners;
    private final String detectionMethod;
    private final long timestampMs;

    private ARTrackingResult(boolean detected, String markerCode, Plant matchedPlant,
                             double confidence, Point[] corners, String detectionMethod) {
        this.detected = detected;
        this.markerCode = markerCode;
        this.matchedPlant = matchedPlant;
        this.confidence = confidence;
        this.corners = corners;
        this.detectionMethod = detectionMethod;
        this.timestampMs = System.currentTimeMillis();
    }

    public static ARTrackingResult notDetected() {
        return new ARTrackingResult(false, null, null, 0.0, null, "None");
    }

    public static ARTrackingResult detected(String markerCode, Plant plant, double confidence,
                                            Point[] corners, String method) {
        return new ARTrackingResult(true, markerCode, plant, confidence, corners, method);
    }

    public boolean isDetected() { return detected; }
    public String getMarkerCode() { return markerCode; }
    public Plant getMatchedPlant() { return matchedPlant; }
    public double getConfidence() { return confidence; }
    public Point[] getCorners() { return corners; }
    public String getDetectionMethod() { return detectionMethod; }
    public long getTimestampMs() { return timestampMs; }

    public double getCenterX() {
        if (corners == null || corners.length < 4) {
            return -1.0;
        }
        return (corners[0].x + corners[1].x + corners[2].x + corners[3].x) / 4.0;
    }

    public double getCenterY() {
        if (corners == null || corners.length < 4) {
            return -1.0;
        }
        return (corners[0].y + corners[1].y + corners[2].y + corners[3].y) / 4.0;
    }

    public double getMarkerSpanPx() {
        if (corners == null || corners.length < 4) {
            return 0.0;
        }
        double sum = 0.0;
        for (int i = 0; i < 4; i++) {
            Point a = corners[i];
            Point b = corners[(i + 1) % 4];
            sum += Math.hypot(b.x - a.x, b.y - a.y);
        }
        return sum / 4.0;
    }

    /**
     * Computes clockwise top-edge roll angle in degrees for maintaining flower orientation with the marker.
     */
    public double getRollDegrees() {
        if (corners == null || corners.length < 4) {
            return 0.0;
        }
        double dx = corners[1].x - corners[0].x;
        double dy = corners[1].y - corners[0].y;
        return Math.toDegrees(Math.atan2(dy, dx));
    }
}
