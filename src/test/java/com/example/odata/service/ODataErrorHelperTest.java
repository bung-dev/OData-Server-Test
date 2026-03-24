package com.example.odata.service;

import com.example.odata.exception.ODataErrorHelper;
import org.apache.olingo.server.api.ODataApplicationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ODataErrorHelperTest {

    @Test
    void notFound_HTTP404반환() {
        ODataApplicationException ex = ODataErrorHelper.notFound("Not found");
        assertThat(ex.getStatusCode()).isEqualTo(404);
        assertThat(ex.getMessage()).isEqualTo("Not found");
    }

    @Test
    void badRequest_HTTP400반환() {
        ODataApplicationException ex = ODataErrorHelper.badRequest("Bad request");
        assertThat(ex.getStatusCode()).isEqualTo(400);
        assertThat(ex.getMessage()).isEqualTo("Bad request");
    }

    @Test
    void methodNotAllowed_HTTP405반환() {
        ODataApplicationException ex = ODataErrorHelper.methodNotAllowed("Not allowed");
        assertThat(ex.getStatusCode()).isEqualTo(405);
        assertThat(ex.getMessage()).isEqualTo("Not allowed");
    }

    @Test
    void internalError_HTTP500반환() {
        ODataApplicationException ex = ODataErrorHelper.internalError("Internal error");
        assertThat(ex.getStatusCode()).isEqualTo(500);
        assertThat(ex.getMessage()).isEqualTo("Internal error");
    }
}
