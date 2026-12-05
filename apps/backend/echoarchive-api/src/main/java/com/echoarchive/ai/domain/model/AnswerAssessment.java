package com.echoarchive.ai.domain.model;

import java.util.List;

public record AnswerAssessment(
    AnswerStatus answerStatus,
    double groundednessScore,
    double citationPrecision,
    double citationCoverage,
    boolean conflictDetected,
    int rejectedCitationCount,
    int unsupportedClaimCount,
    List<String> validationWarnings
) {}
