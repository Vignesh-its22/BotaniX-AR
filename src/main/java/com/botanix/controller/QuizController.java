package com.botanix.controller;

import com.botanix.app.AppContext;
import com.botanix.models.Plant;
import com.botanix.models.QuizOption;
import com.botanix.models.QuizQuestion;
import com.botanix.models.QuizResult;
import com.botanix.quiz.QuizSession;
import com.botanix.services.QuizService;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleGroup;

import java.util.List;

/**
 * Controller for Module 8: Interactive Quiz & Assessment with 32+ SQLite questions.
 */
public class QuizController implements ViewLifecycle {

    @FXML private ComboBox<String> topicCombo;
    @FXML private ComboBox<String> countCombo;
    @FXML private Label questionBankBadge;

    @FXML private Label questionCounterLabel;
    @FXML private Label difficultyPill;
    @FXML private Label liveScorePill;
    @FXML private ProgressBar quizProgressBar;
    @FXML private Label questionTextLabel;

    @FXML private RadioButton opt1Radio;
    @FXML private RadioButton opt2Radio;
    @FXML private RadioButton opt3Radio;
    @FXML private RadioButton opt4Radio;

    @FXML private Label feedbackBannerLabel;
    @FXML private Button btnCheckAnswer;
    @FXML private Button btnNextQuestion;
    @FXML private Button btnFinishQuiz;

    @FXML private Label summaryBannerLabel;
    @FXML private TableView<QuizResult> historyTable;
    @FXML private TableColumn<QuizResult, String> colTopic;
    @FXML private TableColumn<QuizResult, String> colScore;
    @FXML private TableColumn<QuizResult, String> colPercent;
    @FXML private TableColumn<QuizResult, String> colDate;

    private final ToggleGroup optionGroup = new ToggleGroup();
    private QuizSession session;
    private boolean currentSubmitted = false;

