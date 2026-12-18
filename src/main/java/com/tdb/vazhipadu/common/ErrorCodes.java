package com.tdb.vazhipadu.common;

public final class ErrorCodes {

    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
    public static final String MALFORMED_REQUEST = "MALFORMED_REQUEST";
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String METHOD_NOT_ALLOWED = "METHOD_NOT_ALLOWED";
    public static final String UNSUPPORTED_MEDIA_TYPE = "UNSUPPORTED_MEDIA_TYPE";
    public static final String CONFLICT = "CONFLICT";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    public static final String TEMPLE_NOT_FOUND = "TEMPLE_NOT_FOUND";
    public static final String DUPLICATE_TEMPLE = "DUPLICATE_TEMPLE";
    public static final String OFFERING_NOT_FOUND = "OFFERING_NOT_FOUND";
    public static final String DUPLICATE_OFFERING = "DUPLICATE_OFFERING";
    public static final String OFFERING_INACTIVE = "OFFERING_INACTIVE";
    public static final String ORDER_NOT_FOUND = "ORDER_NOT_FOUND";
    public static final String DAILY_LIMIT_EXCEEDED = "DAILY_LIMIT_EXCEEDED";
    public static final String BOOKING_BUSY = "BOOKING_BUSY";
    public static final String ORDER_ALREADY_CANCELLED = "ORDER_ALREADY_CANCELLED";
    public static final String ORDER_ALREADY_PERFORMED = "ORDER_ALREADY_PERFORMED";

    private ErrorCodes() {
    }
}
