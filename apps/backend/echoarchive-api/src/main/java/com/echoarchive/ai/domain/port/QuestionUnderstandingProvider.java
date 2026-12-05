package com.echoarchive.ai.domain.port;

public interface QuestionUnderstandingProvider {

    QuestionUnderstanding understand(String question, String conversationContext);
}
