package com.echoarchive.discovery;

import com.echoarchive.discovery.config.DiscoveryProperties;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.*;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.CulturalRelationship;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.CulturalRelationshipEvidence;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.discovery.domain.port.DiscoveryRepository;
import com.echoarchive.discovery.domain.port.GeographicPrivacyService;
import com.echoarchive.discovery.domain.service.*;
import com.echoarchive.discovery.infrastructure.cache.InMemoryDiscoveryCache;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GeographicPrivacyAndGovernanceTest {

    private final DiscoveryProperties properties = new DiscoveryProperties();
    private final DefaultGeographicPrivacyService privacyService = new DefaultGeographicPrivacyService(properties);

    @Test
    void publicViewerNeverReceivesExactCoordinatesForRestrictedApproximateOrHiddenLocations() {
        UUID orgId = UUID.randomUUID();
        UUID colId = UUID.randomUUID();
        GeographicLocation sacred = new GeographicLocation(
            UUID.randomUUID(), "Sacred Grove", "sacred grove", List.of(), "IN",
            "Chhattisgarh", "Bastar", null, "Secret Village", "SACRED_SITE",
            19.12345, 81.98765, "POINT(81.98765 19.12345)",
            null, null, null, GeographicPrecision.EXACT_POINT, Map.of(), null, Instant.now(), Instant.now()
        );
        ViewerContext publicViewer = new ViewerContext(UUID.randomUUID(), false, List.of(), List.of());

        // Restricted default (no policy)
        GeographicDisplayLocation defaultDisplay = privacyService.resolveForViewer(
            sacred, null, publicViewer, new GeographicPrivacyService.UUIDCollectionContext(orgId, colId, false)
        );
        assertFalse(defaultDisplay.visibleOnMap());
        assertNull(defaultDisplay.longitude());
        assertNull(defaultDisplay.latitude());
        assertTrue(defaultDisplay.restrictedRedacted());

        // PUBLIC_APPROXIMATE must generalize coordinates and hide village name
        GeographicDisclosurePolicy approxPolicy = new GeographicDisclosurePolicy(
            UUID.randomUUID(), sacred.id(), null, orgId, LocationVisibility.PUBLIC_APPROXIMATE,
            GeneralizationLevel.DISTRICT, null, "CULTURAL_SENSITIVITY", UUID.randomUUID(), Instant.now(), null, 1, Instant.now(), Instant.now()
        );
        GeographicDisplayLocation approxDisplay = privacyService.resolveForViewer(
            sacred, approxPolicy, publicViewer, new GeographicPrivacyService.UUIDCollectionContext(orgId, colId, false)
        );
        assertTrue(approxDisplay.visibleOnMap());
        assertTrue(approxDisplay.coordinatesGeneralized());
        assertNotEquals(81.98765, approxDisplay.longitude());
        assertNotEquals(19.12345, approxDisplay.latitude());
        assertNull(approxDisplay.locality());
        assertEquals(GeographicPrecision.DISTRICT, approxDisplay.displayPrecision());

        // HIDDEN stays invisible even with org membership
        GeographicDisclosurePolicy hiddenPolicy = new GeographicDisclosurePolicy(
            UUID.randomUUID(), sacred.id(), null, orgId, LocationVisibility.HIDDEN,
            GeneralizationLevel.STATE, null, "PROTECTED", UUID.randomUUID(), Instant.now(), null, 1, Instant.now(), Instant.now()
        );
        ViewerContext orgMember = new ViewerContext(UUID.randomUUID(), false, List.of(orgId), List.of());
        GeographicDisplayLocation hiddenDisplay = privacyService.resolveForViewer(
            sacred, hiddenPolicy, orgMember, new GeographicPrivacyService.UUIDCollectionContext(orgId, colId, false)
        );
        assertFalse(hiddenDisplay.visibleOnMap());
        assertNull(hiddenDisplay.longitude());

        // Steward / governance user can inspect restricted exact coordinates
        ViewerContext steward = new ViewerContext(UUID.randomUUID(), false, List.of(orgId), List.of(orgId));
        GeographicDisplayLocation stewardDisplay = privacyService.resolveForViewer(
            sacred, null, steward, new GeographicPrivacyService.UUIDCollectionContext(orgId, colId, true)
        );
        assertTrue(stewardDisplay.visibleOnMap());
        assertEquals(81.98765, stewardDisplay.longitude());
    }

    @Test
    void clusterCountsExcludeHiddenLocationsAndPolicyUpdateInvalidatesCache() {
        DiscoveryRepository repo = mock(DiscoveryRepository.class);
        DiscoveryAuthorizationPort auth = mock(DiscoveryAuthorizationPort.class);
        InMemoryDiscoveryCache cache = new InMemoryDiscoveryCache(properties);
        GeographicDiscoveryService service = new GeographicDiscoveryService(
            repo, auth, privacyService, new CoordinateAndGeometryValidator(), cache, properties, null
        );

        UUID userId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        ViewerContext viewer = new ViewerContext(userId, false, List.of(), List.of());
        when(auth.buildViewerContext(userId, false)).thenReturn(viewer);

        GeographicLocation publicLoc = new GeographicLocation(
            UUID.randomUUID(), "Raipur Square", "raipur square", List.of(), "IN",
            "Chhattisgarh", "Raipur", null, "Raipur", "CITY",
            21.2514, 81.6296, "POINT(81.6296 21.2514)", null, null, null,
            GeographicPrecision.LOCALITY, Map.of(), null, Instant.now(), Instant.now()
        );
        GeographicDisclosurePolicy publicPolicy = new GeographicDisclosurePolicy(
            UUID.randomUUID(), publicLoc.id(), null, orgId, LocationVisibility.PUBLIC_EXACT,
            GeneralizationLevel.NONE, null, "APPROVED", UUID.randomUUID(), Instant.now(), null, 1, Instant.now(), Instant.now()
        );

        GeographicLocation restrictedLoc = new GeographicLocation(
            UUID.randomUUID(), "Restricted Site", "restricted site", List.of(), "IN",
            "Chhattisgarh", "Raipur", null, "Hidden Hamlet", "SACRED_SITE",
            21.26, 81.63, "POINT(81.63 21.26)", null, null, null,
            GeographicPrecision.EXACT_POINT, Map.of(), null, Instant.now(), Instant.now()
        );
        GeographicDisclosurePolicy restrictedPolicy = new GeographicDisclosurePolicy(
            UUID.randomUUID(), restrictedLoc.id(), null, orgId, LocationVisibility.RESTRICTED,
            GeneralizationLevel.STATE, null, "SACRED", null, null, null, 1, Instant.now(), Instant.now()
        );

        when(repo.findAuthorizedMapRecords(any(), any(), any(), any(), any(), any(), any(), anyInt())).thenReturn(List.of(
            new AuthorizedMapRecord(UUID.randomUUID(), UUID.randomUUID(), "Public Folk Song", orgId, null, null, "Folklore", "hne", null, null, GeographicAssociationType.DOCUMENTED_PRACTICE, ReviewStatus.SUPPORTED, null, publicLoc, publicPolicy),
            new AuthorizedMapRecord(UUID.randomUUID(), UUID.randomUUID(), "Secret Ceremony", orgId, null, null, "Ritual", "hne", null, null, GeographicAssociationType.DOCUMENTED_PRACTICE, ReviewStatus.SUPPORTED, null, restrictedLoc, restrictedPolicy)
        ));

        GeoJsonFeatureCollection clusters = service.getMapClusters(
            userId, false, 80.0, 20.0, 83.0, 23.0, null, null, null, null, null, 1.0
        );
        // Only the 1 public record appears; restricted record is NOT counted in clusters
        assertEquals(1, clusters.features().size());
        assertEquals("Public Folk Song", clusters.features().get(0).properties().get("title"));

        when(repo.findLocationById(publicLoc.id())).thenReturn(Optional.of(publicLoc));
        when(repo.saveDisclosurePolicy(any())).thenAnswer(inv -> inv.getArgument(0));
        long beforeInv = cache.getInvalidationCount();
        service.updateDisclosurePolicy(userId, false, orgId, publicLoc.id(), null, LocationVisibility.RESTRICTED, GeneralizationLevel.DISTRICT, null, "COMMUNITY_REQUEST", null);
        assertEquals(beforeInv + 1, cache.getInvalidationCount());
    }

    @Test
    void culturalRelationshipRequiresEvidenceAndPreventsSelfApprovalOrUngroundedOrigin() {
        DiscoveryRepository repo = mock(DiscoveryRepository.class);
        DiscoveryAuthorizationPort auth = mock(DiscoveryAuthorizationPort.class);
        CulturalRelationshipService relService = new CulturalRelationshipService(repo, auth);

        UUID proposer = UUID.randomUUID();
        UUID reviewer = UUID.randomUUID();
        UUID recA = UUID.randomUUID();
        UUID recB = UUID.randomUUID();

        when(auth.canAccessRecord(proposer, recB, false)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> relService.proposeRelationship(
            proposer, false, recA, recB, CulturalRelationshipType.ORIGINATED_IN, "Claim without evidence", List.of()
        ));

        CulturalRelationship ungroundedOrigin = new CulturalRelationship(
            UUID.randomUUID(), recA, "Rec A", recB, "Rec B",
            CulturalRelationshipType.ORIGINATED_IN, "Origin claim",
            ReviewStatus.UNDER_REVIEW, proposer, null, null, null, List.of(), Instant.now(), Instant.now()
        );
        when(repo.findRelationshipById(ungroundedOrigin.id())).thenReturn(Optional.of(ungroundedOrigin));

        // Self-approval blocked
        assertThrows(AccessDeniedException.class, () ->
            relService.reviewRelationship(proposer, false, ungroundedOrigin.id(), ReviewStatus.SUPPORTED, "Approving my own")
        );

        // ORIGINATED_IN without evidence blocked
        assertThrows(DiscoveryConflictException.class, () ->
            relService.reviewRelationship(reviewer, false, ungroundedOrigin.id(), ReviewStatus.SUPPORTED, "Approved")
        );

        // With evidence, reviewer approves cleanly
        CulturalRelationship grounded = new CulturalRelationship(
            ungroundedOrigin.id(), recA, "Rec A", recB, "Rec B",
            CulturalRelationshipType.CONTEMPORARY_VARIANT_OF, "Variant",
            ReviewStatus.UNDER_REVIEW, proposer, null, null, null,
            List.of(new CulturalRelationshipEvidence(UUID.randomUUID(), ungroundedOrigin.id(), recA, null, null, Map.of("source", "archive-1"), Instant.now())),
            Instant.now(), Instant.now()
        );
        when(repo.findRelationshipById(grounded.id())).thenReturn(Optional.of(grounded));
        when(repo.saveRelationship(any())).thenAnswer(inv -> inv.getArgument(0));

        CulturalRelationship approved = relService.reviewRelationship(reviewer, false, grounded.id(), ReviewStatus.SUPPORTED, "Verified by two manuscripts");
        assertEquals(ReviewStatus.SUPPORTED, approved.status());
        assertEquals(reviewer, approved.reviewedBy());
    }
}
