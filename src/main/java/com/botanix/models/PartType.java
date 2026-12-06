package com.botanix.models;

/**
 * Canonical botanical plant part categories explored across 3D models and anatomy lessons.
 */
public enum PartType {
    ROOT("Root", "Anchorage & Absorption"),
    STEM("Stem", "Structural Support & Transport"),
    LEAF("Leaf", "Photosynthesis & Gas Exchange"),
    FLOWER("Flower", "Sexual Reproduction & Pollination"),
    FRUIT("Fruit", "Seed Protection & Dispersal"),
    SEED("Seed", "Embryo & Germination");

    private final String displayName;
    private final String shortRole;

    PartType(String displayName, String shortRole) {
        this.displayName = displayName;
        this.shortRole = shortRole;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getShortRole() {
        return shortRole;
    }

    public static PartType fromString(String value) {
        if (value == null) {
            return ROOT;
        }
        for (PartType type : values()) {
            if (type.name().equalsIgnoreCase(value.trim())
                    || type.displayName.equalsIgnoreCase(value.trim())) {
                return type;
            }
        }
        return ROOT;
    }
}
