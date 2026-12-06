package com.botanix.models;

import java.util.ArrayList;
import java.util.List;

/**
 * Multiple-choice quiz question with four answer options and an educational explanation.
 */
public class QuizQuestion {
    private int id;
    private String questionText;
    private String category;
    private String difficulty;
    private String explanation;
    private List<QuizOption> options = new ArrayList<>();

    public QuizQuestion() {
    }

    public QuizQuestion(int id, String questionText, String category, String difficulty, String explanation) {
        this.id = id;
        this.questionText = questionText;
        this.category = category;
        this.difficulty = difficulty;
        this.explanation = explanation;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public List<QuizOption> getOptions() { return options; }
    public void setOptions(List<QuizOption> options) { this.options = options; }

    public QuizOption getCorrectOption() {
        return options.stream().filter(QuizOption::isCorrect).findFirst().orElse(null);
    }
}
