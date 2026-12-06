# BotaniX AR

**An Interactive Java-Based Augmented Reality System for 3D Botanical Structure Exploration and Plant Anatomy Learning.**

BotaniX AR is a complete Java 17 desktop educational application built with **JavaFX 17**, **JavaFX 3D**, **Java Swing** (`SwingNode`), **OpenCV Java**, **SQLite (JDBC)**, and **Apache Maven**.

---

## Features Implemented

1. **JavaFX Dashboard (`MainDashboardController` / `DashboardHomeController`)**: Nature-inspired forest green and crisp white UI with sidebar navigation across 10 sections, live SQLite KPI cards, quick-access cards, and recent learning activity feed.
2. **AR Plant Explorer (`ARExplorerController` / `CameraService` / `MarkerDetector`)**: Windows DirectShow/MediaFoundation-compatible OpenCV webcam capture at 640×480 on a dedicated background thread with frame-drop protection, multi-camera selection, Pause/Resume/Stop controls, perspective-corrected 6×6 fiducial marker decoding + cached ORB/RANSAC homography against bundled marker cards, independent per-marker testing mode (`Test Marker` / `Test All 6`), and explicit **Demo Mode** when no webcam is connected.
3. **Interactive 3D Plant Models (`Plant3DModelFactory` / `InteractivePlant3DViewport` / `InteractivePlant3DView`)**: Six well-proportioned, auto-centered JavaFX 3D models (*Sunflower, Rose, Hibiscus, Tulsi, Mango, Neem*) with dynamic camera auto-fit on resize, 360-degree mouse orbit, scroll zoom, reset view, auto-spin, floating part callout labels, click-to-highlight anatomical parts, and automatic 2D botanical diagram fallback if Scene3D is unsupported.
4. **Plant Anatomy Explorer (`PlantAnatomyController`)**: Interactive exploration of **Full Plant, Root, Stem, Leaf, Flower, Fruit, and Seed** combining centered 3D models, native JavaFX scientific diagrams (`BotanicalIllustrationCanvas`), biological functions, and detailed descriptions.
5. **Searchable Plant Library (`PlantLibraryController`)**: Live keyword search, category filter, cached plant card thumbnails, full plant profile, and one-click navigation to 3D Explorer or Plant Anatomy.
6. **Java Swing Administration Panel (`AdminSwingPanel`)**: Integrated via `SwingNode` for real SQLite CRUD on plants, categories, marker ID uniqueness validation, and learning/quiz statistics.
7. **Learning Centre (`LearningCentreController`)**: Six structured botanical lessons (*Introduction to Botany, Root System, Stem Structure, Leaf Structure & Photosynthesis, Flower Structure & Reproduction, Fruit & Seed Development*) stored in SQLite with Learning Objectives, Explanation, Important Points, 3D model, botanical diagram, progress bar, and Previous / Repeat / Next / Complete controls.
8. **Quiz & Assessment (`QuizController`)**: 32 multiple-choice questions (4 options each) with instant answer evaluation, explanations, score percentage calculation, and SQLite performance history.
9. **Reports & Analytics (`ReportsController`)**: JavaFX `PieChart` (plants per category), `BarChart` (quiz scores), summary metrics, recent activity log, and CSV export.
10. **Settings (`SettingsController`)**: Learner name, preferred camera index, AR confidence threshold, 3D defaults, and local SQLite / OpenCV diagnostics.

---

## Prerequisites

