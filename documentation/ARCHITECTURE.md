# BotaniX AR — System Architecture Documentation

## 1. Architectural Overview

BotaniX AR follows a modular, layered MVC-inspired desktop architecture in Java 17:

- **Entry & Shell (`com.botanix`, `com.botanix.app`)**:
  - `Main` initializes OpenCV natives and launches `BotaniXApp` without subclassing `Application` directly, ensuring classpath execution works in Eclipse IDE without extra `--module-path` flags.
  - `AppContext` wires DAOs, Services, `MarkerDetector`, `CameraManager`, and cross-module navigation callbacks.
- **Domain Models (`com.botanix.models`)**:
  - `Plant`, `PlantCategory`, `PlantPart`, `PartType`, `LearningModule`, `QuizQuestion`, `QuizOption`, `QuizResult`, `ActivityRecord`, `AppSettings`.
- **Persistence Layer (`com.botanix.database`)**:
  - `DatabaseManager` resolves the writable user data directory (`~/.botanix-ar/botanix.db`, overridable via `-Dbotanix.db.path`) and enforces `PRAGMA foreign_keys = ON`.
  - `DatabaseInitializer` creates all 8 tables and seeds categories, 6 botanical species, 6 general plant anatomy parts, 8 learning modules, and 32 quiz questions (4 options each).
  - DAOs (`PlantDao`, `CategoryDao`, `PlantPartDao`, `LearningModuleDao`, `QuizDao`, `ActivityDao`) use `PreparedStatement` exclusively.
- **Service Layer (`com.botanix.services`, `com.botanix.quiz`, `com.botanix.reports`)**:
  - `PlantService` enforces marker uniqueness, logs activities, and broadcasts live change events to refresh JavaFX views after Swing Admin edits.
  - `LearningService`, `QuizService`, `ReportService`, `SettingsService` encapsulate lesson progress, automated quiz grading, chart aggregations, and user preferences.
- **Computer Vision & AR Pipeline (`com.botanix.vision`, `com.botanix.camera`, `com.botanix.ar`)**:
  - `CameraManager` acquires webcam frames on a dedicated daemon thread (`VideoCapture`), applies UI back-pressure (`AtomicBoolean uiBusy`) so the JavaFX Application Thread never stalls, and releases hardware cleanly on module exit or shutdown.
  - `MarkerDetector` implements a two-stage OpenCV pipeline:
    1. **Perspective-Corrected Fiducial Quad Decoding**: Adaptive threshold → contour approximation → convex quad ordering → `getPerspectiveTransform` + `warpPerspective` → Otsu binary sampling of the 6x6 matrix (black outer ring + 4x4 rotation-invariant asymmetric bit code).
    2. **ORB + RANSAC Homography Fallback**: `ORB` descriptors + `BFMatcher` + `Calib3d.findHomography` against canonical marker templates.
- **3D & Botanical Visualization (`com.botanix.javafx`)**:
  - `Plant3DModelFactory` constructs multi-part 3D assemblies (`ROOT`, `STEM`, `LEAF`, `FLOWER`, `FRUIT`, `SEED`) using JavaFX 3D `Cylinder`, `Sphere`, `Box`, and custom `TriangleMesh` geometries.
  - `InteractivePlant3DViewport` renders the 3D scene inside a `SubScene` with 360-degree mouse orbit, scroll zoom, click-picking part highlighting, and 3D-to-2D projected part callout badges.
- **Presentation Layer (`com.botanix.controller`, `com.botanix.swing`, `src/main/resources/fxml/`)**:
  - 9 JavaFX FXML modules styled via `botanix.css`.
  - `AdminSwingPanel` (`JPanel`) embedded inside `AdminPanelController` via `javafx.embed.swing.SwingNode`, bridging Swing EDT and JavaFX Application Thread safely.

## 2. Tracking & Scope Notes

- Marker detection triggers the matched plant's interactive 3D viewport alongside live OpenCV bounding-quad, corner-bracket, and species-label overlays on the webcam feed. Full 6-DoF camera-calibrated 3D pose projection onto the raw video background is intentionally represented as a stable marker-triggered 3D inspection viewport so students can rotate, zoom, and click individual anatomical parts smoothly without jitter.
