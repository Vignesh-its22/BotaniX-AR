package com.botanix.models;

/**
 * Persisted attempt summary for a completed quiz session.
 */
public class QuizResult {
    private int id;
    private String studentName;
    private String topicFilter;
    private int totalQuestions;
    private int correctAnswers;
    private double scorePercentage;
    private String takenAt;

    public QuizResult() {
    }

    public QuizResult(int id, String studentName, String topicFilter, int totalQuestions,
                      int correctAnswers, double scorePercentage, String takenAt) {
        this.id = id;
        this.studentName = studentName;
        this.topicFilter = topicFilter;
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;
        this.scorePercentage = scorePercentage;
        this.takenAt = takenAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getTopicFilter() { return topicFilter; }
    public void setTopicFilter(String topicFilter) { this.topicFilter = topicFilter; }

    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }

    public int getCorrectAnswers() { return correctAnswers; }
    public void setCorrectAnswers(int correctAnswers) { this.correctAnswers = correctAnswers; }

    public double getScorePercentage() { return scorePercentage; }
    public void setScorePercentage(double scorePercentage) { this.scorePercentage = scorePercentage; }

    public String getTakenAt() { return takenAt; }
    public void setTakenAt(String takenAt) { this.takenAt = takenAt; }
}
