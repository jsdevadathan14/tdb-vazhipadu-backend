package com.tdb.vazhipadu.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Money collected by a temple on one IST day. {@code from}/{@code to} state the exact window used
 * ([from, to), IST) so finance can reconcile against their own cut-off.
 */
public record DailyCollectionReport(
        Long templeId,
        LocalDate date,
        String timezone,
        OffsetDateTime from,
        OffsetDateTime to,
        BigDecimal totalAmount,
        List<OfferingCollection> offerings) {
}
