package com.echoarchive.analytics.domain.port;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
import org.springframework.security.core.Authentication;

import java.util.UUID;

public interface AnalyticsAuthorizationPort {

    boolean isPlatformAdmin(Authentication authentication);

    void assertUserActive(UUID userId);

    void assertPermission(UUID userId, UUID organizationId, String permissionCode, boolean platformAdmin);

    void assertReportDownloadAuthorized(UUID userId, ReportJob job, boolean platformAdmin);
}
