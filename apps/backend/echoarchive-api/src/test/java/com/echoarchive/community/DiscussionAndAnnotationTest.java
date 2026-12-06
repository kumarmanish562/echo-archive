package com.echoarchive.community;

import com.echoarchive.community.config.CommunityProperties;
import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.domain.port.*;
import com.echoarchive.community.domain.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DiscussionAndAnnotationTest {

    private UUID orgA;
    private UUID orgB;
    private UUID userA;
    private UUID userB;
    private UUID publicRecordId;
    private UUID privateRecordOrgB;
    private AtomicInteger publicRecordVersion;
    private InMemoryCommunityRepo repo;
    private DiscussionService discussionService;
    private AnnotationService annotationService;
    private CommunityNotificationService notificationService;

    @BeforeEach
    void setUp() {
        orgA = UUID.randomUUID();
        orgB = UUID.randomUUID();
        userA = UUID.randomUUID();
        userB = UUID.randomUUID();
        publicRecordId = UUID.randomUUID();
        privateRecordOrgB = UUID.randomUUID();
        publicRecordVersion = new AtomicInteger(1);

        repo = new InMemoryCommunityRepo();
        CommunityProperties props = new CommunityProperties();

        CommunityAuthorizationPort auth = new CommunityAuthorizationPort() {
            @Override public boolean isPlatformAdmin(Authentication a) { return false; }
            @Override public void assertUserActive(UUID u) {}
            @Override public boolean hasOrganizationPermission(UUID u, UUID o, String p, boolean admin) {
                return (u.equals(userA) && orgA.equals(o)) || (u.equals(userB) && orgB.equals(o));
            }
            @Override public void assertCanAccessArchiveRecord(UUID u, UUID recId, boolean admin) {
                if (privateRecordOrgB.equals(recId) && !u.equals(userB)) {
                    throw new AccessDeniedException("Private Org B record");
                }
            }
            @Override public void assertCanCreateInRecord(UUID u, UUID recId, String perm, boolean admin) {
                assertCanAccessArchiveRecord(u, recId, admin);
            }
            @Override public void assertCanReviewOrganization(UUID u, UUID o, boolean admin) {}
            @Override public void assertCanModerateOrganization(UUID u, UUID o, boolean admin) {}
            @Override public boolean isMemberOfOrganization(UUID u, UUID o) {
                return (u.equals(userA) && orgA.equals(o)) || (u.equals(userB) && orgB.equals(o));
            }
        };

        ArchiveIntegrationPort archivePort = new ArchiveIntegrationPort() {
            @Override public RecordMetadata getRecordMetadata(UUID id) {
                if (privateRecordOrgB.equals(id)) {
                    return new RecordMetadata(id, orgB, UUID.randomUUID(), "Org B Private", "Desc", "ORGANIZATION", "PUBLISHED", 1);
                }
                return new RecordMetadata(id, orgA, UUID.randomUUID(), "Pandvani Song", "Original text", "PUBLIC", "PUBLISHED", publicRecordVersion.get());
            }
            @Override public int applyApprovedContribution(UUID id, UUID rev, String t, String d, String s) {
                return publicRecordVersion.incrementAndGet();
            }
        };

        CommunityEventPublisher events = (t, et, a, o, rt, rid, meta) -> {};
        notificationService = new CommunityNotificationService(repo, auth, props);
        discussionService = new DiscussionService(repo, auth, archivePort, notificationService, events, props);
        annotationService = new AnnotationService(repo, auth, archivePort, events, props);
    }

    @Test
    void enforcesCommentOwnershipPrivateDiscussionsAndMentionNotifications() {
        Discussion disc = discussionService.createDiscussion(
            userA, false, orgA, null, publicRecordId,
            "Meaning of Chhattisgarhi folk refrain", "Does this vary by Bastar vs Bilaspur?",
            DiscussionCategory.TRANSLATION_HELP, "PUBLIC"
        );
        assertEquals(DiscussionStatus.OPEN, disc.status());

        DiscussionComment reply = discussionService.addComment(
            disc.id(), userB, false, null,
            "Yes, regional phrasing differs cleanly. @userA check glossary.", List.of(userA)
        );
        assertEquals(0, reply.depth());
        assertFalse(notificationService.listMyNotifications(userA, true, 0, 10).isEmpty());

        // User B cannot edit or delete User A's reply; User A cannot edit User B's reply
        assertThrows(AccessDeniedException.class,
            () -> discussionService.editOwnComment(reply.id(), userA, "Tampered"));
        assertThrows(AccessDeniedException.class,
            () -> discussionService.deleteOwnComment(reply.id(), userA, false));

        // Private Org B discussion cannot be read by User A
        Discussion orgBPrivate = discussionService.createDiscussion(
            userB, false, orgB, null, null,
            "Org B Private Review", "Internal collection discussion",
            DiscussionCategory.RESEARCH_DISCUSSION, "ORGANIZATION"
        );
        assertThrows(AccessDeniedException.class,
            () -> discussionService.getDiscussion(orgBPrivate.id(), userA, false));
    }

    @Test
    void detectsStaleAnnotationsWhenSourceVersionAdvancesAndBlocksInaccessibleRecords() {
        assertThrows(AccessDeniedException.class,
            () -> annotationService.createAnnotation(
                userA, false, privateRecordOrgB, AnnotationTargetType.RECORD_DESCRIPTION,
                null, Map.of(), "Unauthorized note", AnnotationType.CULTURAL_CONTEXT
            ));

        Annotation ann = annotationService.createAnnotation(
            userA, false, publicRecordId, AnnotationTargetType.TRANSCRIPTION_SEGMENT,
            UUID.randomUUID(), Map.of("startMs", 42000), "Local harvest proverb", AnnotationType.CULTURAL_CONTEXT
        );
        assertEquals(1, ann.sourceVersion());
        assertEquals(AnnotationStatus.OPEN, ann.status());

        // Edit preserves audit editHistory
        Annotation edited = annotationService.updateAnnotation(ann.id(), userA, false, "Updated harvest proverb context", false);
        assertEquals(1, edited.editHistory().size());

        // Advance underlying record version to v2 -> annotation automatically flips to STALE rather than silently attaching to v2 text
        publicRecordVersion.set(2);
        List<Annotation> afterUpgrade = annotationService.listForRecord(publicRecordId, userA, false, null, 0, 20);
        assertEquals(1, afterUpgrade.size());
        assertEquals(AnnotationStatus.STALE, afterUpgrade.get(0).status());

        // Author explicitly re-anchors to current v2
        Annotation reanchored = annotationService.updateAnnotation(ann.id(), userA, false, "Verified against v2 transcript", true);
        assertEquals(AnnotationStatus.OPEN, reanchored.status());
        assertEquals(2, reanchored.sourceVersion());
    }

    static class InMemoryCommunityRepo implements CommunityRepository {
        final Map<UUID, CommunityProfile> profiles = new ConcurrentHashMap<>();
        final Map<UUID, Discussion> discussions = new ConcurrentHashMap<>();
        final Map<UUID, DiscussionComment> comments = new ConcurrentHashMap<>();
        final Map<UUID, Annotation> annotations = new ConcurrentHashMap<>();
        final Map<UUID, KnowledgeContribution> contributions = new ConcurrentHashMap<>();
        final Map<UUID, List<ContributionReview>> reviews = new ConcurrentHashMap<>();
        final Map<UUID, List<ContributionHistoryEntry>> history = new ConcurrentHashMap<>();
        final Map<UUID, ModerationReport> reports = new ConcurrentHashMap<>();
        final List<ModerationAction> modActions = Collections.synchronizedList(new ArrayList<>());
        final List<CommunityNotification> notifications = Collections.synchronizedList(new ArrayList<>());
        final Map<UUID, NotificationPreferences> prefs = new ConcurrentHashMap<>();
        final Map<UUID, Set<UUID>> followers = new ConcurrentHashMap<>();
        final List<ReputationEntry> reputation = Collections.synchronizedList(new ArrayList<>());

        record ReputationEntry(UUID userId, String type, int points) {}

        @Override public CommunityProfile upsertProfile(CommunityProfile p) { profiles.put(p.userId(), p); return p; }
        @Override public Optional<CommunityProfile> findProfileByUserId(UUID uid) { return Optional.ofNullable(profiles.get(uid)); }
        @Override public CommunityProfile.ReputationSummary computeReputationSummary(UUID uid) {
            int pts = reputation.stream().filter(r -> r.userId().equals(uid)).mapToInt(ReputationEntry::points).sum();
            long app = reputation.stream().filter(r -> r.userId().equals(uid) && "CONTRIBUTION_APPROVED".equals(r.type())).count();
            return new CommunityProfile.ReputationSummary(pts, app, 0, 0, 0, CommunityProfile.ReputationSummary.computeLevel(pts));
        }
        @Override public void recordReputationEvent(UUID uid, UUID oid, String type, int pts, UUID sid) { reputation.add(new ReputationEntry(uid, type, pts)); }
        @Override public Discussion createDiscussion(Discussion d) { discussions.put(d.id(), d); return d; }
        @Override public Optional<Discussion> findDiscussionById(UUID id) { return Optional.ofNullable(discussions.get(id)); }
        @Override public List<Discussion> listDiscussions(UUID v, boolean a, UUID o, UUID r, DiscussionCategory c, DiscussionStatus s, int p, int sz) {
            return new ArrayList<>(discussions.values());
        }
        @Override public Discussion updateDiscussion(Discussion d) {
            Discussion n = new Discussion(d.id(), d.organizationId(), d.collectionId(), d.archiveRecordId(), d.createdBy(), d.title(), d.description(), d.category(), d.status(), d.visibility(), d.version() + 1, d.lastActivityAt(), d.createdAt(), Instant.now());
            discussions.put(d.id(), n); return n;
        }
        @Override public DiscussionComment addComment(DiscussionComment c) { comments.put(c.id(), c); return c; }
        @Override public Optional<DiscussionComment> findCommentById(UUID id) { return Optional.ofNullable(comments.get(id)); }
        @Override public List<DiscussionComment> listCommentsByDiscussion(UUID did, int p, int sz) {
            return comments.values().stream().filter(c -> c.discussionId().equals(did)).toList();
        }
        @Override public DiscussionComment updateComment(DiscussionComment c) {
            DiscussionComment n = new DiscussionComment(c.id(), c.discussionId(), c.parentCommentId(), c.createdBy(), c.content(), c.mentionedUserIds(), c.helpfulCount(), c.depth(), c.status(), c.version() + 1, c.createdAt(), Instant.now());
            comments.put(c.id(), n); return n;
        }
        @Override public void followDiscussion(UUID did, UUID uid) { followers.computeIfAbsent(did, k -> new HashSet<>()).add(uid); }
        @Override public void unfollowDiscussion(UUID did, UUID uid) { followers.getOrDefault(did, Set.of()).remove(uid); }
        @Override public List<UUID> findDiscussionFollowerIds(UUID did) { return new ArrayList<>(followers.getOrDefault(did, Set.of())); }
        @Override public Annotation createAnnotation(Annotation a) { annotations.put(a.id(), a); return a; }
        @Override public Optional<Annotation> findAnnotationById(UUID id) { return Optional.ofNullable(annotations.get(id)); }
        @Override public List<Annotation> listAnnotationsByRecord(UUID recId, AnnotationStatus st, int p, int sz) {
            return annotations.values().stream().filter(a -> a.archiveRecordId().equals(recId) && (st == null || a.status() == st)).toList();
        }
        @Override public Annotation updateAnnotation(Annotation a) {
            Annotation n = new Annotation(a.id(), a.organizationId(), a.archiveRecordId(), a.sourceVersion(), a.targetType(), a.targetId(), a.targetReference(), a.createdBy(), a.content(), a.editHistory(), a.annotationType(), a.status(), a.resolvedBy(), a.resolvedAt(), a.version() + 1, a.createdAt(), Instant.now());
            annotations.put(a.id(), n); return n;
        }
        @Override public int markStaleAnnotationsForRecord(UUID recId, int ver) {
            int count = 0;
            for (var entry : annotations.entrySet()) {
                Annotation a = entry.getValue();
                if (a.archiveRecordId().equals(recId) && a.sourceVersion() < ver && a.status() == AnnotationStatus.OPEN) {
                    entry.setValue(new Annotation(a.id(), a.organizationId(), a.archiveRecordId(), a.sourceVersion(), a.targetType(), a.targetId(), a.targetReference(), a.createdBy(), a.content(), a.editHistory(), a.annotationType(), AnnotationStatus.STALE, a.resolvedBy(), a.resolvedAt(), a.version(), a.createdAt(), Instant.now()));
                    count++;
                }
            }
            return count;
        }
        @Override public KnowledgeContribution createContribution(KnowledgeContribution c) { contributions.put(c.id(), c); return c; }
        @Override public Optional<KnowledgeContribution> findContributionById(UUID id) { return Optional.ofNullable(contributions.get(id)); }
        @Override public Optional<KnowledgeContribution> findContributionByIdempotencyKey(UUID uid, String key) {
            return contributions.values().stream().filter(c -> c.contributorId().equals(uid) && key.equals(c.idempotencyKey())).findFirst();
        }
        @Override public List<KnowledgeContribution> listContributionsForUser(UUID uid, UUID oid, ContributionStatus st, int p, int sz) {
            return contributions.values().stream().filter(c -> oid == null || c.organizationId().equals(oid)).toList();
        }
        @Override public List<KnowledgeContribution> listReviewQueue(UUID oid, ContributionStatus st, int p, int sz) {
            return contributions.values().stream().filter(c -> (oid == null || c.organizationId().equals(oid)) && (c.status() == ContributionStatus.SUBMITTED || c.status() == ContributionStatus.UNDER_REVIEW || c.status() == ContributionStatus.NEEDS_CLARIFICATION)).toList();
        }
        @Override public KnowledgeContribution updateContribution(KnowledgeContribution c) {
            KnowledgeContribution n = new KnowledgeContribution(c.id(), c.organizationId(), c.archiveRecordId(), c.contributorId(), c.contributionType(), c.title(), c.proposedContent(), c.supportingReferences(), c.baseRecordVersion(), c.appliedRecordVersion(), c.status(), c.idempotencyKey(), c.version() + 1, c.submittedAt(), c.createdAt(), Instant.now());
            contributions.put(c.id(), n); return n;
        }
        @Override public ContributionReview saveReview(ContributionReview r) { reviews.computeIfAbsent(r.contributionId(), k -> new ArrayList<>()).add(r); return r; }
        @Override public List<ContributionReview> listReviewsForContribution(UUID cid) { return reviews.getOrDefault(cid, List.of()); }
        @Override public void appendContributionHistory(ContributionHistoryEntry e) { history.computeIfAbsent(e.contributionId(), k -> new ArrayList<>()).add(e); }
        @Override public List<ContributionHistoryEntry> listContributionHistory(UUID cid) { return history.getOrDefault(cid, List.of()); }
        @Override public ModerationReport createReport(ModerationReport r) { reports.put(r.id(), r); return r; }
        @Override public Optional<ModerationReport> findReportById(UUID id) { return Optional.ofNullable(reports.get(id)); }
        @Override public List<ModerationReport> listReports(UUID oid, ReportStatus st, int p, int sz) { return new ArrayList<>(reports.values()); }
        @Override public ModerationReport updateReportStatus(UUID rid, ReportStatus st, UUID mid) {
            ModerationReport r = reports.get(rid);
            ModerationReport n = new ModerationReport(r.id(), r.organizationId(), r.reporterId(), r.targetType(), r.targetId(), r.reason(), r.description(), st, mid, r.createdAt(), Instant.now());
            reports.put(rid, n); return n;
        }
        @Override public ModerationAction saveModerationAction(ModerationAction a) { modActions.add(a); return a; }
        @Override public void applyModerationContentState(ReportTargetType tt, UUID tid, ModerationActionType act) {}
        @Override public CommunityNotification saveNotification(CommunityNotification n) { notifications.add(n); return n; }
        @Override public List<CommunityNotification> listNotifications(UUID uid, boolean unread, int p, int sz) {
            return notifications.stream().filter(n -> n.userId().equals(uid) && (!unread || n.readAt() == null)).toList();
        }
        @Override public void markNotificationRead(UUID nid, UUID uid) {}
        @Override public void markAllNotificationsRead(UUID uid) {}
        @Override public NotificationPreferences getNotificationPreferences(UUID uid) { return prefs.getOrDefault(uid, NotificationPreferences.defaults(uid)); }
        @Override public NotificationPreferences saveNotificationPreferences(NotificationPreferences p) { prefs.put(p.userId(), p); return p; }
    }
}
