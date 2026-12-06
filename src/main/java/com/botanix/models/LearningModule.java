package com.botanix.models;

/**
 * Structured botanical lesson stored in SQLite for the Learning Centre.
 */
public class LearningModule {
    private int id;
    private int orderIndex;
    private String title;
    private String topicKey;
    private String summary;
    private String objectives;
    private String contentBody;
    private String keyPoints;
    private PartType relatedPartType;
    private String relatedModelRef;
    private boolean completed;

    public LearningModule() {
    }

    public LearningModule(int id, int orderIndex, String title, String topicKey, String summary,
                          String objectives, String contentBody, String keyPoints,
                          PartType relatedPartType, String relatedModelRef, boolean completed) {
        this.id = id;
        this.orderIndex = orderIndex;
        this.title = title;
        this.topicKey = topicKey;
        this.summary = summary;
        this.objectives = objectives;
        this.contentBody = contentBody;
        this.keyPoints = keyPoints;
        this.relatedPartType = relatedPartType;
        this.relatedModelRef = relatedModelRef;
        this.completed = completed;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getOrderIndex() { return orderIndex; }
    public void setOrderIndex(int orderIndex) { this.orderIndex = orderIndex; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getTopicKey() { return topicKey; }
    public void setTopicKey(String topicKey) { this.topicKey = topicKey; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getObjectives() { return objectives; }
    public void setObjectives(String objectives) { this.objectives = objectives; }

    public String getContentBody() { return contentBody; }
    public void setContentBody(String contentBody) { this.contentBody = contentBody; }

    public String getKeyPoints() { return keyPoints; }
    public void setKeyPoints(String keyPoints) { this.keyPoints = keyPoints; }

    public PartType getRelatedPartType() { return relatedPartType; }
    public void setRelatedPartType(PartType relatedPartType) { this.relatedPartType = relatedPartType; }

    public String getRelatedModelRef() { return relatedModelRef; }
    public void setRelatedModelRef(String relatedModelRef) { this.relatedModelRef = relatedModelRef; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
}
