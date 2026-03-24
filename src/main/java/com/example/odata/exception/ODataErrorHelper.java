package com.example.odata.exception;

import org.apache.olingo.commons.api.http.HttpStatusCode;
import org.apache.olingo.server.api.ODataApplicationException;

import java.util.Locale;


public class ODataErrorHelper {

    public static ODataApplicationException notFound(String message) {
        return new ODataApplicationException(message,
                HttpStatusCode.NOT_FOUND.getStatusCode(), Locale.ENGLISH);
    }

    public static ODataApplicationException badRequest(String message) {
        return new ODataApplicationException(message,
                HttpStatusCode.BAD_REQUEST.getStatusCode(), Locale.ENGLISH);
    }

    public static ODataApplicationException methodNotAllowed(String message) {
        return new ODataApplicationException(message,
                HttpStatusCode.METHOD_NOT_ALLOWED.getStatusCode(), Locale.ENGLISH);
    }

    public static ODataApplicationException internalError(String message) {
        return new ODataApplicationException(message,
                HttpStatusCode.INTERNAL_SERVER_ERROR.getStatusCode(), Locale.ENGLISH);
    }
}
