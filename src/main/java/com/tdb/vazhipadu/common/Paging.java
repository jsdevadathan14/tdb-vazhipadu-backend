package com.tdb.vazhipadu.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** Builds page requests for list endpoints, rejecting out-of-range values instead of silently clamping them. */
public final class Paging {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private Paging() {
    }

    public static PageRequest of(int page, int size, Sort sort) {
        if (page < 0) {
            throw ApiException.invalidField("page", "must be 0 or greater");
        }
        requireValidSize(size);
        return PageRequest.of(page, size, sort);
    }

    public static void requireValidSize(int size) {
        if (size < 1 || size > MAX_SIZE) {
            throw ApiException.invalidField("size", "must be between 1 and " + MAX_SIZE);
        }
    }
}
