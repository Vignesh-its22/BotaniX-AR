# BotaniX AR — Automated & Manual Test Guide

## Automated JUnit 5 Test Suite

All Maven-executed unit and integration tests reside in `src/test/java/com/botanix/tests/`:

1. `DatabaseInitializationTest.java`: Validates creation of all 8 SQLite tables (`plants`, `plant_categories`, `plant_parts`, `learning_modules`, `quiz_questions`, `quiz_options`, `quiz_results`, `activity_history`) and idempotent seeding of 6 plants, 6 canonical parts, 8 learning modules, and 32 quiz questions.
2. `PlantCrudAndSearchTest.java`: Validates plant insertion, retrieval by ID/marker, updating, deletion, duplicate marker rejection, and keyword search.
3. `QuizServiceTest.java`: Validates quiz session evaluation, percentage scoring, and SQLite persistence in `quiz_results`.
4. `MarkerMappingAndDetectionTest.java`: Validates rotational Hamming distance separation across all 6 marker matrices and runs live OpenCV `MarkerDetector` recognition on all 6 printable marker cards (upright and rotated 90 degrees).

Run the automated suite with:
```bat
mvn clean test
```

## Manual Webcam & GUI Verification Checklist

1. Launch via Eclipse (`Main.java` -> *Run As -> Java Application*) or `run.bat`.
2. Verify all 4 Dashboard KPI cards and Recent Activities list load from SQLite.
3. Open **AR Plant Explorer**:
   - Select your webcam and click **Start Camera** (or test **Demo Mode -> Run OpenCV Marker Test** if no physical camera is attached).
   - Hold a printed marker from `resources/markers/` in front of the webcam and verify the green quad overlay and matching 3D plant model appear.
   - Verify **Pause / Resume** and **Stop** release the webcam cleanly.
4. Open **Plant Anatomy**, click Root/Stem/Leaf/Flower/Fruit/Seed, and confirm 3D part highlighting + diagram updates.
5. Open **Admin Panel (Java Swing)**, add/update/delete a test plant, and verify the Plant Library and Dashboard counts update immediately.
6. Complete a **Quiz**, save the score, and verify it appears in **Reports** charts.
