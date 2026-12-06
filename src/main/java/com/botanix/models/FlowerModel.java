package com.botanix.models;

import java.util.Objects;

/**
 * Immutable catalog metadata describing an interactive 3D AR flower variety.
 */
public class FlowerModel {

    private final String id;
    private final String name;
    private final String scientificName;
    private final String primaryColorHex;
    private final String centerColorHex;
    private final String linkedMarkerCode;
    private final String description;

    public FlowerModel(String id, String name, String scientificName,
                       String primaryColorHex, String centerColorHex,
                       String linkedMarkerCode, String description) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.scientificName = scientificName;
        this.primaryColorHex = primaryColorHex;
        this.centerColorHex = centerColorHex;
        this.linkedMarkerCode = linkedMarkerCode;
        this.description = description;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getScientificName() { return scientificName; }
    public String getPrimaryColorHex() { return primaryColorHex; }
    public String getCenterColorHex() { return centerColorHex; }
    public String getLinkedMarkerCode() { return linkedMarkerCode; }
    public String getDescription() { return description; }

    @Override
    public String toString() {
        return name;
    }
}
