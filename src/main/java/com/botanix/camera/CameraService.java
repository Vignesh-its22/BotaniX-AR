package com.botanix.camera;

import com.botanix.ar.ARTrackingResult;
import com.botanix.utils.ImageUtils;
import com.botanix.utils.OpenCVLoader;
import com.botanix.vision.MarkerDetector;
import javafx.application.Platform;
import javafx.scene.image.WritableImage;
import org.opencv.core.Mat;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Reliable Windows-compatible OpenCV webcam service with DirectShow/MSMF backend handling,
 * 640x480 normalization, single background capture thread, frame-drop back-pressure,
 * reusable image buffers, and deterministic Mat/VideoCapture cleanup.
 */
public class CameraService {

    public static final int TARGET_WIDTH = 640;
    public static final int TARGET_HEIGHT = 480;

    public static class CameraDevice {
        private final int index;
        private final String label;
        private final int preferredApi;

        public CameraDevice(int index, String label) {
            this(index, label, Videoio.CAP_ANY);
        }

        public CameraDevice(int index, String label, int preferredApi) {
            this.index = index;
            this.label = label;
            this.preferredApi = preferredApi;
        }

        public int getIndex() { return index; }
        public String getLabel() { return label; }
        public int getPreferredApi() { return preferredApi; }

        @Override
        public String toString() {
            return label;
        }
    }

    private final MarkerDetector markerDetector;
    private final Object cameraLock = new Object();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean paused = new AtomicBoolean(false);
    private final AtomicBoolean uiPending = new AtomicBoolean(false);

    private volatile VideoCapture capture;
    private Thread captureThread;
    private WritableImage reusableFxImage;

    public CameraService(MarkerDetector markerDetector) {
        this.markerDetector = markerDetector;
    }

    /**
     * Safely scans camera indices 0..3 using Windows-friendly APIs without racing an active stream.
     */
    public List<CameraDevice> detectAvailableCameras() {
        List<CameraDevice> devices = new ArrayList<>();
        if (!OpenCVLoader.load()) {
            return devices;
        }
        synchronized (cameraLock) {
            if (running.get()) {
                return devices;
            }
            boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
            int[] apis = isWindows
                    ? new int[]{Videoio.CAP_DSHOW, Videoio.CAP_MSMF, Videoio.CAP_ANY}
                    : new int[]{Videoio.CAP_ANY};

            for (int idx = 0; idx < 3; idx++) {
                for (int api : apis) {
                    VideoCapture probe = new VideoCapture();
                    try {
                        if (probe.open(idx, api) && probe.isOpened()) {
                            Mat test = new Mat();
                            boolean ok = probe.read(test);
                            test.release();
                            if (ok || probe.isOpened()) {
                                String apiTag = (api == Videoio.CAP_DSHOW) ? "DirectShow"
                                        : (api == Videoio.CAP_MSMF ? "Media Foundation" : "Default");
                                String name = "Camera " + idx + (idx == 0 ? " (Integrated)" : " (External)") + " [" + apiTag + "]";
                                devices.add(new CameraDevice(idx, name, api));
                                break;
                            }
                        }
                    } catch (Throwable ignored) {
                        // Ignore inaccessible driver index
                    } finally {
                        safeReleaseCapture(probe);
                    }
                }
            }
        }
        return devices;
    }

    public boolean startCamera(int cameraIndex,
                               BiConsumer<WritableImage, ARTrackingResult> onFrameReady,
                               Consumer<String> onCameraUnavailable) {
        return startCamera(cameraIndex, preferredDefaultApi(), onFrameReady, onCameraUnavailable);
    }

    public boolean startCamera(int cameraIndex,
                               int apiPreference,
                               BiConsumer<WritableImage, ARTrackingResult> onFrameReady,
                               Consumer<String> onCameraUnavailable) {
        return startCaptureInternal(cameraIndex, apiPreference,
                (img, list) -> {
                    if (onFrameReady != null) {
                        ARTrackingResult primary = (list != null && !list.isEmpty())
                                ? list.get(0)
                                : ARTrackingResult.notDetected();
                        onFrameReady.accept(img, primary);
                    }
                },
                false,
                onCameraUnavailable);
    }

