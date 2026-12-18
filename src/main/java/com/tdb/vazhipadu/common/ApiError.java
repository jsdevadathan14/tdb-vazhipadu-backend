package com.tdb.vazhipadu.common;

import java.time.Instant;
import java.util.List;

/** The single JSON error shape returned by every endpoint. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        List<FieldErrorDetail> fieldErrors) {

    public record FieldErrorDetail(String field, String message) {
    }
}
