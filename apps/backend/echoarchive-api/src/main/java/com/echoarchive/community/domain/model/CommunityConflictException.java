package com.echoarchive.community.domain.model;

public class CommunityConflictException extends RuntimeException {
    public CommunityConflictException(String message) {
        super(message);
    }
}
