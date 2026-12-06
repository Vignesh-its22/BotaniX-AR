package com.botanix.quiz;

import com.botanix.models.QuizOption;
import com.botanix.models.QuizQuestion;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds state for an active quiz attempt, selected answers, and score calculation.
 */
public class QuizSession {
    private final List<QuizQuestion> questions;
    private final Map<Integer, Integer> selectedOptionByQuestionId = new HashMap<>();
    private final String topicFilter;
    private int currentIndex = 0;

    public QuizSession(List<QuizQuestion> questions, String topicFilter) {
        this.questions = Collections.unmodifiableList(questions);
        this.topicFilter = topicFilter;
    }

    public List<QuizQuestion> getQuestions() { return questions; }
    public String getTopicFilter() { return topicFilter; }
    public int getCurrentIndex() { return currentIndex; }
    public int getTotalQuestions() { return questions.size(); }

    public QuizQuestion getCurrentQuestion() {
        if (questions.isEmpty() || currentIndex < 0 || currentIndex >= questions.size()) {
            return null;
        }
        return questions.get(currentIndex);
    }

    public boolean hasNext() { return currentIndex + 1 < questions.size(); }
    public boolean hasPrevious() { return currentIndex > 0; }

    public void next() {
        if (hasNext()) {
            currentIndex++;
        }
    }

    public void previous() {
        if (hasPrevious()) {
            currentIndex--;
        }
    }

    public void recordAnswer(int questionId, int optionIndex) {
        selectedOptionByQuestionId.put(questionId, optionIndex);
    }

    public Integer getSelectedOptionIndex(int questionId) {
        return selectedOptionByQuestionId.get(questionId);
    }

    public int getAnsweredCount() {
        return selectedOptionByQuestionId.size();
    }

    public int calculateCorrectCount() {
        int correct = 0;
        for (QuizQuestion q : questions) {
            Integer chosen = selectedOptionByQuestionId.get(q.getId());
            if (chosen == null) {
                continue;
            }
            for (QuizOption opt : q.getOptions()) {
                if (opt.isCorrect() && opt.getOptionIndex() == chosen) {
                    correct++;
                    break;
                }
            }
        }
        return correct;
    }

    public double calculateScorePercentage() {
        if (questions.isEmpty()) {
            return 0.0;
        }
        return Math.round((calculateCorrectCount() * 1000.0) / questions.size()) / 10.0;
    }
}