    /**
     * Starts live webcam capture with simultaneous multi-marker detection for anchoring
     * multiple 3D flowers over the camera stream.
     */
    public boolean startMultiMarkerCamera(int cameraIndex,
                                          int apiPreference,
                                          BiConsumer<WritableImage, List<ARTrackingResult>> onMultiFrameReady,
                                          Consumer<String> onCameraUnavailable) {
        return startCaptureInternal(cameraIndex, apiPreference, onMultiFrameReady, true, onCameraUnavailable);
    }

    private boolean startCaptureInternal(int cameraIndex,
                                         int apiPreference,
                                         BiConsumer<WritableImage, List<ARTrackingResult>> onMultiFrameReady,
                                         boolean multiMarkerMode,
                                         Consumer<String> onCameraUnavailable) {
        synchronized (cameraLock) {
            stopCamera();
            if (!OpenCVLoader.load()) {
                notifyUnavailable(onCameraUnavailable, OpenCVLoader.getStatusMessage());
                return false;
            }

            VideoCapture cap = openWithFallback(cameraIndex, apiPreference);
            if (cap == null) {
                notifyUnavailable(onCameraUnavailable,
                        "Unable to initialize Camera " + cameraIndex + ". Check Windows Camera privacy permissions or close other camera apps.");
                return false;
            }

            this.capture = cap;
            this.paused.set(false);
            this.running.set(true);
            this.uiPending.set(false);

            captureThread = new Thread(
                    () -> captureLoop(cap, onMultiFrameReady, multiMarkerMode, onCameraUnavailable),
                    "BotaniX-Camera-Capture"
            );
            captureThread.setDaemon(true);
            captureThread.start();
            return true;
        }
    }

    private int preferredDefaultApi() {
        return System.getProperty("os.name", "").toLowerCase().contains("win")
                ? Videoio.CAP_DSHOW
                : Videoio.CAP_ANY;
    }

    private VideoCapture openWithFallback(int cameraIndex, int preferredApi) {
        boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
        int[] candidates = isWindows
                ? new int[]{preferredApi, Videoio.CAP_DSHOW, Videoio.CAP_MSMF, Videoio.CAP_ANY}
                : new int[]{preferredApi, Videoio.CAP_ANY};

        List<Integer> tried = new ArrayList<>();
        for (int api : candidates) {
            if (tried.contains(api)) {
                continue;
            }
            tried.add(api);
            VideoCapture cap = new VideoCapture();
            try {
                if (cap.open(cameraIndex, api) && cap.isOpened()) {
                    cap.set(Videoio.CAP_PROP_FRAME_WIDTH, TARGET_WIDTH);
                    cap.set(Videoio.CAP_PROP_FRAME_HEIGHT, TARGET_HEIGHT);
                    cap.set(Videoio.CAP_PROP_FPS, 30);
                    cap.set(Videoio.CAP_PROP_BUFFERSIZE, 1);

                    // Warm-up read to verify the driver actually delivers frames (up to 6 tries)
                    Mat probe = new Mat();
                    try {
                        for (int attempt = 0; attempt < 6; attempt++) {
                            if (cap.read(probe) && !probe.empty()) {
                                return cap;
                            }
                            Thread.sleep(45);
                        }
                    } finally {
                        probe.release();
                    }
                }
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            } catch (Throwable ignored) {
                // Try next backend
            }
            safeReleaseCapture(cap);
        }
        return null;
    }

