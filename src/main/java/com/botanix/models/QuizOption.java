package com.botanix.models;

/**
 * Single answer choice belonging to a QuizQuestion.
 */
public class QuizOption {
    private int id;
    private int questionId;
    private int optionIndex;
    private String optionText;
    private boolean correct;

    public QuizOption() {
    }

    public QuizOption(int id, int questionId, int optionIndex, String optionText, boolean correct) {
        this.id = id;
        this.questionId = questionId;
        this.optionIndex = optionIndex;
        this.optionText = optionText;
        this.correct = correct;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getQuestionId() { return questionId; }
    public void setQuestionId(int questionId) { this.questionId = questionId; }

    public int getOptionIndex() { return optionIndex; }
    public void setOptionIndex(int optionIndex) { this.optionIndex = optionIndex; }

    public String getOptionText() { return optionText; }
    public void setOptionText(String optionText) { this.optionText = optionText; }

    public boolean isCorrect() { return correct; }
    public void setCorrect(boolean correct) { this.correct = correct; }
}
