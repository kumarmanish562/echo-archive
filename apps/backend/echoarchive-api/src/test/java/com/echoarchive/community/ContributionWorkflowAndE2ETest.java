package com.echoarchive.community;

import com.echoarchive.community.DiscussionAndAnnotationTest.InMemoryCommunityRepo;
import com.echoarchive.community.config.CommunityProperties;
import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.domain.port.*;
import com.echoarchive.community.domain.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end verification of community contribution submission, clarification loop,
 * reviewer authorization, self-approval blocking, archive version creation,
 * stale-annotation detection, moderation governance, idempotency, and audit history.
 */
class ContributionWorkflowAndE2ETest {

    private UUID orgA;
    private UUID orgB;
    private UUID contributor;
    private UUID reviewerOrgA;
    private UUID reviewerOrgB;
    private UUID moderatorOrgA;
    private UUID archiveRecordId;

    private AtomicInteger archiveVersion;
    private AtomicReference<String> archiveDescription;
    private Map<Integer, String> archiveVersionSnapshots;
    private List<String> publishedOutboxTopics;

    private InMemoryCommunityRepo repo;
    private AnnotationService annotationService;
    private ContributionAndReviewService contributionService;
    private ModerationService moderationService;
    private CommunityNotificationService notificationService;
    private CommunityProfileService profileService;

    @BeforeEach
    void setUp() {
        orgA = UUID.randomUUID();
        orgB = UUID.randomUUID();
        contributor = UUID.randomUUID();
        reviewerOrgA = UUID.randomUUID();
        reviewerOrgB = UUID.randomUUID();
        moderatorOrgA = UUID.randomUUID();
        archiveRecordId = UUID.randomUUID();

        archiveVersion = new AtomicInteger(1);
        archiveDescription = new AtomicReference<>("Original harvest celebration description.");
        archiveVersionSnapshots = new LinkedHashMap<>();
        archiveVersionSnapshots.put(1, archiveDescription.get());
        publishedOutboxTopics = Collections.synchronizedList(new ArrayList<>());

        repo = new InMemoryCommunityRepo();
        CommunityProperties props = new CommunityProperties();
        props.setAllowSelfApproval(false);

        CommunityAuthorizationPort auth = new CommunityAuthorizationPort() {
            @Override public boolean isPlatformAdmin(Authentication a) { return false; }
            @Override public void assertUserActive(UUID u) {}
            @Override public boolean hasOrganizationPermission(UUID u, UUID o, String p, boolean admin) { return true; }
            @Override public void assertCanAccessArchiveRecord(UUID u, UUID rid, boolean admin) {}
            @Override public void assertCanCreateInRecord(UUID u, UUID rid, String p, boolean admin) {}
            @Override public void assertCanReviewOrganization(UUID u, UUID o, boolean admin) {
                if (orgA.equals(o) && (reviewerOrgA.equals(u) || contributor.equals(u))) {
                    // Notice contributor has org membership but reviewer role test covers unauthorized Org B reviewer;
                    // For unauthorized non-reviewer check below:
                    if (moderatorOrgA.equals(u)) throw new AccessDeniedException("Lacks reviewer role");
                    return;
                }
                throw new AccessDeniedException("Cross-organization or unauthorized reviewer blocked");
            }
            @Override public void assertCanModerateOrganization(UUID u, UUID o, boolean admin) {
                if (!(orgA.equals(o) && moderatorOrgA.equals(u))) {
                    throw new AccessDeniedException("Moderator permission required");
                }
            }
            @Override public boolean isMemberOfOrganization(UUID u, UUID o) {
                return orgA.equals(o) && !reviewerOrgB.equals(u);
            }
        };

        ArchiveIntegrationPort archivePort = new ArchiveIntegrationPort() {
            @Override public RecordMetadata getRecordMetadata(UUID rid) {
                return new RecordMetadata(rid, orgA, UUID.randomUUID(), "Hareli Festival", archiveDescription.get(), "PUBLIC", "PUBLISHED", archiveVersion.get());
            }
            @Override public int applyApprovedContribution(UUID rid, UUID rev, String title, String desc, String summary) {
                int next = archiveVersion.incrementAndGet();
                if (desc != null) archiveDescription.set(desc);
                archiveVersionSnapshots.put(next, archiveDescription.get());
                return next;
            }
        };

        CommunityEventPublisher eventPublisher = (topic, et, actor, org, rt, rid, meta) -> publishedOutboxTopics.add(topic);

        notificationService = new CommunityNotificationService(repo, auth, props);
        annotationService = new AnnotationService(repo, auth, archivePort, eventPublisher, props);
        contributionService = new ContributionAndReviewService(repo, auth, archivePort, notificationService, eventPublisher, props);
        moderationService = new ModerationService(repo, auth, notificationService, eventPublisher);
        profileService = new CommunityProfileService(repo, auth);
    }

