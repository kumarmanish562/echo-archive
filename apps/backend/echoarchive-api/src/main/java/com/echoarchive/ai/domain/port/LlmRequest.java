package com.echoarchive.ai.domain.port;

import com.echoarchive.ai.domain.model.Evidence;
import com.echoarchive.ai.domain.model.EvidenceSufficiency;

import java.util.List;

public record LlmRequest(
    String systemInstructions,
    String assembledContext,
    String question,
    String responseLanguage,
    String promptVersion,
    int maxOutputTokens,
    List<Evidence> evidenceItems,
    EvidenceSufficiency sufficiency,
    String correlationId
) {}
