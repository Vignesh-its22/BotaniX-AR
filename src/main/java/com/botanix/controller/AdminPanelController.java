package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.models.Plant;
import com.botanix.swing.AdminSwingPanel;
import javafx.embed.swing.SwingNode;
import javafx.fxml.FXML;

import javax.swing.SwingUtilities;

/**
 * Controller for Module 6: Embeds the Java Swing AdminSwingPanel inside JavaFX via SwingNode.
 */
public class AdminPanelController implements ViewLifecycle {

    @FXML private SwingNode swingNode;
    private AdminSwingPanel swingPanel;

    @FXML
    public void initialize() {
        AppContext ctx = AppContext.getInstance();
        SwingUtilities.invokeLater(() -> {
            swingPanel = new AdminSwingPanel(ctx.getPlantService(), ctx.getReportService());
            swingNode.setContent(swingPanel);
        });
    }

    @Override
    public void onViewActivated(Plant selectedPlant) {
        if (swingPanel != null) {
            SwingUtilities.invokeLater(swingPanel::reloadAllData);
        }
    }
}
