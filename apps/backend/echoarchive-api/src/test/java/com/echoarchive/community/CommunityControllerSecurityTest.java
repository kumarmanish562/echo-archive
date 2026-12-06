package com.echoarchive.community;

import com.echoarchive.community.api.*;
import com.echoarchive.community.config.CommunityProperties;
import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.service.*;
import com.echoarchive.shared.config.SecurityConfig;
import com.echoarchive.shared.config.WebMvcConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
    CommunityProfileController.class,
    DiscussionController.class,
    AnnotationController.class,
    ContributionController.class,
    ReviewController.class,
    ReportController.class,
    NotificationController.class
})
@Import({SecurityConfig.class, WebMvcConfig.class, CommunityExceptionHandler.class, CommunityProperties.class})
@ActiveProfiles("test")
class CommunityControllerSecurityTest {

    @Autowired private MockMvc mockMvc;

    @MockBean private CommunityProfileService profileService;
    @MockBean private DiscussionService discussionService;
    @MockBean private AnnotationService annotationService;
    @MockBean private ContributionAndReviewService contributionService;
    @MockBean private ModerationService moderationService;
    @MockBean private CommunityNotificationService notificationService;
    @MockBean private CommunityAuthorizationPort authorizationPort;
    @MockBean private JwtDecoder springJwtDecoder;

    @Test
    void rejectsUnauthenticatedRequestsOnCommunityAndAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/community/discussions"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/community/reports"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "11111111-1111-1111-1111-111111111111")
    void enforcesOwnershipReviewConflictAndProblemDetailResponses() throws Exception {
        UUID commentId = UUID.randomUUID();
        doThrow(new AccessDeniedException("User cannot edit another user's comment"))
            .when(discussionService).editOwnComment(any(), any(), any());

        mockMvc.perform(patch("/api/v1/community/comments/" + commentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"Attempted edit\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Access Denied"))
            .andExpect(jsonPath("$.correlationId").exists());

        UUID approvedContribId = UUID.randomUUID();
        doThrow(new CommunityConflictException("Contribution in status APPROVED cannot be modified"))
            .when(contributionService).updateDraft(any(), any(), any(), any(), any());

        mockMvc.perform(patch("/api/v1/community/contributions/" + approvedContribId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Updated\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Conflict"));
    }

    @Test
    @WithMockUser(username = "11111111-1111-1111-1111-111111111111")
    void moderationReportsNeverExposePrivateReporterIdentity() throws Exception {
        UUID orgId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        when(moderationService.submitReport(any(), any(), any(), any(), any(), any()))
            .thenReturn(new ModerationReport(
                UUID.randomUUID(), orgId, UUID.randomUUID(),
                ReportTargetType.COMMENT, targetId, ReportReason.SPAM,
                "Spam link", ReportStatus.OPEN, null, Instant.now(), null
            ));

        mockMvc.perform(post("/api/v1/community/reports")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"COMMENT\",\"targetId\":\"" + targetId + "\",\"reason\":\"SPAM\",\"description\":\"Spam link\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reporterId").doesNotExist())
            .andExpect(jsonPath("$.status").value("OPEN"));

        doThrow(new AccessDeniedException("Moderator permission required"))
            .when(moderationService).listReports(any(), any(), anyBoolean(), any(), anyInt(), anyInt());

        mockMvc.perform(get("/api/v1/admin/community/reports"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "11111111-1111-1111-1111-111111111111")
    void returnsNotificationsOnlyForAuthenticatedOwner() throws Exception {
        when(notificationService.listMyNotifications(any(), anyBoolean(), anyInt(), anyInt()))
            .thenReturn(List.of(new CommunityNotification(
                UUID.randomUUID(), UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "CONTRIBUTION_APPROVED", "Approved", "Your contribution was approved",
                "CONTRIBUTION", UUID.randomUUID(), null, Instant.now()
            )));

        mockMvc.perform(get("/api/v1/community/notifications"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].notificationType").value("CONTRIBUTION_APPROVED"));
    }
}
