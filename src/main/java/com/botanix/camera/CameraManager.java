package com.botanix.camera;

import com.botanix.vision.MarkerDetector;

/**
 * Compatibility facade delegating camera management to {@link CameraService}.
 */
public class CameraManager extends CameraService {

    public CameraManager(MarkerDetector markerDetector) {
        super(markerDetector);
    }
}