    @FXML
    public void initialize() {
        opt1Radio.setToggleGroup(optionGroup);
        opt2Radio.setToggleGroup(optionGroup);
        opt3Radio.setToggleGroup(optionGroup);
        opt4Radio.setToggleGroup(optionGroup);

        colTopic.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTopicFilter()));
        colScore.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCorrectAnswers() + "/" + c.getValue().getTotalQuestions()));
        colPercent.setCellValueFactory(c -> new SimpleStringProperty(
                String.format("%.1f%%", c.getValue().getScorePercentage())));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTakenAt()));

        countCombo.getItems().setAll("10 Questions", "20 Questions", "All Questions");
        countCombo.getSelectionModel().select(0);

        refreshTopicsAndHistory();
        handleStartQuiz();
    }

    @Override
    public void onViewActivated(Plant selectedPlant) {
        refreshTopicsAndHistory();
    }

    private void refreshTopicsAndHistory() {
        QuizService qs = AppContext.getInstance().getQuizService();
        int totalQ = qs.getTotalQuestionCount();
        questionBankBadge.setText(totalQ + " Questions Available");

        String currentTopic = topicCombo.getSelectionModel().getSelectedItem();
        topicCombo.getItems().setAll("All Topics");
        topicCombo.getItems().addAll(qs.getQuizCategories());
        topicCombo.getSelectionModel().select(currentTopic != null ? currentTopic : "All Topics");

        historyTable.getItems().setAll(qs.getPerformanceHistory());
    }

    @FXML
    private void handleStartQuiz() {
        String topic = topicCombo.getSelectionModel().getSelectedItem();
        String countChoice = countCombo.getSelectionModel().getSelectedItem();
        int limit = 10;
        if ("20 Questions".equals(countChoice)) {
            limit = 20;
        } else if ("All Questions".equals(countChoice)) {
            limit = 100;
        }

        session = AppContext.getInstance().getQuizService().startSession(topic, limit);
        summaryBannerLabel.setText("Active Quiz: " + session.getTotalQuestions() + " questions (" + session.getTopicFilter() + ")");
        renderQuestion();
    }

    private void renderQuestion() {
        if (session == null || session.getTotalQuestions() == 0) {
            questionTextLabel.setText("No questions available for the selected topic.");
            btnCheckAnswer.setDisable(true);
            btnNextQuestion.setDisable(true);
            btnFinishQuiz.setDisable(true);
            return;
        }

        QuizQuestion q = session.getCurrentQuestion();
        int idx = session.getCurrentIndex();
        int total = session.getTotalQuestions();

        questionCounterLabel.setText("Question " + (idx + 1) + " of " + total);
        difficultyPill.setText(q.getCategory() + " • " + q.getDifficulty());
        liveScorePill.setText("Correct: " + session.calculateCorrectCount() + "/" + total);
        quizProgressBar.setProgress((double) (idx + 1) / total);
        questionTextLabel.setText(q.getQuestionText());

        List<QuizOption> opts = q.getOptions();
        RadioButton[] radios = {opt1Radio, opt2Radio, opt3Radio, opt4Radio};
        optionGroup.selectToggle(null);
        for (int i = 0; i < radios.length; i++) {
            if (i < opts.size()) {
                radios[i].setText(opts.get(i).getOptionText());
                radios[i].setUserData(opts.get(i));
                radios[i].setVisible(true);
                radios[i].setDisable(false);
            } else {
                radios[i].setVisible(false);
            }
        }

        currentSubmitted = false;
        feedbackBannerLabel.setVisible(false);
        feedbackBannerLabel.setManaged(false);
        btnCheckAnswer.setDisable(false);
        btnNextQuestion.setDisable(true);
        btnFinishQuiz.setDisable(session.hasNext());
    }

    @FXML
    private void handleSubmitAnswer() {
        if (session == null || currentSubmitted || optionGroup.getSelectedToggle() == null) {
            return;
        }
        QuizQuestion q = session.getCurrentQuestion();
        QuizOption chosen = (QuizOption) optionGroup.getSelectedToggle().getUserData();
        session.recordAnswer(q.getId(), chosen.getOptionIndex());
        currentSubmitted = true;

        opt1Radio.setDisable(true);
        opt2Radio.setDisable(true);
        opt3Radio.setDisable(true);
        opt4Radio.setDisable(true);

        boolean correct = chosen.isCorrect();
        QuizOption right = q.getCorrectOption();
        String rightText = right != null ? right.getOptionText() : "";

        if (correct) {
            feedbackBannerLabel.setText("✔ Correct! " + q.getExplanation());
            feedbackBannerLabel.setStyle("-fx-background-color: #E8F5E9; -fx-text-fill: #1B5E20; " +
                    "-fx-border-color: #81C784; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 12; -fx-font-weight: bold;");
        } else {
            feedbackBannerLabel.setText("✘ Incorrect. Correct answer: " + rightText + "\nExplanation: " + q.getExplanation());
            feedbackBannerLabel.setStyle("-fx-background-color: #FFEBEE; -fx-text-fill: #B71C1C; " +
                    "-fx-border-color: #E57373; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10 12; -fx-font-weight: bold;");
        }
        feedbackBannerLabel.setVisible(true);
        feedbackBannerLabel.setManaged(true);

        liveScorePill.setText("Correct: " + session.calculateCorrectCount() + "/" + session.getTotalQuestions());
        btnCheckAnswer.setDisable(true);
        btnNextQuestion.setDisable(!session.hasNext());
        btnFinishQuiz.setDisable(session.hasNext());
    }

    @FXML
    private void handleNextQuestion() {
        if (session != null && session.hasNext()) {
            session.next();
            renderQuestion();
        }
    }

    @FXML
    private void handleFinishQuiz() {
        if (session == null) {
            return;
        }
        String learner = AppContext.getInstance().getSettingsService().getSettings().getLearnerName();
        QuizResult saved = AppContext.getInstance().getQuizService().submitSession(learner, session);
        summaryBannerLabel.setText(String.format(
                "Final Score Saved: %d / %d (%.1f%%) — %s",
                saved.getCorrectAnswers(), saved.getTotalQuestions(), saved.getScorePercentage(), saved.getTopicFilter()));
        refreshTopicsAndHistory();
        btnFinishQuiz.setDisable(true);
    }
}
