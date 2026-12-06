package com.botanix.models;

/**
 * Represents a botanical species stored in SQLite and mapped to an AR marker and 3D model.
 */
public class Plant {
    private int id;
    private String commonName;
    private String scientificName;
    private int categoryId;
    private String categoryName;
    private String description;
    private String habitat;
    private String uses;
    private String imagePath;
    private String markerCode;
    private String modelReference;
    private String createdAt;

    public Plant() {
    }

    public Plant(int id, String commonName, String scientificName, int categoryId, String categoryName,
                 String description, String habitat, String uses, String imagePath,
                 String markerCode, String modelReference, String createdAt) {
        this.id = id;
        this.commonName = commonName;
        this.scientificName = scientificName;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.description = description;
        this.habitat = habitat;
        this.uses = uses;
        this.imagePath = imagePath;
        this.markerCode = markerCode;
        this.modelReference = modelReference;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCommonName() { return commonName; }
    public void setCommonName(String commonName) { this.commonName = commonName; }

    public String getScientificName() { return scientificName; }
    public void setScientificName(String scientificName) { this.scientificName = scientificName; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getHabitat() { return habitat; }
    public void setHabitat(String habitat) { this.habitat = habitat; }

    public String getUses() { return uses; }
    public void setUses(String uses) { this.uses = uses; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public String getMarkerCode() { return markerCode; }
    public void setMarkerCode(String markerCode) { this.markerCode = markerCode; }

    public String getModelReference() { return modelReference; }
    public void setModelReference(String modelReference) { this.modelReference = modelReference; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return commonName + " (" + scientificName + ")";
    }
}
