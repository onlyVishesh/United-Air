package com.infy.unitedair.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Final, user-facing answer produced by the {@code SynthesisAgent} after
 * merging the Tools agent and Knowledge agent outputs.
 */
public class SynthesisResult {

    private String answer;
    private List<String> followUpQuestions = new ArrayList<>();

    public SynthesisResult() {
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public List<String> getFollowUpQuestions() {
        return followUpQuestions;
    }

    public void setFollowUpQuestions(List<String> followUpQuestions) {
        this.followUpQuestions = followUpQuestions;
    }
}
