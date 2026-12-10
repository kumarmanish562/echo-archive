package com.echoarchive.interoperability.domain.port;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.RepositoryProtocol;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;

public interface RepositoryAdapter {

    RepositoryProtocol protocol();

    ConnectionTestResult testConnection(IntegrationConnection connection, String resolvedCredential);

    RepositoryCapabilities discoverCapabilities(IntegrationConnection connection, String resolvedCredential);

    HarvestPage harvest(HarvestRequest request);
}
