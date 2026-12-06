# BotaniX AR — User Guide

## Navigating BotaniX AR

1. **Dashboard**: View total registered plants, plant categories, available 3D models, completed learning activities, and recent history. Use Quick Access cards to jump directly to any module.
2. **AR Plant Explorer**:
   - Select your webcam from the top dropdown (click **Scan** if you plugged in an external USB camera) and click **Start Camera**.
   - Hold a printed BotaniX AR marker flat in front of the webcam. When matched, the OpenCV scanner highlights the marker corners in green and loads the matching **3D Plant Model** and botanical profile on the right.
   - Use **Pause / Resume** to freeze a frame or **Stop** to release the webcam.
   - **No webcam available?** Use **Demo Mode**: choose any plant from the dropdown and click **Run OpenCV Marker Test**, or click **Load Image** to test OpenCV marker detection on any marker PNG/JPG file.
   - Interact with the 3D model by dragging with the mouse (360° rotation), scrolling (zoom), clicking any 3D part, or pressing the **Root / Stem / Leaf / Flower / Fruit / Seed** buttons.
3. **Plant Library**: Search plants by common name, scientific name, marker code, or uses, and filter by botanical category. Click **Open 3D Model** or **View Anatomy** on any plant profile.
4. **Plant Anatomy Explorer**: Pick a plant species and click **Root, Stem, Leaf, Flower, Fruit, or Seed** (or click directly on the 3D plant) to inspect its highlighted 3D structure, labeled botanical diagram, primary function, and detailed description. Click **Reset** to clear highlights.
5. **Learning Centre**: Work through the 6 structured lessons (covering Introduction to Botany, Root System, Stem Structure, Leaf Structure & Photosynthesis, Flower Structure & Reproduction, and Fruit & Seed Development) using **Previous**, **Repeat**, **Next**, and **Mark Lesson Completed**. Each lesson displays Learning Objectives, Detailed Explanation, Important Points, an interactive 3D plant model, and a 2D botanical illustration.
6. **Quiz & Assessment**: Choose a topic and question count (10, 20, or All 32 questions), select an option, click **Submit Answer** for immediate explanations, and click **Finish & Save Result** to store your score in SQLite.
7. **Reports**: Inspect category distribution (`PieChart`), quiz scores (`BarChart`), learning progress, and recent activities, or export a `.csv` report.
8. **Admin Panel (Java Swing)**: Add, update, or delete plants (with duplicate marker ID protection), manage botanical categories, and review learning statistics—all persisted immediately to SQLite.
9. **Settings**: Customize learner name, default camera index, AR detection threshold, and 3D viewport preferences.