    @Test
    void fullEndToEndAcceptanceFlowWithArchiveVersioningAuditAndSecurity() {
        // 1. Contributor annotates v1 of public archive record
        Annotation ann = annotationService.createAnnotation(
            contributor, false, archiveRecordId, AnnotationTargetType.RECORD_DESCRIPTION,
            null, Map.of("section", "intro"), "Includes Bastar collective rituals", AnnotationType.CULTURAL_CONTEXT
        );
        assertEquals(1, ann.sourceVersion());

        // 2. Contributor submits contribution with idempotencyKey
        KnowledgeContribution sub = contributionService.createContribution(
            contributor, false, archiveRecordId, ContributionType.CULTURAL_CONTEXT,
            "Add Bastar collective harvest ritual context",
            Map.of("description", "Harvest celebration includes Bastar collective plough rituals and folk songs."),
            List.of(Map.of("title", "Oral Archive #44")),
            true,
            "contrib-idem-1"
        );
        assertEquals(ContributionStatus.SUBMITTED, sub.status());

        // Retry with identical idempotency key does not create duplicate
        KnowledgeContribution duplicate = contributionService.createContribution(
            contributor, false, archiveRecordId, ContributionType.CULTURAL_CONTEXT,
            "Add Bastar collective harvest ritual context",
            Map.of("description", "duplicate"),
            List.of(),
            true,
            "contrib-idem-1"
        );
        assertEquals(sub.id(), duplicate.id());

        // 3. Contributor CANNOT approve own contribution; Cross-org Org B reviewer is blocked
        assertThrows(AccessDeniedException.class,
            () -> contributionService.reviewContribution(sub.id(), contributor, false, ReviewDecision.APPROVE, "Self approve attempt"));
        assertThrows(AccessDeniedException.class,
            () -> contributionService.listReviewQueue(orgA, reviewerOrgB, false, null, 0, 10));
        assertThrows(AccessDeniedException.class,
            () -> contributionService.reviewContribution(sub.id(), reviewerOrgB, false, ReviewDecision.APPROVE, "Cross org attempt"));

        // 4. Authorized Org A reviewer sees item in queue and requests clarification
        assertEquals(1, contributionService.listReviewQueue(orgA, reviewerOrgA, false, null, 0, 10).size());
        contributionService.reviewContribution(sub.id(), reviewerOrgA, false, ReviewDecision.REQUEST_CLARIFICATION, "Please cite field interview ref.");

        // 5. Contributor updates and resubmits
        contributionService.updateDraft(sub.id(), contributor, null,
            Map.of("description", "Harvest celebration includes Bastar collective plough rituals and folk songs (Field Tape #44)."),
            List.of(Map.of("title", "Field Tape #44")));
        contributionService.submit(sub.id(), contributor);

        // 6. Reviewer approves -> archive service creates v2 while v1 stays preserved!
        ContributionReview approval = contributionService.reviewContribution(
            sub.id(), reviewerOrgA, false, ReviewDecision.APPROVE, "Verified with cited field tape."
        );
        assertEquals(ReviewDecision.APPROVE, approval.decision());
        assertEquals(2, archiveVersion.get());
        assertEquals("Original harvest celebration description.", archiveVersionSnapshots.get(1));
        assertTrue(archiveVersionSnapshots.get(2).contains("Field Tape #44"));

        // 7. Decided contribution cannot be edited or withdrawn
        assertThrows(CommunityConflictException.class,
            () -> contributionService.updateDraft(sub.id(), contributor, "Tamper", null, null));
        assertThrows(CommunityConflictException.class,
            () -> contributionService.withdraw(sub.id(), contributor));

        // 8. Earlier v1 annotation is now STALE
        List<Annotation> annsAfterApproval = annotationService.listForRecord(archiveRecordId, contributor, false, null, 0, 10);
        assertEquals(AnnotationStatus.STALE, annsAfterApproval.get(0).status());

        // 9. History, notifications, outbox events, and recognition stats recorded
        assertTrue(contributionService.listHistory(sub.id(), contributor, false).size() >= 4);
        assertTrue(notificationService.listMyNotifications(contributor, false, 0, 20).size() >= 3);
        assertTrue(publishedOutboxTopics.contains("echoarchive.community.contribution.reviewed.v1"));
        assertEquals(25, profileService.getOrCreateMyProfile(contributor).recognition().totalPoints());
    }

    @Test
    void enforcesModeratorPermissionsAndScholarlyDisagreementProtection() {
        UUID commentId = UUID.randomUUID();
        ModerationReport rep = moderationService.submitReport(
            contributor, orgA, ReportTargetType.COMMENT, commentId,
            ReportReason.MISINFORMATION_CONCERN, "Another historian disputes 1850 date."
        );

        // Non-moderator cannot inspect moderation queue or act
        assertThrows(AccessDeniedException.class,
            () -> moderationService.listReports(orgA, contributor, false, null, 0, 10));
        assertThrows(AccessDeniedException.class,
            () -> moderationService.executeAction(rep.id(), contributor, false, ModerationActionType.HIDE_CONTENT, "No access"));

        // Short dismissive removal for misinformation/disagreement rejected cleanly
        assertThrows(IllegalArgumentException.class,
            () -> moderationService.executeAction(rep.id(), moderatorOrgA, false, ModerationActionType.REMOVE_CONTENT, "Disagree"));

        // Scholarly disagreement dismissed cleanly with audit trail preserved
        ModerationAction action = moderationService.executeAction(
            rep.id(), moderatorOrgA, false, ModerationActionType.DISMISS_REPORT,
            "Good-faith scholarly disagreement; not policy abuse or harassment."
        );
        assertEquals(ModerationActionType.DISMISS_REPORT, action.action());
        assertTrue(publishedOutboxTopics.contains("echoarchive.community.moderation.action.v1"));
    }
}
