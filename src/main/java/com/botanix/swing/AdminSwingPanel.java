package com.botanix.swing;

import com.botanix.models.Plant;
import com.botanix.models.PlantCategory;
import com.botanix.models.QuizResult;
import com.botanix.reports.ReportSummary;
import com.botanix.services.PlantService;
import com.botanix.services.ReportService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.Map;

/**
 * Module 6: Java Swing Administration Panel embedded inside JavaFX via SwingNode.
 * Provides full SQLite CRUD for plants, categories, marker ID management, and statistics.
 */
public class AdminSwingPanel extends JPanel {

    private static final Color FOREST_GREEN = new Color(27, 94, 32);
    private static final Color BOTANICAL_GREEN = new Color(46, 125, 50);
    private static final Color SOFT_SAGE = new Color(244, 250, 245);
    private static final Color CARD_BORDER = new Color(200, 230, 201);
    private static final Font HEADER_FONT = new Font("Segoe UI", Font.BOLD, 15);
    private static final Font LABEL_FONT = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 12);

    private final PlantService plantService;
    private final ReportService reportService;

    // Plant Management Components
    private final JTextField searchPlantField = new JTextField(20);
    private final DefaultTableModel plantTableModel;
    private final JTable plantTable;

    private final JTextField idField = new JTextField(6);
    private final JTextField commonNameField = new JTextField(18);
    private final JTextField scientificNameField = new JTextField(18);
    private final JComboBox<PlantCategory> categoryCombo = new JComboBox<>();
    private final JTextField markerCodeField = new JTextField(14);
    private final JComboBox<String> modelRefCombo = new JComboBox<>(new String[]{
            "MODEL_SUNFLOWER", "MODEL_ROSE", "MODEL_HIBISCUS", "MODEL_TULSI", "MODEL_MANGO", "MODEL_NEEM", "MODEL_GENERIC_PLANT"
    });
    private final JTextField imagePathField = new JTextField("/images/sunflower.png", 18);
    private final JTextField habitatField = new JTextField(22);
    private final JTextField usesField = new JTextField(22);
    private final JTextArea descriptionArea = new JTextArea(3, 22);

    // Category Management Components
    private final DefaultTableModel categoryTableModel;
    private final JTable categoryTable;
    private final JTextField catIdField = new JTextField(5);
    private final JTextField catNameField = new JTextField(18);
    private final JTextField catDescField = new JTextField(26);

    // Statistics Components
    private final JLabel statsBanner = new JLabel();
    private final DefaultTableModel statsCategoryModel;
    private final DefaultTableModel statsQuizModel;

    public AdminSwingPanel(PlantService plantService, ReportService reportService) {
        this.plantService = plantService;
        this.reportService = reportService;

        setLayout(new BorderLayout(10, 10));
        setBackground(SOFT_SAGE);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        plantTableModel = new DefaultTableModel(
                new String[]{"ID", "Common Name", "Scientific Name", "Category", "Marker ID", "3D Model"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        plantTable = styledTable(plantTableModel);

        categoryTableModel = new DefaultTableModel(new String[]{"ID", "Category Name", "Description"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        categoryTable = styledTable(categoryTableModel);

        statsCategoryModel = new DefaultTableModel(new String[]{"Category", "Registered Plants"}, 0);
        statsQuizModel = new DefaultTableModel(new String[]{"Quiz #", "Learner", "Topic", "Correct / Total", "Score %", "Timestamp"}, 0);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.addTab("Plant Records & Markers (CRUD)", buildPlantCrudTab());
        tabs.addTab("Plant Categories Management", buildCategoryTab());
        tabs.addTab("Learning & Quiz Statistics", buildStatsTab());

        add(buildHeaderBanner(), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        reloadAllData();
    }

    private JPanel buildHeaderBanner() {
        JPanel banner = new JPanel(new BorderLayout());
        banner.setBackground(FOREST_GREEN);
        banner.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JLabel title = new JLabel("BotaniX AR Administration Console (Java Swing + SQLite JDBC)");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));

        JButton refreshAllBtn = styledButton("Refresh All Records", Color.WHITE, FOREST_GREEN);
        refreshAllBtn.addActionListener(e -> reloadAllData());

        banner.add(title, BorderLayout.WEST);
        banner.add(refreshAllBtn, BorderLayout.EAST);
        return banner;
    }

    private JPanel buildPlantCrudTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(SOFT_SAGE);
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top search bar
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        searchBar.setBackground(Color.WHITE);
        searchBar.setBorder(BorderFactory.createLineBorder(CARD_BORDER));
        JLabel searchLbl = new JLabel("Search Plants / Marker ID:");
        searchLbl.setFont(LABEL_FONT);
        JButton searchBtn = styledButton("Search", BOTANICAL_GREEN, Color.WHITE);
        JButton showAllBtn = styledButton("Show All", new Color(232, 245, 233), FOREST_GREEN);
        searchBtn.addActionListener(e -> refreshPlantTable(searchPlantField.getText()));
        showAllBtn.addActionListener(e -> {
            searchPlantField.setText("");
            refreshPlantTable(null);
        });
        searchBar.add(searchLbl);
        searchBar.add(searchPlantField);
        searchBar.add(searchBtn);
        searchBar.add(showAllBtn);
        root.add(searchBar, BorderLayout.NORTH);

        // Center Table
        plantTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        plantTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populatePlantFormFromSelection();
            }
        });
        JScrollPane tableScroll = new JScrollPane(plantTable);
        tableScroll.setPreferredSize(new Dimension(560, 230));
        root.add(tableScroll, BorderLayout.CENTER);

        // Bottom Form
        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setBackground(Color.WHITE);
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));

        idField.setEditable(false);
        idField.setBackground(new Color(240, 244, 241));
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        modelRefCombo.setEditable(true);

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        addFormPair(formCard, g, 0, 0, "Plant ID:", idField);
        addFormPair(formCard, g, 2, 0, "Common Name*:", commonNameField);
        addFormPair(formCard, g, 4, 0, "Scientific Name*:", scientificNameField);

        addFormPair(formCard, g, 0, 1, "Category*:", categoryCombo);
        addFormPair(formCard, g, 2, 1, "Marker Code*:", markerCodeField);
        addFormPair(formCard, g, 4, 1, "3D Model Ref:", modelRefCombo);

        addFormPair(formCard, g, 0, 2, "Image Path:", imagePathField);
        addFormPair(formCard, g, 2, 2, "Habitat:", habitatField);
        addFormPair(formCard, g, 4, 2, "Uses:", usesField);

        g.gridx = 0;
        g.gridy = 3;
        g.gridwidth = 1;
        JLabel descLbl = new JLabel("Description*:");
        descLbl.setFont(LABEL_FONT);
        formCard.add(descLbl, g);

        g.gridx = 1;
        g.gridwidth = 5;
        g.weightx = 1.0;
        formCard.add(new JScrollPane(descriptionArea), g);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        btnRow.setBackground(Color.WHITE);
        JButton addBtn = styledButton("+ Add Plant", BOTANICAL_GREEN, Color.WHITE);
        JButton updateBtn = styledButton("Update Selected", new Color(2, 119, 189), Color.WHITE);
        JButton deleteBtn = styledButton("Delete Selected", new Color(198, 40, 40), Color.WHITE);
        JButton clearBtn = styledButton("Clear Form", new Color(232, 245, 233), FOREST_GREEN);

        addBtn.addActionListener(e -> handleAddPlant());
        updateBtn.addActionListener(e -> handleUpdatePlant());
        deleteBtn.addActionListener(e -> handleDeletePlant());
        clearBtn.addActionListener(e -> clearPlantForm());

        btnRow.add(clearBtn);
        btnRow.add(addBtn);
        btnRow.add(updateBtn);
        btnRow.add(deleteBtn);

        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 6;
        formCard.add(btnRow, g);

        root.add(formCard, BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildCategoryTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(SOFT_SAGE);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        categoryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        categoryTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && categoryTable.getSelectedRow() >= 0) {
                int r = categoryTable.getSelectedRow();
                catIdField.setText(String.valueOf(categoryTableModel.getValueAt(r, 0)));
                catNameField.setText(String.valueOf(categoryTableModel.getValueAt(r, 1)));
                catDescField.setText(String.valueOf(categoryTableModel.getValueAt(r, 2)));
            }
        });
        panel.add(new JScrollPane(categoryTable), BorderLayout.CENTER);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createLineBorder(CARD_BORDER));
        catIdField.setEditable(false);

        JButton addCatBtn = styledButton("+ Add Category", BOTANICAL_GREEN, Color.WHITE);
        JButton updCatBtn = styledButton("Update", new Color(2, 119, 189), Color.WHITE);
        JButton delCatBtn = styledButton("Delete", new Color(198, 40, 40), Color.WHITE);

        addCatBtn.addActionListener(e -> handleAddCategory());
        updCatBtn.addActionListener(e -> handleUpdateCategory());
        delCatBtn.addActionListener(e -> handleDeleteCategory());

        form.add(new JLabel("ID:"));
        form.add(catIdField);
        form.add(new JLabel("Name:"));
        form.add(catNameField);
        form.add(new JLabel("Description:"));
        form.add(catDescField);
        form.add(addCatBtn);
        form.add(updCatBtn);
        form.add(delCatBtn);

        panel.add(form, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildStatsTab() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(SOFT_SAGE);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        statsBanner.setFont(HEADER_FONT);
        statsBanner.setForeground(FOREST_GREEN);
        statsBanner.setAlignmentX(LEFT_ALIGNMENT);

        panel.add(statsBanner);
        panel.add(Box.createVerticalStrut(10));

        JLabel catLbl = new JLabel("Plants per Botanical Category:");
        catLbl.setFont(LABEL_FONT);
        panel.add(catLbl);
        JTable catStatsTable = styledTable(statsCategoryModel);
        JScrollPane s1 = new JScrollPane(catStatsTable);
        s1.setPreferredSize(new Dimension(600, 140));
        panel.add(s1);

        panel.add(Box.createVerticalStrut(10));
        JLabel quizLbl = new JLabel("Quiz Attempt Records (SQLite):");
        quizLbl.setFont(LABEL_FONT);
        panel.add(quizLbl);
        JTable quizStatsTable = styledTable(statsQuizModel);
        JScrollPane s2 = new JScrollPane(quizStatsTable);
        s2.setPreferredSize(new Dimension(600, 220));
        panel.add(s2);

        return panel;
    }

    private void addFormPair(JPanel panel, GridBagConstraints g, int col, int row, String labelText, java.awt.Component comp) {
        g.gridx = col;
        g.gridy = row;
        g.gridwidth = 1;
        g.weightx = 0.0;
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(LABEL_FONT);
        lbl.setForeground(FOREST_GREEN);
        panel.add(lbl, g);

        g.gridx = col + 1;
        g.weightx = 0.33;
        panel.add(comp, g);
    }

    private JTable styledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(BODY_FONT);
        table.setRowHeight(26);
        table.getTableHeader().setFont(LABEL_FONT);
        table.getTableHeader().setBackground(new Color(232, 245, 233));
        table.getTableHeader().setForeground(FOREST_GREEN);
        table.setSelectionBackground(new Color(200, 230, 201));
        table.setSelectionForeground(Color.BLACK);
        return table;
    }

    private JButton styledButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(LABEL_FONT);
        b.setFocusPainted(false);
        return b;
    }

    public void reloadAllData() {
        refreshCategories();
        refreshPlantTable(searchPlantField.getText());
        refreshStatistics();
    }

    private void refreshCategories() {
        List<PlantCategory> categories = plantService.getAllCategories();
        categoryCombo.removeAllItems();
        categoryTableModel.setRowCount(0);
        for (PlantCategory c : categories) {
            categoryCombo.addItem(c);
            categoryTableModel.addRow(new Object[]{c.getId(), c.getName(), c.getDescription()});
        }
    }

    private void refreshPlantTable(String keyword) {
        List<Plant> plants = (keyword == null || keyword.isBlank())
                ? plantService.getAllPlants()
                : plantService.searchPlants(keyword, null);
        plantTableModel.setRowCount(0);
        for (Plant p : plants) {
            plantTableModel.addRow(new Object[]{
                    p.getId(), p.getCommonName(), p.getScientificName(),
                    p.getCategoryName(), p.getMarkerCode(), p.getModelReference()
            });
        }
    }

    private void refreshStatistics() {
        ReportSummary summary = reportService.buildSummary();
        statsBanner.setText(String.format(
                "Plants: %d  |  Categories: %d  |  Lessons Done: %d/%d  |  Quizzes Taken: %d  |  Avg Quiz Score: %.1f%%",
                summary.getTotalPlants(), summary.getTotalCategories(),
                summary.getCompletedLearningModules(), summary.getTotalLearningModules(),
                summary.getCompletedQuizzes(), summary.getAverageQuizScore()
        ));

        statsCategoryModel.setRowCount(0);
        for (Map.Entry<String, Integer> e : summary.getPlantsByCategory().entrySet()) {
            statsCategoryModel.addRow(new Object[]{e.getKey(), e.getValue()});
        }

        statsQuizModel.setRowCount(0);
        for (QuizResult r : summary.getQuizHistory()) {
            statsQuizModel.addRow(new Object[]{
                    r.getId(), r.getStudentName(), r.getTopicFilter(),
                    r.getCorrectAnswers() + "/" + r.getTotalQuestions(),
                    String.format("%.1f%%", r.getScorePercentage()), r.getTakenAt()
            });
        }
    }

    private void populatePlantFormFromSelection() {
        int row = plantTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        int plantId = Integer.parseInt(String.valueOf(plantTableModel.getValueAt(row, 0)));
        plantService.getPlantById(plantId).ifPresent(p -> {
            idField.setText(String.valueOf(p.getId()));
            commonNameField.setText(p.getCommonName());
            scientificNameField.setText(p.getScientificName());
            markerCodeField.setText(p.getMarkerCode());
            modelRefCombo.setSelectedItem(p.getModelReference());
            imagePathField.setText(p.getImagePath());
            habitatField.setText(p.getHabitat());
            usesField.setText(p.getUses());
            descriptionArea.setText(p.getDescription());
            for (int i = 0; i < categoryCombo.getItemCount(); i++) {
                if (categoryCombo.getItemAt(i).getId() == p.getCategoryId()) {
                    categoryCombo.setSelectedIndex(i);
                    break;
                }
            }
        });
    }

    private Plant buildPlantFromForm(boolean includeId) {
        PlantCategory cat = (PlantCategory) categoryCombo.getSelectedItem();
        if (cat == null) {
            throw new IllegalArgumentException("Please create and select a plant category first.");
        }
        Plant p = new Plant();
        if (includeId) {
            if (idField.getText().isBlank()) {
                throw new IllegalArgumentException("Select a plant row from the table to update.");
            }
            p.setId(Integer.parseInt(idField.getText().trim()));
        }
        p.setCommonName(commonNameField.getText());
        p.setScientificName(scientificNameField.getText());
        p.setCategoryId(cat.getId());
        p.setMarkerCode(markerCodeField.getText());
        Object modelItem = modelRefCombo.getSelectedItem();
        p.setModelReference(modelItem != null ? modelItem.toString() : "MODEL_GENERIC_PLANT");
        p.setImagePath(imagePathField.getText());
        p.setHabitat(habitatField.getText());
        p.setUses(usesField.getText());
        p.setDescription(descriptionArea.getText());
        return p;
    }

    private void handleAddPlant() {
        try {
            Plant created = plantService.createPlant(buildPlantFromForm(false));
            reloadAllData();
            clearPlantForm();
            JOptionPane.showMessageDialog(this, "Plant added successfully: " + created.getCommonName(),
                    "Plant Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation / Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdatePlant() {
        try {
            Plant updated = buildPlantFromForm(true);
            if (plantService.updatePlant(updated)) {
                reloadAllData();
                JOptionPane.showMessageDialog(this, "Plant record updated successfully.",
                        "Plant Updated", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Update Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDeletePlant() {
        if (idField.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Select a plant from the table first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = Integer.parseInt(idField.getText().trim());
        String name = commonNameField.getText();
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete plant '" + name + "' (ID #" + id + ") from SQLite?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            try {
                plantService.deletePlant(id, name);
                reloadAllData();
                clearPlantForm();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Delete Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void clearPlantForm() {
        idField.setText("");
        commonNameField.setText("");
        scientificNameField.setText("");
        markerCodeField.setText("");
        imagePathField.setText("/images/sunflower.png");
        habitatField.setText("");
        usesField.setText("");
        descriptionArea.setText("");
        plantTable.clearSelection();
    }

    private void handleAddCategory() {
        try {
            PlantCategory cat = new PlantCategory(0, catNameField.getText(), catDescField.getText(), "leaf");
            plantService.createCategory(cat);
            reloadAllData();
            catIdField.setText("");
            catNameField.setText("");
            catDescField.setText("");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Category Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleUpdateCategory() {
        if (catIdField.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Select a category row first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            PlantCategory cat = new PlantCategory(
                    Integer.parseInt(catIdField.getText().trim()),
                    catNameField.getText(),
                    catDescField.getText(),
                    "leaf"
            );
            plantService.updateCategory(cat);
            reloadAllData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Category Update Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleDeleteCategory() {
        if (catIdField.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Select a category row first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int id = Integer.parseInt(catIdField.getText().trim());
            plantService.deleteCategory(id, catNameField.getText());
            reloadAllData();
            catIdField.setText("");
            catNameField.setText("");
            catDescField.setText("");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Category Delete Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
