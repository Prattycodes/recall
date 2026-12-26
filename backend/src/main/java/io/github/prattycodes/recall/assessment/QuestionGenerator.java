package io.github.prattycodes.recall.assessment;

public interface QuestionGenerator {

    GeneratedQuestion generate(String title, String topic, String content);
}