    private void captureLoop(VideoCapture cap,
                             BiConsumer<WritableImage, List<ARTrackingResult>> onMultiFrameReady,
                             boolean multiMarkerMode,
                             Consumer<String> onCameraUnavailable) {
        Mat rawFrame = new Mat();
        Mat procFrame = new Mat();
        Mat scratchBgra = new Mat();
        byte[] bgraBuffer = null;
        int consecutiveFailures = 0;
        long frameCounter = 0;
        Map<String, ARTrackingResult> stickyByMarker = new LinkedHashMap<>();

        try {
            while (running.get() && cap.isOpened()) {
                if (paused.get()) {
                    Thread.sleep(80);
                    continue;
                }

                long loopStart = System.currentTimeMillis();
                boolean readOk = false;
                try {
                    readOk = cap.read(rawFrame);
                } catch (Throwable t) {
                    readOk = false;
                }

                if (!readOk || rawFrame.empty()) {
                    consecutiveFailures++;
                    if (consecutiveFailures > 30) {
                        notifyUnavailable(onCameraUnavailable, "Webcam stopped delivering frames. Switched to Demo Mode.");
                        break;
                    }
                    Thread.sleep(35);
                    continue;
                }
                consecutiveFailures = 0;

                // Normalize frame to 640x480 for fast, predictable OpenCV processing
                Mat workingFrame;
                if (rawFrame.cols() != TARGET_WIDTH || rawFrame.rows() != TARGET_HEIGHT) {
                    Imgproc.resize(rawFrame, procFrame, new Size(TARGET_WIDTH, TARGET_HEIGHT));
                    workingFrame = procFrame;
                } else {
                    workingFrame = rawFrame;
                }

                frameCounter++;
                boolean allowHeavyOrbFallback = (frameCounter % 4 == 0);
                long now = System.currentTimeMillis();

                List<ARTrackingResult> activeResults = new ArrayList<>();
                if (multiMarkerMode) {
                    List<ARTrackingResult> detected = markerDetector.detectAll(workingFrame, allowHeavyOrbFallback);
                    for (ARTrackingResult res : detected) {
                        if (res.isDetected() && res.getMarkerCode() != null) {
                            stickyByMarker.put(res.getMarkerCode(), res);
                        }
                    }
                    stickyByMarker.entrySet().removeIf(entry -> (now - entry.getValue().getTimestampMs()) >= 350);
                    activeResults.addAll(stickyByMarker.values());
                    markerDetector.drawReticles(workingFrame, activeResults);
                } else {
                    ARTrackingResult result = markerDetector.detect(workingFrame, allowHeavyOrbFallback);
                    if (result.isDetected() && result.getMarkerCode() != null) {
                        stickyByMarker.clear();
                        stickyByMarker.put(result.getMarkerCode(), result);
                    } else {
                        stickyByMarker.entrySet().removeIf(entry -> (now - entry.getValue().getTimestampMs()) >= 350);
                    }
                    if (!stickyByMarker.isEmpty()) {
                        ARTrackingResult sticky = stickyByMarker.values().iterator().next();
                        activeResults.add(sticky);
                        markerDetector.drawOverlay(workingFrame, sticky);
                    }
                }

                // Drop frame if JavaFX thread hasn't finished rendering previous frame (prevents UI queue buildup)
                if (!uiPending.getAndSet(true)) {
                    bgraBuffer = ImageUtils.copyMatToBgraBuffer(workingFrame, scratchBgra, bgraBuffer);
                    final byte[] frameBytes = bgraBuffer;
                    final int w = workingFrame.cols();
                    final int h = workingFrame.rows();
                    final List<ARTrackingResult> fxResults = List.copyOf(activeResults);

                    Platform.runLater(() -> {
                        try {
                            reusableFxImage = ImageUtils.writeBgraBufferToImage(reusableFxImage, frameBytes, w, h);
                            if (onMultiFrameReady != null) {
                                onMultiFrameReady.accept(reusableFxImage, fxResults);
                            }
                        } finally {
                            uiPending.set(false);
                        }
                    });
                }

                long elapsed = System.currentTimeMillis() - loopStart;
                long targetMs = 40; // ~25 FPS target
                if (elapsed < targetMs) {
                    Thread.sleep(targetMs - elapsed);
                }
            }
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        } finally {
            rawFrame.release();
            procFrame.release();
            scratchBgra.release();
            safeReleaseCapture(cap);
            running.set(false);
        }
    }

    private void notifyUnavailable(Consumer<String> callback, String message) {
        if (callback != null) {
            Platform.runLater(() -> callback.accept(message));
        }
    }

    private void safeReleaseCapture(VideoCapture cap) {
        if (cap != null) {
            try {
                if (cap.isOpened()) {
                    cap.release();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public void setPaused(boolean pause) {
        this.paused.set(pause);
    }

    public boolean isPaused() {
        return paused.get();
    }

    public boolean isRunning() {
        return running.get();
    }

    public void stopCamera() {
        running.set(false);
        paused.set(false);
        Thread threadToJoin;
        VideoCapture capToRelease;
        synchronized (cameraLock) {
            threadToJoin = captureThread;
            capToRelease = capture;
            captureThread = null;
            capture = null;
        }
        if (threadToJoin != null && threadToJoin.isAlive()) {
            threadToJoin.interrupt();
            try {
                threadToJoin.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        safeReleaseCapture(capToRelease);
        uiPending.set(false);
    }
}
