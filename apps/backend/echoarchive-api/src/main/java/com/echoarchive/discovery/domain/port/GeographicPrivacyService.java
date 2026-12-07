package com.echoarchive.discovery.domain.port;

import com.echoarchive.discovery.domain.model.GeographicModels.*;

/**
 * Backend-enforced geographic privacy transformation contract.
 * Never returns exact restricted coordinates to unauthorized callers.
 */
public interface GeographicPrivacyService {

    GeographicDisplayLocation resolveForViewer(
        GeographicLocation location,
        GeographicDisclosurePolicy policy,
        ViewerContext viewer,
        UUIDCollectionContext collectionContext
    );

    record UUIDCollectionContext(
        java.util.UUID organizationId,
        java.util.UUID collectionId,
        boolean explicitCollectionAccess
    ) {}
}
