package com.echoarchive.organization.api.dto;

/**
 * DTO for inviting member
 */
public record InviteMemberRequest(
    String email,
    String roleName
) {
}