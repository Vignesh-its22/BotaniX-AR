package com.botanix.models;

/**
 * Logged learning, AR scan, quiz, or admin activity entry.
 */
public class ActivityRecord {
    private int id;
    private String activityType;
    private String description;
    private String relatedEntity;
    private String timestamp;

    public ActivityRecord() {
    }

    public ActivityRecord(int id, String activityType, String description, String relatedEntity, String timestamp) {
        this.id = id;
        this.activityType = activityType;
        this.description = description;
        this.relatedEntity = relatedEntity;
        this.timestamp = timestamp;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getActivityType() { return activityType; }
    public void setActivityType(String activityType) { this.activityType = activityType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getRelatedEntity() { return relatedEntity; }
    public void setRelatedEntity(String relatedEntity) { this.relatedEntity = relatedEntity; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
}
