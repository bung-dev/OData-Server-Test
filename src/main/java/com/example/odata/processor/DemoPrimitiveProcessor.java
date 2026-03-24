package com.example.odata.processor;

import com.example.odata.exception.ODataErrorHelper;
import org.apache.olingo.commons.api.format.ContentType;
import org.apache.olingo.server.api.*;
import org.apache.olingo.server.api.processor.PrimitiveProcessor;
import org.apache.olingo.server.api.uri.UriInfo;
import org.springframework.stereotype.Component;

@Component
public class DemoPrimitiveProcessor implements PrimitiveProcessor {

    private OData odata;
    private ServiceMetadata serviceMetadata;

    @Override
    public void init(OData odata, ServiceMetadata serviceMetadata) {
        this.odata = odata;
        this.serviceMetadata = serviceMetadata;
    }

    @Override
    public void readPrimitive(ODataRequest request, ODataResponse response,
                              UriInfo uriInfo, ContentType responseFormat)
            throws ODataApplicationException, ODataLibraryException {
        throw ODataErrorHelper.methodNotAllowed("Primitive read is not supported");
    }

    @Override
    public void updatePrimitive(ODataRequest request, ODataResponse response,
                                UriInfo uriInfo, ContentType requestFormat, ContentType responseFormat)
            throws ODataApplicationException, ODataLibraryException {
        throw ODataErrorHelper.methodNotAllowed("Primitive update is not supported");
    }

    @Override
    public void deletePrimitive(ODataRequest request, ODataResponse response, UriInfo uriInfo)
            throws ODataApplicationException, ODataLibraryException {
        throw ODataErrorHelper.methodNotAllowed("Primitive delete is not supported");
    }
}
