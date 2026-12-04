package com.echoarchive.media.api.dto;

import java.util.List;

public record MediaListResponse(
    List<MediaResponse> items,
    int total,
    int page,
    int size
) {}
