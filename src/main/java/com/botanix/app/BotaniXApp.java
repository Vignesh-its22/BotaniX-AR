package com.botanix.app;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.InputStream;
import java.util.Objects;

/**
 * Primary JavaFX Application class loading the BotaniX AR desktop shell.
 */
public class BotaniXApp extends Application {

    public static void launchApp(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        AppContext context = AppContext.getInstance();

        FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                getClass().getResource("/fxml/main-dashboard.fxml"),
                "Missing /fxml/main-dashboard.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root, 1280, 800);
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/css/botanix.css"),
                "Missing /css/botanix.css").toExternalForm());

        try (InputStream iconStream = getClass().getResourceAsStream("/icons/botanix-icon.png")) {
            if (iconStream != null) {
                primaryStage.getIcons().add(new Image(iconStream));
            }
        }

        primaryStage.setTitle("BotaniX AR — Interactive 3D Botanical & Plant Anatomy Explorer");
        primaryStage.setMinWidth(1060);
        primaryStage.setMinHeight(700);
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(event -> {
            context.shutdown();
            Platform.exit();
            System.exit(0);
        });
        primaryStage.show();
    }

    @Override
    public void stop() {
        AppContext.getInstance().shutdown();
    }
}
