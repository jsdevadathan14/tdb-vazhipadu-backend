package com.tdb.vazhipadu.common;

import java.util.List;

/**
 * A keyset page: pass {@code nextCursor} back as {@code cursor} to get the following page.
 * {@code nextCursor} is null on the last page. There is deliberately no total count, which would cost
 * a full count over a large table on every request.
 */
public record CursorPage<T>(List<T> content, int size, Long nextCursor) {
}
