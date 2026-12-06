package com.botanix.models;

/**
 * Application preferences persisted locally in the user's writable BotaniX AR data directory.
 */
public class AppSettings {
    private String learnerName = "Botany Student";
    private int preferredCameraIndex = 0;
    private double arDetectionThreshold = 0.70;
    private boolean autoRotate3d = true;
    private boolean show3dLabels = true;

    public String getLearnerName() { return learnerName; }
    public void setLearnerName(String learnerName) { this.learnerName = learnerName; }

    public int getPreferredCameraIndex() { return preferredCameraIndex; }
    public void setPreferredCameraIndex(int preferredCameraIndex) { this.preferredCameraIndex = preferredCameraIndex; }

    public double getArDetectionThreshold() { return arDetectionThreshold; }
    public void setArDetectionThreshold(double arDetectionThreshold) { this.arDetectionThreshold = arDetectionThreshold; }

    public boolean isAutoRotate3d() { return autoRotate3d; }
    public void setAutoRotate3d(boolean autoRotate3d) { this.autoRotate3d = autoRotate3d; }

    public boolean isShow3dLabels() { return show3dLabels; }
    public void setShow3dLabels(boolean show3dLabels) { this.show3dLabels = show3dLabels; }
}
