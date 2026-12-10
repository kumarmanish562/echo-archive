package com.echoarchive.interoperability.domain.port;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.MetadataFormat;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.HarvestedItem;

import java.util.List;

public interface MetadataParser {

    MetadataFormat supportedFormat();

    List<HarvestedItem> parseItems(byte[] sourcePayload);
}
