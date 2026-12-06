package com.botanix.models;

/**
 * Represents a plant anatomy component (Root, Stem, Leaf, Flower, Fruit, Seed),
 * either general or specific to a plant species.
 */
public class PlantPart {
    private int id;
    private Integer plantId;
    private PartType partType;
    private String title;
    private String functionSummary;
    private String detailedDescription;
    private String illustrationPath;

    public PlantPart() {
    }

    public PlantPart(int id, Integer plantId, PartType partType, String title,
                     String functionSummary, String detailedDescription, String illustrationPath) {
        this.id = id;
        this.plantId = plantId;
        this.partType = partType;
        this.title = title;
        this.functionSummary = functionSummary;
        this.detailedDescription = detailedDescription;
        this.illustrationPath = illustrationPath;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public Integer getPlantId() { return plantId; }
    public void setPlantId(Integer plantId) { this.plantId = plantId; }

    public PartType getPartType() { return partType; }
    public void setPartType(PartType partType) { this.partType = partType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getFunctionSummary() { return functionSummary; }
    public void setFunctionSummary(String functionSummary) { this.functionSummary = functionSummary; }

    public String getDetailedDescription() { return detailedDescription; }
    public void setDetailedDescription(String detailedDescription) { this.detailedDescription = detailedDescription; }

    public String getIllustrationPath() { return illustrationPath; }
    public void setIllustrationPath(String illustrationPath) { this.illustrationPath = illustrationPath; }
}
