package com.botanix.services;

import com.botanix.database.DatabaseManager;
import com.botanix.models.AppSettings;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads and persists user settings in ~/.botanix-ar/settings.properties.
 */
public class SettingsService {

    private final Path settingsPath;
    private AppSettings settings;

    public SettingsService() {
        this(DatabaseManager.resolveDefaultAppDataDir().resolve("settings.properties"));
    }

    public SettingsService(Path settingsPath) {
        this.settingsPath = settingsPath;
        this.settings = load();
    }

    public AppSettings getSettings() {
        return settings;
    }

    public AppSettings load() {
        AppSettings loaded = new AppSettings();
        if (!Files.exists(settingsPath)) {
            return loaded;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(settingsPath)) {
            props.load(in);
            loaded.setLearnerName(props.getProperty("learner.name", "Botany Student"));
            loaded.setPreferredCameraIndex(Integer.parseInt(props.getProperty("camera.index", "0")));
            loaded.setArDetectionThreshold(Double.parseDouble(props.getProperty("ar.threshold", "0.70")));
            loaded.setAutoRotate3d(Boolean.parseBoolean(props.getProperty("view3d.autorotate", "true")));
            loaded.setShow3dLabels(Boolean.parseBoolean(props.getProperty("view3d.labels", "true")));
        } catch (Exception ignored) {
            // Fall back to safe defaults if file is malformed
        }
        this.settings = loaded;
        return loaded;
    }

    public void save(AppSettings newSettings) {
        this.settings = newSettings;
        try {
            Path parent = settingsPath.toAbsolutePath().getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            Properties props = new Properties();
            props.setProperty("learner.name", newSettings.getLearnerName());
            props.setProperty("camera.index", String.valueOf(newSettings.getPreferredCameraIndex()));
            props.setProperty("ar.threshold", String.valueOf(newSettings.getArDetectionThreshold()));
            props.setProperty("view3d.autorotate", String.valueOf(newSettings.isAutoRotate3d()));
            props.setProperty("view3d.labels", String.valueOf(newSettings.isShow3dLabels()));
            try (OutputStream out = Files.newOutputStream(settingsPath)) {
                props.store(out, "BotaniX AR User Settings");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save settings to " + settingsPath, e);
        }
    }
}
