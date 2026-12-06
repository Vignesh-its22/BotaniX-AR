package com.botanix.utils;

/**
 * Loads the OpenCV native library bundled inside org.openpnp:opencv without requiring manual installation.
 */
public final class OpenCVLoader {

    private static volatile boolean loaded = false;
    private static volatile String statusMessage = "OpenCV not yet initialized.";

    private OpenCVLoader() {
    }

    public static synchronized boolean load() {
        if (loaded) {
            return true;
        }
        try {
            nu.pattern.OpenCV.loadLocally();
            loaded = true;
            statusMessage = "OpenCV " + org.opencv.core.Core.VERSION + " loaded successfully.";
            return true;
        } catch (Throwable t) {
            loaded = false;
            statusMessage = "OpenCV native load failed: " + t.getMessage();
            return false;
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static String getStatusMessage() {
        return statusMessage;
    }
}