- **Java Development Kit (JDK) 17** (Temurin / Adoptium / Oracle JDK 17)
- **Apache Maven 3.8+** (or Eclipse's embedded Maven / m2e)
- **Eclipse IDE for Java Developers** (2022-06 or newer recommended)
- Optional: A laptop or USB webcam for live AR scanning (**Demo Mode** works without a webcam)
- Internet access is required **only once** for Maven to download dependencies (`javafx`, `opencv`, `sqlite-jdbc`, `junit-jupiter`). Afterward, the application runs 100% offline.

---

## Eclipse IDE Import & Execution Instructions

Follow these exact steps to import and run BotaniX AR in Eclipse:

- **STEP 1:** Extract `BotaniX-AR-FIXED.zip` (or `BotaniX-AR.zip`) to a folder such as `C:\Projects\BotaniX-AR`.
- **STEP 2:** Open **Eclipse IDE**.
- **STEP 3:** Select **File → Import...**
- **STEP 4:** Expand **Maven** and select **Existing Maven Projects**, then click **Next**.
- **STEP 5:** Click **Browse...** and select the extracted `BotaniX-AR` root folder (containing `pom.xml`).
- **STEP 6:** Ensure `/pom.xml` is checked in the Projects list.
- **STEP 7:** Click **Finish**.
- **STEP 8:** Right-click the `BotaniX-AR` project in Package Explorer and select **Maven → Update Project...** (check *Force Update of Snapshots/Releases* if needed) and click **OK**.
- **STEP 9:** Wait for Maven dependency downloads (including OpenCV native JAR and JavaFX 17 libraries) to finish.
- **STEP 10:** Verify Java 17 is active: Right-click project → **Properties → Java Build Path → Libraries** (ensure JRE System Library is **JavaSE-17**) and **Java Compiler** compliance level is **17**.
- **STEP 11:** Open `src/main/java/com/botanix/Main.java`, right-click inside the editor, and choose **Run As → Java Application**.
  *(Note: `com.botanix.Main` delegates to `BotaniXApp` so JavaFX launches cleanly on Java 17 without needing custom `--module-path` VM arguments. Alternatively, run **Run As → Maven build...** with goal `javafx:run`.)*
- **STEP 12:** Verify the Dashboard opens, then open **AR Plant Explorer** to test your webcam or **Demo Mode**.

---

## Windows Command-Line Build & Run

From the extracted `BotaniX-AR` folder:

- **Build & Run Unit Tests:** Double-click `build.bat` or run:
  ```bat
  mvn clean test package
  ```
- **Launch Application:** Double-click `run.bat` or run:
  ```bat
  java -jar target\BotaniX-AR-1.0.0-shaded.jar
  ```
  or:
  ```bat
  mvn javafx:run
  ```

---

## Printable AR Marker Guide

Pre-generated printable marker PNGs are included in two convenient places:
- `resources/markers/` (easy access for printing)
- `src/main/resources/markers/` (bundled inside the application JAR)

Files included:
- `MK-SUN-01_Sunflower.png` — Sunflower (*Helianthus annuus*)
- `MK-ROS-02_Rose.png` — Rose (*Rosa indica*)
- `MK-HIB-03_Hibiscus.png` — Hibiscus (*Hibiscus rosa-sinensis*)
- `MK-TUL-04_Tulsi.png` — Tulsi (*Ocimum tenuiflorum*)
- `MK-MAN-05_Mango.png` — Mango (*Mangifera indica*)
- `MK-NEE-06_Neem.png` — Neem (*Azadirachta indica*)
- `ALL_MARKERS_PRINT_SHEET.png` — All 6 markers formatted on one sheet

**Printing Tips:**
1. Print on matte white A4/Letter paper (avoid glossy glare).
2. Keep the white quiet-zone border around each black square intact.
3. Hold the marker flat facing the webcam under even lighting, ~25–45 cm from the lens.
4. No printer? Open `ALL_MARKERS_PRINT_SHEET.png` on a phone screen with medium brightness, or use **Demo Mode** inside AR Plant Explorer!

See [MARKER_PRINTING_GUIDE.md](documentation/MARKER_PRINTING_GUIDE.md) for details.

---

## Troubleshooting

1. **Java Version Problems (`UnsupportedClassVersionError` or compiler errors):**
   Ensure `JAVA_HOME` points to JDK 17 (`java -version` shows `17.x`) and Eclipse uses **JavaSE-17** in *Preferences → Java → Installed JREs*.
2. **Maven Dependency Errors:**
   Ensure internet access is available for the first build, then run `mvn clean test -U` or in Eclipse **Maven → Update Project (Force Update)**.
3. **JavaFX Runtime Errors (`JavaFX runtime components are missing`):**
   Always run `com.botanix.Main` (not `BotaniXApp` directly) when launching via Eclipse **Run As → Java Application**, or run `mvn javafx:run`.
4. **OpenCV Native Library Errors:**
   BotaniX AR bundles OpenCV natives via `org.openpnp:opencv:4.9.0-0` and loads them automatically via `nu.pattern.OpenCV.loadLocally()`. Ensure your OS temp directory is writable so the native DLL/SO can extract.
5. **Webcam Permission / Unavailable Camera:**
   On Windows 11, check **Settings → Privacy & security → Camera** and allow desktop apps to access the camera. Close Zoom/Teams/Browser tabs using the webcam, select the camera index in **AR Plant Explorer**, or use **Demo Mode** to test OpenCV detection offline.
6. **SQLite Database Errors / Schema Upgrades:**
   The database is automatically created at `%USERPROFILE%\.botanix-ar\botanix.db`. Ensure your user home directory is writable. Existing databases automatically migrate the `learning_modules` `objectives` column while preserving your `plants`, `plant_categories`, `quiz_results`, and `activity_history` records. To reset to fresh initial seed data, close the app and delete `botanix.db`.
